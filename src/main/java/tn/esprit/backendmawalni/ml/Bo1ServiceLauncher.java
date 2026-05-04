package tn.esprit.backendmawalni.ml;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.file.*;
import java.util.List;

/**
 * Launches the BO1 / DSO1 Risk Prediction FastAPI microservice on port 8001.
 * Uses mawalni_dso1_api/main.py and model files from mawalni_dso1_api/models/.
 */
@Slf4j
@Component
public class Bo1ServiceLauncher {

    @Value("${dso1.service.port:8001}")
    private int bo1Port;

    @Value("${dso1.service.enabled:true}")
    private boolean enabled;

    @Value("${ml.service.python:}")
    private String configuredPython;

    private Process uvicornProcess;

    private static final String[] MODEL_FILES = {
        "clf_model.pkl",
        "ld1_minmax.pkl",
        "lda_model.pkl",
        "scaler_lda.pkl",
        "scaler_sup.pkl",
    };

    @PostConstruct
    public void start() {
        if (!enabled) { log.info("[BO1] Disabled."); return; }
        if (isRunning()) { log.info("[BO1] Already running on port {}", bo1Port); return; }
        try {
            Path workDir = prepareTempDir();
            launchUvicorn(workDir);
            waitUntilReady(30);
        } catch (Exception e) {
            log.error("[BO1] Failed to start: {} — risk prediction will use fallback.", e.getMessage());
        }
    }

    @PreDestroy
    public void stop() {
        if (uvicornProcess != null && uvicornProcess.isAlive()) {
            log.info("[BO1] Stopping process...");
            uvicornProcess.destroyForcibly();
        }
    }

    private Path prepareTempDir() throws Exception {
        Path workDir   = Path.of(System.getProperty("java.io.tmpdir"), "mawalni-bo1-service");
        Path modelsDir = workDir.resolve("models");
        Files.createDirectories(modelsDir);

        // Copy main.py from mawalni_dso1_api/
        Path mainPy = findDso1Dir().resolve("main.py");
        if (Files.exists(mainPy)) {
            Files.copy(mainPy, workDir.resolve("main.py"), StandardCopyOption.REPLACE_EXISTING);
            log.info("[BO1] Copied main.py from {}", mainPy);
        } else {
            throw new FileNotFoundException("mawalni_dso1_api/main.py not found at: " + mainPy);
        }

        // Copy requirements.txt
        Path reqTxt = findDso1Dir().resolve("requirements.txt");
        if (Files.exists(reqTxt)) {
            Files.copy(reqTxt, workDir.resolve("requirements.txt"), StandardCopyOption.REPLACE_EXISTING);
        }

        // Copy model files from mawalni_dso1_api/models/
        Path srcModels = findDso1Dir().resolve("models");
        for (String file : MODEL_FILES) {
            Path src  = srcModels.resolve(file);
            Path dest = modelsDir.resolve(file);
            if (Files.exists(src)) {
                Files.copy(src, dest, StandardCopyOption.REPLACE_EXISTING);
                log.debug("[BO1] Copied model: {}", file);
            } else {
                log.warn("[BO1] Model file not found: {}", src);
            }
        }

        log.info("[BO1] Work directory: {}", workDir);
        return workDir;
    }

    private Path findDso1Dir() {
        for (String candidate : List.of(
                "mawalni_dso1_api",
                "../mawalni_dso1_api",
                "backend-mawalni/mawalni_dso1_api")) {
            Path p = Path.of(candidate);
            if (Files.exists(p.resolve("main.py"))) return p;
        }
        return Path.of("mawalni_dso1_api");
    }

    private void launchUvicorn(Path workDir) throws Exception {
        installDependencies(workDir);
        String python = detectPython();
        List<String> cmd = List.of(
            python, "-m", "uvicorn", "main:app",
            "--host", "0.0.0.0",
            "--port", String.valueOf(bo1Port),
            "--log-level", "info"
        );
        log.info("[BO1] Starting: {}", String.join(" ", cmd));

        ProcessBuilder pb = new ProcessBuilder(cmd);
        pb.directory(workDir.toFile());
        pb.redirectErrorStream(true);
        pb.environment().putAll(System.getenv());
        pb.environment().put("PYTHONIOENCODING", "utf-8");
        pb.environment().put("PYTHONUTF8", "1");

        uvicornProcess = pb.start();

        Thread logThread = new Thread(() -> {
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(uvicornProcess.getInputStream()))) {
                String line;
                while ((line = reader.readLine()) != null) log.info("[BO1-FastAPI] {}", line);
            } catch (IOException ignored) {}
        }, "bo1-service-log");
        logThread.setDaemon(true);
        logThread.start();
    }

    private void installDependencies(Path workDir) {
        Path reqFile = workDir.resolve("requirements.txt");
        if (!Files.exists(reqFile)) return;
                                                                                    log.info("[BO1] Installing/verifying Python dependencies...");
        try {
            ProcessBuilder pipPb = new ProcessBuilder(
                detectPython(), "-m", "pip", "install", "-r", reqFile.toString(), "-q", "--exists-action", "i"
            );
            pipPb.redirectErrorStream(true);
            pipPb.environment().putAll(System.getenv());
            Process pip = pipPb.start();
            try (BufferedReader r = new BufferedReader(new InputStreamReader(pip.getInputStream()))) {
                String line; while ((line = r.readLine()) != null) log.debug("[BO1-pip] {}", line);
            }
            int exit = pip.waitFor();
            if (exit != 0) log.warn("[BO1] pip install exited with code {}", exit);
            else log.info("[BO1] Dependencies verified.");
        } catch (Exception e) { log.warn("[BO1] pip install failed: {}", e.getMessage()); }
    }

    private void waitUntilReady(int maxSeconds) {
        String healthUrl = "http://localhost:" + bo1Port + "/health";
        for (int i = 0; i < maxSeconds; i++) {
            try {
                Thread.sleep(1000);
                HttpURLConnection conn = (HttpURLConnection) new URL(healthUrl).openConnection();
                conn.setConnectTimeout(1000); conn.setReadTimeout(1000);
                if (conn.getResponseCode() == 200) {
                    log.info("[BO1] FastAPI ready on port {} ✓", bo1Port); return;
                }
            } catch (Exception ignored) {}
        }
        log.warn("[BO1] FastAPI did not respond within {}s — will use fallback.", maxSeconds);
    }

    private boolean isRunning() {
        try {
            HttpURLConnection conn = (HttpURLConnection)
                new URL("http://localhost:" + bo1Port + "/health").openConnection();
            conn.setConnectTimeout(500);
            return conn.getResponseCode() == 200;
        } catch (Exception e) { return false; }
    }

    private String detectPython() {
        if (configuredPython != null && !configuredPython.isBlank()) return configuredPython;
        for (String c : List.of("py", "python", "python3", "python3.13", "python3.11")) {
            try {
                ProcessBuilder pb = new ProcessBuilder(c, "--version");
                pb.environment().put("PATH", System.getenv("PATH"));
                Process p = pb.redirectErrorStream(true).start();
                String out = new String(p.getInputStream().readAllBytes()).trim();
                if (p.waitFor() == 0 && out.contains("Python")) return c;
            } catch (Exception ignored) {}
        }
        return "python";
    }
}
