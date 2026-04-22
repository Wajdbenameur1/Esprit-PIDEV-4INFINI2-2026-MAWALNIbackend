package tn.esprit.backendmawalni.service;

import net.sourceforge.tess4j.ITesseract;
import net.sourceforge.tess4j.Tesseract;
import net.sourceforge.tess4j.TesseractException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Service;
import tn.esprit.backendmawalni.dto.OcrAnalysisResult;
import tn.esprit.backendmawalni.entities.BlockedAccount;

import java.io.File;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
@Primary
public class MockOcrAnalysisService implements OcrAnalysisService {

    @Value("${ocr.tessdata.path:}")
    private String tessdataPath;

    @Override
    public OcrAnalysisResult analyzePaymentProof(File file, BlockedAccount blockedAccount) {
        try {
            // ✅ Fix Windows: normaliser les slashes
            String normalizedPath = tessdataPath.replace("/", "\\");

            System.out.println("========== OCR DEBUG ==========");
            System.out.println("TESSDATA PATH = " + normalizedPath);
            System.out.println("OCR FILE = " + file.getAbsolutePath());
            System.out.println("FILE EXISTS = " + file.exists());
            System.out.println("================================");

            File tessFolder = new File(normalizedPath);
            File engFile = new File(tessFolder, "eng.traineddata");

            System.out.println("FOLDER EXISTS = " + tessFolder.exists());
            System.out.println("IS DIRECTORY = " + tessFolder.isDirectory());
            System.out.println("ENG FILE EXISTS = " + engFile.exists());

            if (!tessFolder.exists() || !tessFolder.isDirectory()) {
                System.out.println("tessdata folder not found: " + normalizedPath);
                return emptyResult();
            }

            if (!engFile.exists()) {
                System.out.println("eng.traineddata not found in: " + normalizedPath);
                return emptyResult();
            }

            ITesseract tesseract = new Tesseract();
            tesseract.setDatapath(normalizedPath);
            tesseract.setLanguage("eng");

            String extractedText = tesseract.doOCR(file);
            String normalizedText = normalizeText(extractedText);

            Double detectedAmount       = extractAmount(normalizedText);
            String detectedRib          = extractRib(normalizedText);
            String detectedReference    = extractReference(normalizedText);
            LocalDateTime detectedDate  = extractPaymentDate(normalizedText);

            System.out.println("EXTRACTED TEXT = " + extractedText);
            System.out.println("DETECTED AMOUNT = " + detectedAmount);
            System.out.println("DETECTED RIB = " + detectedRib);
            System.out.println("DETECTED REFERENCE = " + detectedReference);
            System.out.println("DETECTED DATE = " + detectedDate);

            return OcrAnalysisResult.builder()
                    .extractedText(extractedText)
                    .detectedAmount(detectedAmount)
                    .detectedRib(detectedRib)
                    .detectedReference(detectedReference)
                    .detectedPaymentDate(detectedDate)
                    .score(0.0)
                    .suspicious(false)
                    .build();

        } catch (TesseractException e) {
            System.out.println("OCR TesseractException: " + e.getMessage());
            e.printStackTrace();
            return emptyResult();
        } catch (Exception e) {
            System.out.println("OCR failed: " + e.getMessage());
            e.printStackTrace();
            return emptyResult();
        }
    }

    private String normalizeText(String text) {
        if (text == null) return "";
        return text
                .replace("\r", "\n")
                .replaceAll("[ \t]+", " ")
                .replaceAll("(?i)tnd", " TND ")
                .trim();
    }

    private Double extractAmount(String text) {
        if (text == null || text.isBlank()) return null;
        Pattern[] patterns = new Pattern[]{
                Pattern.compile("(?i)(montant|amount|somme)\\s*[:\\-]?\\s*([0-9]{1,3}(?:[ .,][0-9]{3})*(?:[.,][0-9]{2})?)"),
                Pattern.compile("(?i)([0-9]{1,3}(?:[ .,][0-9]{3})*(?:[.,][0-9]{2})?)\\s*TND"),
                Pattern.compile("([0-9]{1,3}(?:[.,][0-9]{3})*(?:[.,][0-9]{2}))")
        };
        for (Pattern pattern : patterns) {
            Matcher matcher = pattern.matcher(text);
            while (matcher.find()) {
                Double parsed = parseAmount(matcher.group(matcher.groupCount()).trim());
                if (parsed != null && parsed > 0) return parsed;
            }
        }
        return null;
    }

    private Double parseAmount(String raw) {
        if (raw == null || raw.isBlank()) return null;
        String value = raw.replace(" ", "").replace(",", ".");
        int lastDot = value.lastIndexOf('.');
        if (lastDot > 0) {
            value = value.substring(0, lastDot).replace(".", "") + "." + value.substring(lastDot + 1);
        } else {
            value = value.replace(".", "");
        }
        try {
            return Double.parseDouble(value);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private String extractRib(String text) {
        if (text == null || text.isBlank()) return null;
        Pattern[] patterns = new Pattern[]{
                Pattern.compile("(?i)(rib|iban|compte)\\s*[:\\-]?\\s*([0-9 ]{10,30})"),
                Pattern.compile("\\b([0-9 ]{18,30})\\b")
        };
        for (Pattern pattern : patterns) {
            Matcher matcher = pattern.matcher(text);
            while (matcher.find()) {
                String candidate = matcher.group(matcher.groupCount()).replaceAll("\\s+", "");
                if (candidate.matches("\\d{10,30}")) return candidate;
            }
        }
        return null;
    }

    private String extractReference(String text) {
        if (text == null || text.isBlank()) return null;
        Pattern[] patterns = new Pattern[]{
                Pattern.compile("(?i)(reference|référence|ref|txn|transaction)\\s*[:\\-]?\\s*([A-Z0-9\\-]{4,40})"),
                Pattern.compile("\\b(REF[0-9A-Z\\-]{4,40})\\b"),
                Pattern.compile("\\b(TXN[0-9A-Z\\-]{4,40})\\b")
        };
        for (Pattern pattern : patterns) {
            Matcher matcher = pattern.matcher(text);
            if (matcher.find()) return matcher.group(matcher.groupCount()).trim();
        }
        return null;
    }

    private LocalDateTime extractPaymentDate(String text) {
        if (text == null || text.isBlank()) return null;
        Matcher matcher = Pattern.compile("\\b(\\d{2}/\\d{2}/\\d{4})\\b").matcher(text);
        if (matcher.find()) {
            try {
                return LocalDateTime.of(
                        java.time.LocalDate.parse(matcher.group(1),
                                DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale.FRANCE)),
                        java.time.LocalTime.MIN
                );
            } catch (Exception ignored) {}
        }
        return null;
    }

    private OcrAnalysisResult emptyResult() {
        return OcrAnalysisResult.builder()
                .extractedText(null)
                .detectedAmount(null)
                .detectedRib(null)
                .detectedReference(null)
                .detectedPaymentDate(null)
                .score(0.0)
                .suspicious(false)
                .build();
    }
}