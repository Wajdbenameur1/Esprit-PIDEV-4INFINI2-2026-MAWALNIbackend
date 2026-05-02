package tn.esprit.backendmawalni.ml;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.file.*;
import java.util.List;

/**
 * Launches the FastAPI ML microservice as a subprocess when Spring Boot starts.
 * Copies model files from classpath resources/ml/ to a temp directory,
 * then starts: uvicorn main:app --host 0.0.0.0 --port 8000
 *
 * Shuts down the process cleanly when Spring stops.
 */
@Slf4j
@Component
public class MlServiceLauncher {

    @Value("${ml.service.port:8000}")
    private int mlPort;

    @Value("${ml.service.enabled:true}")
    private boolean enabled;

    @Value("${ml.service.python:}")
    private String configuredPython;

    private Process uvicornProcess;

    // Fichiers modèles des collègues (.joblib)
    private static final String[] MODEL_FILES = {
            "bo3_model.joblib",
            "bo3_label_encoder.joblib",
            "bo3_metadata.json",
            "bo4_regression_model.joblib",
            "bo4_classification_model.joblib",
            "bo4_metadata.json",
    };

    // Fichiers modèles fraud-ml (Elbheyem — .pkl)
    private static final String[] FRAUD_MODEL_FILES = {
            "fraud_model.pkl",
            "pca.pkl",
            "scaler.pkl"
    };

    @PostConstruct
    public void start() {
        if (!enabled) {
            log.info("[MlService] Disabled — skipping launch.");
            return;
        }

        // Check if already running (e.g. dev hot-reload)
        if (isRunning()) {
            log.info("[MlService] Already running on port {}", mlPort);
            return;
        }

        try {
            Path workDir = prepareTempDir();
            launchUvicorn(workDir);
            waitUntilReady(30);
        } catch (Exception e) {
            log.error("[MlService] Failed to start FastAPI: {} — ML features will use rule-based fallback.", e.getMessage());
        }
    }

    @PreDestroy
    public void stop() {
        if (uvicornProcess != null && uvicornProcess.isAlive()) {
            log.info("[MlService] Stopping FastAPI process...");
            uvicornProcess.destroyForcibly();
        }
    }

    // ── Prepare temp directory ────────────────────────────────────────────────

    private Path prepareTempDir() throws Exception {
        Path workDir = Path.of(System.getProperty("java.io.tmpdir"), "mawalni-ml-service");
        Files.createDirectories(workDir);
        Path modelsDir = workDir.resolve("models");
        Files.createDirectories(modelsDir);

        Path mlServiceDir = findMlServiceDir();

        // Cherche main.py OU fraud_api.py selon le dossier trouvé
        Path mainPy = mlServiceDir.resolve("main.py");
        if (!Files.exists(mainPy)) {
            mainPy = mlServiceDir.resolve("fraud_api.py");
        }
        if (Files.exists(mainPy)) {
            // Toujours copier sous le nom main.py pour que uvicorn fonctionne
            Files.copy(mainPy, workDir.resolve("main.py"), StandardCopyOption.REPLACE_EXISTING);
            log.info("[MlService] Copied {} → main.py", mainPy.getFileName());
        } else {
            writeEmbeddedMainPy(workDir.resolve("main.py"));
        }

        // Copy requirements.txt
        Path reqTxt = mlServiceDir.resolve("requirements.txt");
        if (Files.exists(reqTxt)) {
            Files.copy(reqTxt, workDir.resolve("requirements.txt"), StandardCopyOption.REPLACE_EXISTING);
        } else {
            writeEmbeddedRequirements(workDir.resolve("requirements.txt"));
        }

        // Copy model files des collègues depuis classpath resources/ml/
        for (String file : MODEL_FILES) {
            Path dest = modelsDir.resolve(file);
            try {
                ClassPathResource res = new ClassPathResource("ml/" + file);
                try (InputStream is = res.getInputStream()) {
                    Files.copy(is, dest, StandardCopyOption.REPLACE_EXISTING);
                    log.debug("[MlService] Copied model: {}", file);
                }
            } catch (Exception e) {
                log.warn("[MlService] Could not copy {}: {}", file, e.getMessage());
            }
        }

        // Copy fraud-ml model files (.pkl) depuis le dossier fraud-ml du projet
        for (String file : FRAUD_MODEL_FILES) {
            Path src = mlServiceDir.resolve(file);
            if (Files.exists(src)) {
                Files.copy(src, workDir.resolve(file), StandardCopyOption.REPLACE_EXISTING);
                Files.copy(src, modelsDir.resolve(file), StandardCopyOption.REPLACE_EXISTING);
                log.info("[MlService] Copied fraud model: {}", file);
            } else {
                log.debug("[MlService] Fraud model not found (normal si pas fraud-ml): {}", file);
            }
        }

        log.info("[MlService] Work directory: {}", workDir);
        return workDir;
    }

    private Path findMlServiceDir() {
        // 1. Cherche d'abord ml-service (BO3/BO4 + credit-score + comments)
        for (String candidate : List.of("ml-service", "../ml-service", "backend-mawalni/ml-service")) {
            Path p = Path.of(candidate);
            if (Files.exists(p.resolve("main.py"))) {
                log.info("[MlService] Found ml-service directory: {}", p.toAbsolutePath());
                return p;
            }
        }

        // 2. Fallback fraud-ml si ml-service introuvable
        for (String candidate : List.of("fraud-ml", "../fraud-ml")) {
            Path p = Path.of(candidate);
            if (Files.exists(p.resolve("fraud_api.py"))) {
                log.info("[MlService] Found fraud-ml directory: {}", p.toAbsolutePath());
                return p;
            }
        }

        log.warn("[MlService] No ML service directory found — using fallback 'ml-service'");
        return Path.of("ml-service");
    }

    // ── Launch uvicorn ────────────────────────────────────────────────────────

    private void launchUvicorn(Path workDir) throws Exception {
        installDependencies(workDir);

        String python = detectPython();
        List<String> cmd = List.of(
                python, "-m", "uvicorn", "main:app",
                "--host", "0.0.0.0",
                "--port", String.valueOf(mlPort),
                "--log-level", "info"
        );

        log.info("[MlService] Starting: {}", String.join(" ", cmd));

        ProcessBuilder pb = new ProcessBuilder(cmd);
        pb.directory(workDir.toFile());
        pb.redirectErrorStream(true);
        pb.environment().putAll(System.getenv());

        uvicornProcess = pb.start();

        Thread logThread = new Thread(() -> {
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(uvicornProcess.getInputStream()))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    log.info("[FastAPI] {}", line);
                }
            } catch (IOException ignored) {}
        }, "ml-service-log");
        logThread.setDaemon(true);
        logThread.start();
    }

    private void installDependencies(Path workDir) {
        Path reqFile = workDir.resolve("requirements.txt");
        if (!Files.exists(reqFile)) return;

        log.info("[MlService] Installing/verifying Python dependencies...");
        try {
            ProcessBuilder pipPb = new ProcessBuilder(
                    detectPython(), "-m", "pip", "install", "-r", reqFile.toString(), "-q", "--exists-action", "i"
            );
            pipPb.redirectErrorStream(true);
            pipPb.environment().putAll(System.getenv());
            Process pip = pipPb.start();

            try (BufferedReader r = new BufferedReader(new InputStreamReader(pip.getInputStream()))) {
                String line;
                while ((line = r.readLine()) != null) log.debug("[pip] {}", line);
            }
            int exit = pip.waitFor();
            if (exit != 0) log.warn("[MlService] pip install exited with code {}", exit);
            else log.info("[MlService] Dependencies verified/installed.");
        } catch (Exception e) {
            log.warn("[MlService] pip install failed: {}", e.getMessage());
        }
    }

    // ── Wait until ready ──────────────────────────────────────────────────────

    private void waitUntilReady(int maxSeconds) {
        String healthUrl = "http://localhost:" + mlPort + "/health";
        for (int i = 0; i < maxSeconds; i++) {
            try {
                Thread.sleep(1000);
                HttpURLConnection conn = (HttpURLConnection) new URL(healthUrl).openConnection();
                conn.setConnectTimeout(1000);
                conn.setReadTimeout(1000);
                if (conn.getResponseCode() == 200) {
                    log.info("[MlService] FastAPI ready on port {} ✓", mlPort);
                    return;
                }
            } catch (Exception ignored) {}
        }
        log.warn("[MlService] FastAPI did not respond within {}s — will use fallback.", maxSeconds);
    }

    private boolean isRunning() {
        try {
            HttpURLConnection conn = (HttpURLConnection)
                    new URL("http://localhost:" + mlPort + "/health").openConnection();
            conn.setConnectTimeout(500);
            return conn.getResponseCode() == 200;
        } catch (Exception e) {
            return false;
        }
    }

    // ── Python detection ──────────────────────────────────────────────────────

    private String detectPython() {
        if (configuredPython != null && !configuredPython.isBlank()) {
            log.info("[MlService] Using configured Python: {}", configuredPython);
            return configuredPython;
        }
        for (String candidate : List.of("py", "python", "python3", "python3.13", "python3.11", "python3.10")) {
            try {
                ProcessBuilder pb = new ProcessBuilder(candidate, "--version");
                pb.environment().put("PATH", System.getenv("PATH"));
                Process p = pb.redirectErrorStream(true).start();
                String output = new String(p.getInputStream().readAllBytes()).trim();
                if (p.waitFor() == 0 && output.contains("Python")) {
                    log.info("[MlService] Found Python: {} → {}", candidate, output);
                    return candidate;
                }
            } catch (Exception ignored) {}
        }
        log.warn("[MlService] No Python found — trying 'python' as last resort");
        return "python";
    }

    // ── Embedded fallbacks ────────────────────────────────────────────────────

    private void writeEmbeddedRequirements(Path dest) throws IOException {
        String content = "fastapi==0.111.0\nuvicorn[standard]==0.29.0\njoblib==1.4.2\n" +
                "scikit-learn==1.4.2\nxgboost==2.0.3\nnumpy==1.26.4\npydantic==2.7.1\n";
        Files.writeString(dest, content);
    }

    private void writeEmbeddedMainPy(Path dest) throws IOException {
        try {
            ClassPathResource res = new ClassPathResource("ml-service/main.py");
            try (InputStream is = res.getInputStream()) {
                Files.copy(is, dest, StandardCopyOption.REPLACE_EXISTING);
                return;
            }
        } catch (Exception ignored) {}
        Files.writeString(dest,
                "from fastapi import FastAPI\napp = FastAPI()\n" +
                        "@app.get('/health')\ndef h(): return {'status':'ok'}\n");
    }
}