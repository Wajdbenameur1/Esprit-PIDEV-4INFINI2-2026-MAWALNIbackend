// src/main/java/tn/esprit/backendmawalni/service/AiVerificationService.java
package tn.esprit.backendmawalni.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Uses OpenRouter (free tier) to verify:
 *  1. Tunisian CIN – front + back images  → nvidia/nemotron-nano-12b-v2-vl:free  (vision)
 *  2. Tunisian RIB / bank identifier      → pure Java 97-modulo algorithm (no AI)
 *  3. Payslip + RIB cross-check           → nvidia/nemotron-nano-12b-v2-vl:free  (vision)
 *
 * application.properties:
 *   openrouter.api-key=sk-or-v1-...
 *   openrouter.vision-model=nvidia/nemotron-nano-12b-v2-vl:free
 *   openrouter.text-model=mistralai/mistral-7b-instruct:free
 *   openrouter.text-model-fallback=google/gemma-3-4b-it:free
 *   openrouter.max-retries=5
 *   openrouter.retry-delay-ms=10000
 */
@Slf4j
@Service
public class AiVerificationService {

    @Value("${openrouter.api-key}")
    private String apiKey;

    @Value("${openrouter.vision-model:nvidia/nemotron-nano-12b-v2-vl:free}")
    private String visionModel;

    @Value("${openrouter.text-model:mistralai/mistral-7b-instruct:free}")
    private String textModel;

    @Value("${openrouter.text-model-fallback:google/gemma-3-4b-it:free}")
    private String textModelFallback;

    @Value("${openrouter.max-retries:5}")
    private int maxRetries;

    @Value("${openrouter.retry-delay-ms:10000}")
    private long retryDelayMs;

    private static final String OPENROUTER_URL = "https://openrouter.ai/api/v1/chat/completions";
    private static final String UPLOAD_DIR     = "uploads/";

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(15))
            .version(HttpClient.Version.HTTP_1_1)
            .build();

    private final ObjectMapper mapper = new ObjectMapper();

    // ─────────────────────────────────────────────────────────────────────────
    // 1. Verify CIN (front + back)
    // ─────────────────────────────────────────────────────────────────────────
    public VerificationResult verifyIdentityCard(String frontRelPath, String backRelPath) {
        try {
            String frontB64  = encodeFileToBase64(UPLOAD_DIR + stripLeadingSlash(frontRelPath));
            String backB64   = encodeFileToBase64(UPLOAD_DIR + stripLeadingSlash(backRelPath));
            String frontMime = guessMime(frontRelPath);
            String backMime  = guessMime(backRelPath);

            String prompt = """
                You are a document verification assistant. You are given two images:
                the FRONT and the BACK of a Tunisian National Identity Card (CIN).

                IMPORTANT facts about Tunisian CIN:
                - The ID number appears ONLY on the FRONT (recto). The BACK (verso) does NOT contain the ID number.
                - The BACK contains: fingerprint, barcode, civil status info, and an official stamp.
                - Do NOT compare ID numbers between front and back — they will never match because the back has none.

                Your job is to confirm that both images appear to be a genuine identity document.
                Be LENIENT: accept photos taken with a phone, slightly blurry or angled images,
                and cards that are worn or old. Only reject if there is clear evidence of tampering,
                a completely unreadable document, or an obviously non-identity-card image (e.g. a blank page).

                Respond ONLY with this exact JSON (no markdown, no extra text):
                {
                  "valid": true,
                  "confidence": 85,
                  "document_type": "Tunisian CIN",
                  "extracted": {
                    "name": "...",
                    "id_number": "...",
                    "date_of_birth": "...",
                    "expiry_date": "..."
                  },
                  "issues": [],
                  "summary": "Identity card verified successfully."
                }

                Rules:
                - Set "valid" to true if both images appear to show an identity card, even imperfect ones.
                - Set "valid" to false ONLY if the image is completely blank/unreadable, or clearly not an ID card.
                - NEVER flag a mismatch between front and back ID numbers — the back has no ID number.
                - "issues" should be empty when valid is true.
                - "summary" must be a single short sentence in English.
                - Fill "extracted" with whatever is readable from the FRONT; use empty string for unreadable fields.
                """;

            Map<String, Object> requestBody = Map.of(
                    "model", visionModel,
                    "messages", List.of(
                            Map.of(
                                    "role", "user",
                                    "content", List.of(
                                            Map.of("type", "image_url",
                                                    "image_url", Map.of("url", "data:" + frontMime + ";base64," + frontB64)),
                                            Map.of("type", "image_url",
                                                    "image_url", Map.of("url", "data:" + backMime  + ";base64," + backB64)),
                                            Map.of("type", "text", "text", prompt)
                                    )
                            )
                    ),
                    "temperature", 0.1,
                    "max_tokens", 1024
            );

            return callWithRetry(requestBody, "CIN verification", null);

        } catch (Exception e) {
            log.error("Identity verification error", e);
            return new VerificationResult(false, "Verification error: " + e.getMessage());
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // 2. Verify bank identifier (RIB) — pure Java, no AI call needed
    //    RIB structure: BB(2) AAA(3) CCCCCCCCCCCCC(13) KK(2) = 20 digits
    // ─────────────────────────────────────────────────────────────────────────

    private static final Map<String, String> BANK_CODES = Map.ofEntries(
            Map.entry("10", "STB"),
            Map.entry("11", "BNA"),
            Map.entry("12", "BIAT"),
            Map.entry("14", "BH"),
            Map.entry("17", "BT"),
            Map.entry("20", "UIB"),
            Map.entry("21", "Attijari Bank"),
            Map.entry("23", "UBCI"),
            Map.entry("25", "STB"),
            Map.entry("26", "BFT"),
            Map.entry("32", "Amen Bank"),
            Map.entry("45", "ABC"),
            Map.entry("60", "CIB"),
            Map.entry("76", "Zitouna Bank"),
            Map.entry("08", "BTE"),
            Map.entry("07", "BFPME"),
            Map.entry("24", "BTL")
    );

    public VerificationResult verifyBankIdentifier(String bankId) {
        try {
            String digits = bankId == null ? "" : bankId.trim();
            if (digits.toUpperCase().startsWith("TN")) {
                digits = digits.substring(2);
            }
            digits = digits.replaceAll("[^0-9]", "");
            log.info("RIB normalisé: '{}' (original: '{}')", digits, bankId);

            if (digits.length() != 20) {
                String issue = String.format(
                        "Invalid length: expected 20 digits, got %d.", digits.length());
                String raw = buildRibJson(false, "", "", "", false,
                        List.of(issue), "Invalid RIB: " + issue);
                return new VerificationResult(false, issue, raw);
            }

            String bankCode   = digits.substring(0, 2);
            String agencyCode = digits.substring(2, 5);
            String account    = digits.substring(5, 18);
            String checkKey   = digits.substring(18, 20);
            int    ck         = Integer.parseInt(checkKey);

            String bankName = BANK_CODES.get(bankCode);
            if (bankName == null) {
                String issue = "Unknown bank code: " + bankCode + ".";
                String raw = buildRibJson(false, bankCode, agencyCode, null, false,
                        List.of(issue), "Invalid RIB: " + issue);
                return new VerificationResult(false, issue, raw);
            }

            boolean checkOk = ck >= 1 && ck <= 97;
            if (!checkOk) {
                String issue = "Check key " + checkKey + " is out of range (01–97).";
                String raw = buildRibJson(false, bankCode, agencyCode, bankName, false,
                        List.of(issue), "Invalid RIB: " + issue);
                return new VerificationResult(false, issue, raw);
            }

            java.math.BigInteger base = new java.math.BigInteger(bankCode + agencyCode + account);
            java.math.BigInteger mod  = base.multiply(java.math.BigInteger.valueOf(100))
                    .mod(java.math.BigInteger.valueOf(97));
            int expectedCk = 97 - mod.intValue();
            if (expectedCk == 0) expectedCk = 97;
            boolean checkKeyValid = (expectedCk == ck);

            String summary = checkKeyValid
                    ? String.format("Valid Tunisian RIB for %s (branch %s).", bankName, agencyCode)
                    : String.format("RIB format OK for %s but check key may be incorrect (expected %02d, got %s).",
                    bankName, expectedCk, checkKey);

            String raw = buildRibJson(true, bankCode, agencyCode, bankName, checkKeyValid,
                    List.of(), summary);
            log.info("[RIB verification] {}", summary);
            return new VerificationResult(true, summary, raw);

        } catch (Exception e) {
            log.error("Bank verification error", e);
            return new VerificationResult(false, "Verification error: " + e.getMessage());
        }
    }

    private String buildRibJson(boolean valid, String bankCode, String agencyCode,
                                String bankName, boolean checkOk,
                                List<String> issues, String summary) {
        try {
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("valid",           valid);
            map.put("format_detected", valid ? "TUNISIAN_RIB" : "INVALID");
            map.put("bank_code",       bankCode);
            map.put("bank_name",       bankName != null ? bankName : "");
            map.put("agency_code",     agencyCode != null ? agencyCode : "");
            map.put("check_digit_ok",  checkOk);
            map.put("issues",          issues);
            map.put("summary",         summary);
            return mapper.writeValueAsString(map);
        } catch (Exception e) {
            return "{\"valid\":" + valid + ",\"summary\":\"" + summary + "\"}";
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // 3. Verify bank document — extract RIB and compare with user's saved RIB
    // ─────────────────────────────────────────────────────────────────────────
    public VerificationResult verifyBankDocument(String bankDocRelPath, String userRib) {
        try {
            String normalizedUserRib = userRib == null ? "" : userRib.trim();
            if (normalizedUserRib.toUpperCase().startsWith("TN"))
                normalizedUserRib = normalizedUserRib.substring(2);
            normalizedUserRib = normalizedUserRib.replaceAll("[^0-9]", "");
            log.info("[BankDocVerif] User RIB normalized: '{}'", normalizedUserRib);

            if (normalizedUserRib.isEmpty())
                return new VerificationResult(false, "No RIB provided.");

            String docB64  = encodeFileToBase64(UPLOAD_DIR + stripLeadingSlash(bankDocRelPath));
            String docMime = guessMime(bankDocRelPath);

            String prompt = String.format("""
                Analyze this bank document image. Reply ONLY with valid JSON, no markdown, no explanation.

                Task: Extract the RIB from this bank document and compare it with: %s

                JSON format:
                {"valid":true,"document_type":"Bank document","extracted":{"rib_in_document":"","bank_name":"","account_holder":""},"rib_match":false,"user_supplied_rib":"%s","issues":[],"summary":""}

                Rules:
                - valid=true if this looks like a bank document (relevé bancaire, attestation RIB, RIB slip, etc.).
                - rib_in_document = the RIB/IBAN digits found in the document (strip spaces, dashes, TN59 prefix).
                - rib_match = true only if rib_in_document digits match user_supplied_rib digits exactly.
                - summary = one short sentence.
                """, normalizedUserRib, normalizedUserRib);

            Map<String, Object> requestBody = Map.of(
                    "model", visionModel,
                    "messages", List.of(Map.of("role", "user", "content", List.of(
                            Map.of("type", "image_url", "image_url", Map.of("url",
                                    "data:" + docMime + ";base64," + docB64)),
                            Map.of("type", "text", "text", prompt)
                    ))),
                    "temperature", 0.1,
                    "max_tokens", 512
            );

            VerificationResult aiResult = callWithRetry(requestBody, "BankDoc+RIB verification", textModelFallback);
            if (aiResult == null)
                return new VerificationResult(false, "Bank document verification temporarily unavailable. Please try again.");

            // ── Server-side RIB extraction + comparison ────────────────────────────
            // Works whether the AI returned proper JSON or raw reasoning text.
            String ribInDoc = "";

            // 1. Try JSON path first
            if (aiResult.rawJson() != null && !"raw_text".equals(aiResult.summary())) {
                try {
                    JsonNode parsed = mapper.readTree(aiResult.rawJson());
                    ribInDoc = parsed.path("extracted").path("rib_in_document").asText("");
                } catch (Exception ignored) {}
            }

            // 2. Fallback: regex extraction from raw reasoning text
            if (ribInDoc.isEmpty() && aiResult.rawJson() != null) {
                String text = aiResult.rawJson();
                // Try IBAN pattern first: TN59 followed by groups of digits/spaces
                java.util.regex.Matcher ibanMatcher = java.util.regex.Pattern
                        .compile("TN\\d{2}[\\s\\d]{15,30}", java.util.regex.Pattern.CASE_INSENSITIVE)
                        .matcher(text);
                if (ibanMatcher.find()) {
                    ribInDoc = ibanMatcher.group().replaceAll("[^0-9]", "");
                    // strip the 2-digit IBAN check (TN59 → remove "59" prefix after TN)
                    if (ribInDoc.length() > 20) ribInDoc = ribInDoc.substring(2);
                    log.info("[BankDocVerif] IBAN extracted by regex: '{}'", ribInDoc);
                }
                // Fallback: any 20-digit sequence
                if (ribInDoc.isEmpty()) {
                    java.util.regex.Matcher ribMatcher = java.util.regex.Pattern
                            .compile("\\b\\d{20}\\b")
                            .matcher(text.replaceAll("\\s+", ""));
                    if (ribMatcher.find()) {
                        ribInDoc = ribMatcher.group();
                        log.info("[BankDocVerif] 20-digit RIB extracted by regex: '{}'", ribInDoc);
                    }
                }
            }

            // 3. Normalize and compare
            String normalizedDoc = ribInDoc.toUpperCase().startsWith("TN")
                    ? ribInDoc.substring(2) : ribInDoc;
            normalizedDoc = normalizedDoc.replaceAll("[^0-9]", "");

            if (!normalizedDoc.isEmpty()) {
                boolean serverMatch = normalizedUserRib.equals(normalizedDoc)
                        || normalizedUserRib.contains(normalizedDoc)
                        || normalizedDoc.contains(normalizedUserRib);
                log.info("[BankDocVerif] doc RIB: '{}', user RIB: '{}', match: {}",
                        normalizedDoc, normalizedUserRib, serverMatch);

                // Build a clean JSON result regardless of what AI returned
                try {
                    java.util.Map<String, Object> resultMap = new java.util.LinkedHashMap<>();
                    resultMap.put("valid", true);
                    resultMap.put("document_type", "Bank document");
                    resultMap.put("extracted", java.util.Map.of(
                            "rib_in_document", normalizedDoc,
                            "bank_name", "", "account_holder", ""));
                    resultMap.put("rib_match", serverMatch);
                    resultMap.put("user_supplied_rib", normalizedUserRib);
                    resultMap.put("issues", serverMatch ? java.util.List.of() : java.util.List.of("RIB mismatch"));
                    resultMap.put("summary", serverMatch
                            ? "Bank document verified. RIB matches."
                            : "Bank document verified. RIB does not match.");
                    String json = mapper.writeValueAsString(resultMap);
                    return new VerificationResult(serverMatch, (String) resultMap.get("summary"), json);
                } catch (Exception e) {
                    log.warn("[BankDocVerif] Could not build result JSON: {}", e.getMessage());
                }
            }

            // 4. Could not extract any RIB — return failure
            log.warn("[BankDocVerif] Could not extract RIB from document");
            try {
                java.util.Map<String, Object> resultMap = new java.util.LinkedHashMap<>();
                resultMap.put("valid", false);
                resultMap.put("document_type", "Bank document");
                resultMap.put("extracted", java.util.Map.of("rib_in_document", "", "bank_name", "", "account_holder", ""));
                resultMap.put("rib_match", false);
                resultMap.put("user_supplied_rib", normalizedUserRib);
                resultMap.put("issues", java.util.List.of("RIB not found in document"));
                resultMap.put("summary", "Could not extract RIB from the document.");
                return new VerificationResult(false, "Could not extract RIB from the document.", mapper.writeValueAsString(resultMap));
            } catch (Exception ex) {
                return new VerificationResult(false, "Could not extract RIB from the document.");
            }

        } catch (Exception e) {
            log.error("Bank document verification error", e);
            return new VerificationResult(false, "Verification error: " + e.getMessage());
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // 4. Verify payslip only (no RIB)
    // ─────────────────────────────────────────────────────────────────────────
    /**
     * Sends the payslip image to the vision AI which confirms the document
     * is a genuine payslip (fiche de paie) and extracts employee/salary info.
     */
    public VerificationResult verifyPayslip(String payslipRelPath) {
        try {
            // ── 1. Encode payslip image to base64 ─────────────────────────────────
            String payslipB64  = encodeFileToBase64(UPLOAD_DIR + stripLeadingSlash(payslipRelPath));
            String payslipMime = guessMime(payslipRelPath);

            // ── 2. Build vision prompt ────────────────────────────────────────────
            String prompt = """
                Analyze this document image. Reply ONLY with valid JSON, no markdown, no explanation.

                Task: Confirm this is a genuine payslip (fiche de paie) and extract its information.

                JSON format (fill all fields):
                {"valid":true,"document_type":"Payslip","extracted":{"employee_name":"","employer_name":"","period":"","net_salary":""},"issues":[],"summary":""}

                Rules:
                - valid=true if document looks like a payslip/salary slip (fiche de paie), even if imperfect.
                - valid=false only if blank, unreadable, or clearly not a payslip.
                - Fill extracted fields with whatever is readable; use "" for unreadable fields.
                - summary = one short sentence describing the result.
                """;

            // ── 3. Build API request ───────────────────────────────────────────────
            Map<String, Object> requestBody = Map.of(
                    "model", visionModel,
                    "messages", List.of(
                            Map.of(
                                    "role", "user",
                                    "content", List.of(
                                            Map.of("type", "image_url",
                                                    "image_url", Map.of("url",
                                                            "data:" + payslipMime + ";base64," + payslipB64)),
                                            Map.of("type", "text", "text", prompt)
                                    )
                            )
                    ),
                    "temperature", 0.1,
                    "max_tokens", 512
            );

            // ── 4. Call AI with retry ──────────────────────────────────────────────
            VerificationResult aiResult = callWithRetry(requestBody, "Payslip verification", textModelFallback);

            if (aiResult == null) {
                return new VerificationResult(false,
                        "Payslip verification temporarily unavailable. Please try again.");
            }

            return aiResult;

        } catch (Exception e) {
            log.error("Payslip verification error", e);
            return new VerificationResult(false, "Verification error: " + e.getMessage());
        }
    }

    /** Build a standardized payslip JSON result (used for error / guard cases). */
    private String buildPayslipJson(boolean valid, List<String> issues, String summary,
                                    Map<String, String> extracted) {
        try {
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("valid",         valid);
            map.put("document_type", "Payslip");
            map.put("extracted", extracted != null ? extracted : Map.of(
                    "employee_name", "", "employer_name", "", "period", "", "net_salary", ""));
            map.put("issues",   issues);
            map.put("summary",  summary);
            return mapper.writeValueAsString(map);
        } catch (Exception e) {
            return "{\"valid\":" + valid + ",\"summary\":\"" + summary + "\"}";
        }
    }

    /**
     * Patches the {@code rib_match} field and appends an issue note to an existing
     * VerificationResult's rawJson without re-calling the AI.
     */
    @SuppressWarnings("unchecked")
    private VerificationResult patchRibMatch(VerificationResult original,
                                             boolean ribMatch,
                                             String extraIssue) {
        try {
            Map<String, Object> map = mapper.readValue(original.rawJson(),
                    new TypeReference<LinkedHashMap<String, Object>>() {});
            map.put("rib_match", ribMatch);

            List<String> issues = new ArrayList<>();
            Object existingIssues = map.get("issues");
            if (existingIssues instanceof List<?> list) {
                list.forEach(i -> issues.add(i.toString()));
            }
            if (extraIssue != null && !extraIssue.isBlank()) issues.add(extraIssue);
            map.put("issues", issues);

            String patchedJson = mapper.writeValueAsString(map);
            return new VerificationResult(
                    ribMatch && original.valid(), original.summary(), patchedJson);
        } catch (Exception e) {
            log.error("Failed to patch rib_match", e);
            return original;
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // HTTP helpers
    // ─────────────────────────────────────────────────────────────────────────

    private VerificationResult callWithRetry(Map<String, Object> requestBody,
                                             String context,
                                             String fallbackModel)
            throws IOException, InterruptedException {

        VerificationResult result = attemptCall(requestBody, context, maxRetries);
        if (result != null) return result;

        if (fallbackModel != null) {
            log.warn("[{}] Primary model exhausted. Switching to fallback: {}", context, fallbackModel);
            Map<String, Object> fallbackBody = rebuildWithModel(requestBody, fallbackModel);
            VerificationResult fallbackResult =
                    attemptCall(fallbackBody, context + " [fallback]", maxRetries);
            if (fallbackResult != null) return fallbackResult;
        }

        log.error("[{}] All models and retries exhausted.", context);
        return new VerificationResult(false,
                "AI verification temporarily unavailable. Please try again in a few minutes.");
    }

    private VerificationResult attemptCall(Map<String, Object> requestBody,
                                           String context,
                                           int retries)
            throws IOException, InterruptedException {

        for (int attempt = 1; attempt <= retries; attempt++) {

            String json = mapper.writeValueAsString(requestBody);

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(OPENROUTER_URL))
                    .header("Content-Type",  "application/json")
                    .header("Authorization", "Bearer " + apiKey)
                    .header("HTTP-Referer",  "http://localhost:8082")
                    .header("X-Title",       "Mawalni Backend")
                    .POST(HttpRequest.BodyPublishers.ofString(json))
                    .build();

            log.debug("[{}] Attempt {}/{} — sending request", context, attempt, retries);

            HttpResponse<String> response = httpClient.send(
                    request, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() == 200) {
                return parseResponse(response.body());
            }

            if (response.statusCode() == 429 || response.statusCode() == 502) {
                if (attempt < retries) {
                    long waitMs = retryDelayMs * (1L << (attempt - 1));
                    log.warn("[{}] HTTP {} (attempt {}/{}). Waiting {} ms...",
                            context, response.statusCode(), attempt, retries, waitMs);
                    Thread.sleep(waitMs);
                    continue;
                }
                log.warn("[{}] HTTP {} persists after {} attempts.", context, response.statusCode(), retries);
                return null;
            }

            if (response.statusCode() == 401) {
                log.error("[{}] Invalid API key (401)", context);
                return new VerificationResult(false,
                        "Invalid OpenRouter API key. Please check your configuration.");
            }

            log.error("[{}] API error {}: {}", context, response.statusCode(), response.body());
            return new VerificationResult(false, "API error: " + response.statusCode());
        }

        return null;
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> rebuildWithModel(Map<String, Object> original, String newModel) {
        return Map.of(
                "model",       newModel,
                "messages",    original.get("messages"),
                "temperature", original.getOrDefault("temperature", 0.1),
                "max_tokens",  original.getOrDefault("max_tokens", 512)
        );
    }

    private VerificationResult parseResponse(String responseBody) {
        try {
            log.info("OpenRouter full response body: {}", responseBody);

            JsonNode root    = mapper.readTree(responseBody);
            JsonNode choices = root.path("choices");

            if (choices.isEmpty() || choices.get(0) == null) {
                log.error("OpenRouter returned empty choices. Full body: {}", responseBody);
                return new VerificationResult(false, "AI model returned no response. Try again.");
            }

            JsonNode messageNode = choices.get(0).path("message");
            JsonNode contentNode = messageNode.path("content");

            // Some "thinking" models (e.g. Nvidia Nemotron) put the answer in
            // the `reasoning` field and leave `content` null.  Fall back to it.
            if (contentNode.isNull() || contentNode.isMissingNode()) {
                JsonNode reasoningNode = messageNode.path("reasoning");
                if (!reasoningNode.isNull() && !reasoningNode.isMissingNode()) {
                    contentNode = reasoningNode;
                    log.warn("content is null — falling back to reasoning field");
                }
            }

            if (contentNode.isNull() || contentNode.isMissingNode()) {
                log.error("OpenRouter content is null. Full message node: {}", messageNode);
                String finishReason = choices.get(0).path("finish_reason").asText("unknown");
                return new VerificationResult(false,
                        "AI model returned empty content (finish_reason: " + finishReason + "). Try again.");
            }

            String finishReason = choices.get(0).path("finish_reason").asText("stop");
            if ("length".equals(finishReason)) {
                log.warn("Response truncated (finish_reason: length)");
            }

            String rawContent = contentNode.asText();
            log.info("OpenRouter content: {}", rawContent);

            String cleaned = rawContent.trim();
            if (cleaned.startsWith("```")) {
                cleaned = cleaned.replaceAll("(?s)^```[a-z]*\\n?", "").replaceAll("```$", "").trim();
            }

            // If the text is not JSON (e.g. came from reasoning field), extract the
            // first {...} block that looks like our response schema.
            if (!cleaned.startsWith("{")) {
                int start = cleaned.lastIndexOf("{");
                int end   = cleaned.lastIndexOf("}");
                if (start != -1 && end > start) {
                    cleaned = cleaned.substring(start, end + 1);
                    log.info("Extracted JSON block from reasoning: {}", cleaned);
                }
            }

            if ("length".equals(finishReason) && !cleaned.endsWith("}")) {
                cleaned = repairTruncatedJson(cleaned);
                log.warn("Attempted JSON repair. Result: {}", cleaned);
            }

            try {
                JsonNode result  = mapper.readTree(cleaned);
                boolean  valid   = result.path("valid").asBoolean(false);
                String   summary = result.path("summary").asText("Verification complete.");
                return new VerificationResult(valid, summary, cleaned);
            } catch (Exception jsonEx) {
                // JSON parsing failed (e.g. truncated reasoning text).
                // Return the raw text so callers can do regex-based extraction.
                log.warn("JSON parse failed, returning raw text for caller extraction: {}", jsonEx.getMessage());
                return new VerificationResult(false, "raw_text", rawContent);
            }

        } catch (Exception e) {
            log.error("Failed to parse OpenRouter response: {}", responseBody, e);
            return new VerificationResult(false, "Could not parse AI response.");
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Utilities
    // ─────────────────────────────────────────────────────────────────────────

    private String encodeFileToBase64(String path) throws IOException {
        byte[] bytes = Files.readAllBytes(Paths.get(path));
        return Base64.getEncoder().encodeToString(bytes);
    }

    private String guessMime(String path) {
        String lower = path.toLowerCase();
        if (lower.endsWith(".png"))  return "image/png";
        if (lower.endsWith(".pdf"))  return "application/pdf";
        return "image/jpeg";
    }

    private String stripLeadingSlash(String path) {
        if (path.startsWith("/uploads/")) return path.substring("/uploads/".length());
        if (path.startsWith("uploads/"))  return path.substring("uploads/".length());
        if (path.startsWith("/"))         return path.substring(1);
        return path;
    }

    private String repairTruncatedJson(String truncated) {
        StringBuilder sb = new StringBuilder(truncated);
        int openObjects = 0, openArrays = 0;
        boolean inString = false, escape = false;
        for (int i = 0; i < sb.length(); i++) {
            char c = sb.charAt(i);
            if (escape)        { escape = false; continue; }
            if (c == '\\')     { escape = true;  continue; }
            if (c == '"')      { inString = !inString; continue; }
            if (inString)      continue;
            if (c == '{')      openObjects++;
            else if (c == '}') openObjects--;
            else if (c == '[') openArrays++;
            else if (c == ']') openArrays--;
        }
        if (inString) sb.append("\"");
        for (int i = 0; i < openArrays;  i++) sb.append("]");
        for (int i = 0; i < openObjects; i++) sb.append("}");
        return sb.toString();
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Result record
    // ─────────────────────────────────────────────────────────────────────────
    public record VerificationResult(boolean valid, String summary, String rawJson) {
        public VerificationResult(boolean valid, String summary) {
            this(valid, summary, null);
        }
    }
}