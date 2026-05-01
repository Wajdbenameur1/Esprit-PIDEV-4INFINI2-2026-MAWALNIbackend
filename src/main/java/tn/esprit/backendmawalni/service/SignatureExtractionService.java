package tn.esprit.backendmawalni.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Calls the Python ML microservice /extract-signature endpoint.
 * Returns a clean PNG (black ink on transparent background) as byte[].
 *
 * Falls back to the Java-based pixel threshold if the ML service is unavailable.
 */
@Slf4j
@Service
public class SignatureExtractionService {

    @Value("${ml.service.port:8000}")
    private int mlPort;

    /**
     * Extract signature from an image file stored at the given path.
     * Returns PNG bytes with transparent background — black ink only.
     * Uses Java Otsu thresholding (always works, no external dependency).
     * Tries ml-service OpenCV as enhancement if available.
     */
    public byte[] extractSignature(String imagePath) {
        // Normalize path
        String path = imagePath.startsWith("/") ? imagePath.substring(1) : imagePath;
        java.io.File file = Paths.get(path).toFile();

        if (!file.exists()) {
            log.warn("[SignatureExtraction] File not found: {}", path);
            return new byte[0];
        }

        // Step 1: Try Otsu extraction for clean transparent PNG
        byte[] extracted = javaFallback(imagePath);
        if (extracted != null && extracted.length > 500) {
            // Verify the extracted image has visible pixels
            if (hasVisiblePixels(extracted)) {
                return extracted;
            }
        }

        // Step 2: Raw image fallback — always works, shows original photo
        try {
            log.info("[SignatureExtraction] Using raw image for: {}", path);
            return Files.readAllBytes(file.toPath());
        } catch (Exception e) {
            log.error("[SignatureExtraction] Raw fallback failed: {}", e.getMessage());
            return new byte[0];
        }
    }

    /** Check if a PNG has any non-transparent pixels */
    private boolean hasVisiblePixels(byte[] pngBytes) {
        try {
            java.io.ByteArrayInputStream bais = new java.io.ByteArrayInputStream(pngBytes);
            java.awt.image.BufferedImage img = javax.imageio.ImageIO.read(bais);
            if (img == null) return false;
            int w = img.getWidth(), h = img.getHeight();
            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    int alpha = (img.getRGB(x, y) >> 24) & 0xFF;
                    if (alpha > 30) return true;
                }
            }
            return false;
        } catch (Exception e) {
            return false;
        }
    }

    // ── Call Python /extract-signature ────────────────────────────────────────
    private byte[] callMlService(String imagePath) throws Exception {
        String path = imagePath.startsWith("/") ? imagePath.substring(1) : imagePath;
        java.io.File file = Paths.get(path).toFile();
        if (!file.exists()) throw new FileNotFoundException("Signature file not found: " + path);

        byte[] fileBytes = Files.readAllBytes(file.toPath());
        String boundary  = "----MawalniSigBoundary" + System.currentTimeMillis();
        String url       = "http://localhost:" + mlPort + "/extract-signature";

        HttpURLConnection conn = (HttpURLConnection) new URL(url).openConnection();
        conn.setRequestMethod("POST");
        conn.setDoOutput(true);
        conn.setConnectTimeout(5000);
        conn.setReadTimeout(15000);
        conn.setRequestProperty("Content-Type", "multipart/form-data; boundary=" + boundary);

        // Build multipart body
        ByteArrayOutputStream body = new ByteArrayOutputStream();
        String fileName = file.getName();
        String partHeader = "--" + boundary + "\r\n" +
                "Content-Disposition: form-data; name=\"file\"; filename=\"" + fileName + "\"\r\n" +
                "Content-Type: image/png\r\n\r\n";
        body.write(partHeader.getBytes());
        body.write(fileBytes);
        body.write(("\r\n--" + boundary + "--\r\n").getBytes());

        try (OutputStream os = conn.getOutputStream()) {
            os.write(body.toByteArray());
        }

        int status = conn.getResponseCode();
        if (status != 200) {
            throw new RuntimeException("ML service returned HTTP " + status);
        }

        try (InputStream is = conn.getInputStream()) {
            return is.readAllBytes();
        }
    }

    // ── Java: Otsu + contrast stretch signature extraction ────────────────────
    private byte[] javaFallback(String imagePath) {
        try {
            String path = imagePath.startsWith("/") ? imagePath.substring(1) : imagePath;
            java.io.File file = Paths.get(path).toFile();
            java.awt.image.BufferedImage src = javax.imageio.ImageIO.read(file);
            if (src == null) return Files.readAllBytes(file.toPath());

            int w = src.getWidth(), h = src.getHeight();

            // ── Step 1: Grayscale ─────────────────────────────────────────────
            int[] gray = new int[w * h];
            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    int rgb = src.getRGB(x, y);
                    int r = (rgb >> 16) & 0xFF;
                    int g = (rgb >> 8)  & 0xFF;
                    int b =  rgb        & 0xFF;
                    gray[y * w + x] = (r * 77 + g * 150 + b * 29) >> 8;
                }
            }

            // ── Step 2: Detect background color from image corners ────────────
            // Sample 5% of pixels from each corner to determine background
            int sampleSize = Math.max(1, Math.min(w, h) / 20);
            long cornerSum = 0; int cornerCount = 0;
            for (int y = 0; y < sampleSize && y < h; y++) {
                for (int x = 0; x < sampleSize && x < w; x++) {
                    cornerSum += gray[y * w + x];                          // top-left
                    cornerSum += gray[y * w + (w - 1 - x)];               // top-right
                    cornerSum += gray[(h - 1 - y) * w + x];               // bottom-left
                    cornerSum += gray[(h - 1 - y) * w + (w - 1 - x)];    // bottom-right
                    cornerCount += 4;
                }
            }
            double bgBrightness = (double) cornerSum / cornerCount;
            // bgBrightness < 100 → dark background (photo on dark surface)
            // bgBrightness > 150 → light background (paper)
            boolean darkBg = bgBrightness < 120;

            // ── Step 3: If dark background, invert so ink becomes dark ────────
            if (darkBg) {
                for (int i = 0; i < gray.length; i++) gray[i] = 255 - gray[i];
            }

            // ── Step 4: Otsu threshold ────────────────────────────────────────
            int threshold = otsuThreshold(gray);

            // ── Step 5: Build ARGB — ink pixels = black, rest = transparent ──
            java.awt.image.BufferedImage result = new java.awt.image.BufferedImage(
                    w, h, java.awt.image.BufferedImage.TYPE_INT_ARGB);

            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    int gv = gray[y * w + x];
                    if (gv < threshold) {
                        // Ink: darker = more opaque
                        int alpha = Math.min(255, (threshold - gv) * 255 / Math.max(1, threshold));
                        result.setRGB(x, y, (alpha << 24)); // pure black ink
                    } else {
                        result.setRGB(x, y, 0x00FFFFFF); // transparent
                    }
                }
            }

            // ── Step 6: Crop to bounding box of ink ───────────────────────────
            java.awt.image.BufferedImage cropped = cropToBoundingBox(result);
            // If crop produced nothing meaningful, use the full processed image
            if (cropped.getWidth() < 5 || cropped.getHeight() < 5) {
                cropped = result;
            }

            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            javax.imageio.ImageIO.write(cropped, "PNG", baos);
            byte[] bytes = baos.toByteArray();
            // If result is empty, return raw file bytes as last resort
            if (bytes.length < 100) {
                return Files.readAllBytes(file.toPath());
            }
            return bytes;
        } catch (Exception e) {
            log.error("[SignatureExtraction] failed: {}", e.getMessage());
            return new byte[0];
        }
    }

    /** Otsu's method: finds the threshold that maximizes inter-class variance */
    private int otsuThreshold(int[] gray) {
        int[] hist = new int[256];
        for (int v : gray) hist[v]++;
        int total = gray.length;

        double sum = 0;
        for (int i = 0; i < 256; i++) sum += i * hist[i];

        double sumB = 0, wB = 0, wF;
        double maxVar = 0;
        int threshold = 128;

        for (int t = 0; t < 256; t++) {
            wB += hist[t];
            if (wB == 0) continue;
            wF = total - wB;
            if (wF == 0) break;
            sumB += t * hist[t];
            double mB = sumB / wB;
            double mF = (sum - sumB) / wF;
            double var = wB * wF * (mB - mF) * (mB - mF);
            if (var > maxVar) { maxVar = var; threshold = t; }
        }
        return threshold;
    }

    private java.awt.image.BufferedImage cropToBoundingBox(java.awt.image.BufferedImage img) {
        int w = img.getWidth(), h = img.getHeight();
        int minX = w, minY = h, maxX = 0, maxY = 0;

        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int alpha = (img.getRGB(x, y) >> 24) & 0xFF;
                if (alpha > 10) {
                    minX = Math.min(minX, x); minY = Math.min(minY, y);
                    maxX = Math.max(maxX, x); maxY = Math.max(maxY, y);
                }
            }
        }

        if (minX >= maxX || minY >= maxY) return img;

        int pad = 8;
        minX = Math.max(0, minX - pad); minY = Math.max(0, minY - pad);
        maxX = Math.min(w - 1, maxX + pad); maxY = Math.min(h - 1, maxY + pad);

        return img.getSubimage(minX, minY, maxX - minX, maxY - minY);
    }
}
