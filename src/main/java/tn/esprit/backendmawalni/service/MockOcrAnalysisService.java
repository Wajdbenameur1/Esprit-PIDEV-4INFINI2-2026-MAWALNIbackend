package tn.esprit.backendmawalni.service;

import net.sourceforge.tess4j.ITesseract;
import net.sourceforge.tess4j.Tesseract;
import net.sourceforge.tess4j.TesseractException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Service;
import tn.esprit.backendmawalni.dto.OcrAnalysisResult;
import tn.esprit.backendmawalni.entities.BlockedAccount;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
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
            String normalizedPath = normalizeTessdataPath(tessdataPath);

            System.out.println("========== OCR DEBUG ==========");
            System.out.println("TESSDATA PATH = " + normalizedPath);
            System.out.println("OCR FILE = " + file.getAbsolutePath());
            System.out.println("FILE EXISTS = " + file.exists());
            System.out.println("FILE SIZE = " + file.length());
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

            File preparedFile = prepareImageForOcr(file);

            ITesseract tesseract = new Tesseract();
            tesseract.setDatapath(normalizedPath);
            tesseract.setLanguage("eng");
            tesseract.setPageSegMode(6);
            tesseract.setOcrEngineMode(1);
            tesseract.setTessVariable("user_defined_dpi", "300");
            tesseract.setTessVariable("preserve_interword_spaces", "1");

            String extractedText = tesseract.doOCR(preparedFile);
            String normalizedText = normalizeText(extractedText);

            Double detectedAmount = extractAmount(normalizedText);
            String detectedRib = extractRib(normalizedText);
            String detectedReference = extractReference(normalizedText);
            LocalDateTime detectedDate = extractPaymentDate(normalizedText);

            System.out.println("========== OCR RESULT ==========");
            System.out.println("EXTRACTED TEXT = \n" + extractedText);
            System.out.println("NORMALIZED TEXT = \n" + normalizedText);
            System.out.println("DETECTED AMOUNT = " + detectedAmount);
            System.out.println("DETECTED RIB = " + detectedRib);
            System.out.println("DETECTED REFERENCE = " + detectedReference);
            System.out.println("DETECTED DATE = " + detectedDate);
            System.out.println("================================");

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

    private String normalizeTessdataPath(String path) {
        if (path == null) {
            return "";
        }

        return path.trim()
                .replace("/", File.separator)
                .replace("\\", File.separator);
    }

    private File prepareImageForOcr(File originalFile) {
        try {
            BufferedImage input = ImageIO.read(originalFile);

            if (input == null) {
                return originalFile;
            }

            int scale = 3;
            int width = input.getWidth() * scale;
            int height = input.getHeight() * scale;

            BufferedImage grayImage = new BufferedImage(width, height, BufferedImage.TYPE_BYTE_GRAY);
            Graphics2D g = grayImage.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.drawImage(input, 0, 0, width, height, null);
            g.dispose();

            BufferedImage binaryImage = new BufferedImage(width, height, BufferedImage.TYPE_BYTE_BINARY);

            for (int y = 0; y < height; y++) {
                for (int x = 0; x < width; x++) {
                    int rgb = grayImage.getRGB(x, y);
                    int gray = rgb & 0xFF;

                    int value = gray < 185 ? Color.BLACK.getRGB() : Color.WHITE.getRGB();
                    binaryImage.setRGB(x, y, value);
                }
            }

            File preparedFile = File.createTempFile("payment-proof-ocr-", ".png");
            ImageIO.write(binaryImage, "png", preparedFile);

            System.out.println("PREPARED OCR IMAGE = " + preparedFile.getAbsolutePath());

            return preparedFile;

        } catch (Exception e) {
            System.out.println("Image preparation failed, using original file: " + e.getMessage());
            return originalFile;
        }
    }

    private String normalizeText(String text) {
        if (text == null) {
            return "";
        }

        return text
                .replace("\r", "\n")
                .replaceAll("(?i)t\\s*n\\s*d", " TND ")
                .replaceAll("[ \t]+", " ")
                .replaceAll("\\n{2,}", "\n")
                .trim();
    }

    private Double extractAmount(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }

        Pattern[] patterns = new Pattern[]{
                Pattern.compile("(?i)(amount\\s*to\\s*transfer|amount|montant|somme|total)\\s*[:\\-]?\\s*([0-9]{1,9}(?:[\\s.,][0-9]{3})*(?:[.,][0-9]{1,2})?)\\s*(TND)?"),
                Pattern.compile("(?i)\\b([0-9]{1,9}(?:[\\s.,][0-9]{3})*(?:[.,][0-9]{1,2})?)\\s*TND\\b"),
                Pattern.compile("\\b([0-9]{3,9}(?:[.,][0-9]{1,2})?)\\b")
        };

        for (Pattern pattern : patterns) {
            Matcher matcher = pattern.matcher(text);

            while (matcher.find()) {
                String raw = matcher.group(matcher.groupCount());

                if (raw == null || raw.isBlank()) {
                    continue;
                }

                String digitsOnly = raw.replaceAll("\\D", "");

                if (digitsOnly.length() > 9) {
                    continue;
                }

                Double parsed = parseAmount(raw);

                if (parsed != null && parsed > 0) {
                    return parsed;
                }
            }
        }

        return null;
    }

    private Double parseAmount(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }

        String value = raw.trim()
                .replaceAll("[^0-9,\\.\\s]", "")
                .replace(" ", "")
                .replace(",", ".");

        if (value.isBlank()) {
            return null;
        }

        int dotCount = value.length() - value.replace(".", "").length();

        if (dotCount > 1) {
            int lastDot = value.lastIndexOf('.');
            value = value.substring(0, lastDot).replace(".", "") + "." + value.substring(lastDot + 1);
        }

        try {
            return Double.parseDouble(value);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private String extractRib(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }

        Pattern[] patterns = new Pattern[]{
                Pattern.compile("(?i)(rib|iban|account|compte)\\s*[:\\-]?\\s*([0-9\\s]{10,35})"),
                Pattern.compile("\\b([0-9][0-9\\s]{18,35}[0-9])\\b")
        };

        for (Pattern pattern : patterns) {
            Matcher matcher = pattern.matcher(text);

            while (matcher.find()) {
                String candidate = matcher.group(matcher.groupCount())
                        .replaceAll("\\s+", "")
                        .trim();

                if (candidate.matches("\\d{20}")) {
                    return candidate;
                }
            }
        }

        return null;
    }

    private String extractReference(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }

        Pattern[] patterns = new Pattern[]{
                Pattern.compile("(?i)(reference|référence|ref|txn|transaction)\\s*[:\\-]?\\s*([A-Z0-9\\-_/]{3,50})"),
                Pattern.compile("\\b(REF[-_/]?[0-9A-Z\\-_/]{3,50})\\b", Pattern.CASE_INSENSITIVE),
                Pattern.compile("\\b(TXN[-_/]?[0-9A-Z\\-_/]{3,50})\\b", Pattern.CASE_INSENSITIVE)
        };

        for (Pattern pattern : patterns) {
            Matcher matcher = pattern.matcher(text);

            if (matcher.find()) {
                return matcher.group(matcher.groupCount()).trim();
            }
        }

        return null;
    }

    private LocalDateTime extractPaymentDate(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }

        Pattern[] patterns = new Pattern[]{
                Pattern.compile("\\b(\\d{2}/\\d{2}/\\d{4})\\b"),
                Pattern.compile("\\b(\\d{2}-\\d{2}-\\d{4})\\b"),
                Pattern.compile("\\b(\\d{4}-\\d{2}-\\d{2})\\b")
        };

        for (Pattern pattern : patterns) {
            Matcher matcher = pattern.matcher(text);

            if (matcher.find()) {
                String rawDate = matcher.group(1);

                try {
                    LocalDate parsedDate;

                    if (rawDate.contains("/")) {
                        parsedDate = LocalDate.parse(
                                rawDate,
                                DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale.FRANCE)
                        );
                    } else if (rawDate.matches("\\d{2}-\\d{2}-\\d{4}")) {
                        parsedDate = LocalDate.parse(
                                rawDate,
                                DateTimeFormatter.ofPattern("dd-MM-yyyy", Locale.FRANCE)
                        );
                    } else {
                        parsedDate = LocalDate.parse(
                                rawDate,
                                DateTimeFormatter.ofPattern("yyyy-MM-dd", Locale.FRANCE)
                        );
                    }

                    return LocalDateTime.of(parsedDate, LocalTime.MIN);

                } catch (Exception ignored) {
                }
            }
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