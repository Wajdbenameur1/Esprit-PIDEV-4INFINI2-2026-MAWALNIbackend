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
 * Launches the BO2 Service Recommendation FastAPI microservice on port 8002.
 * Uses bo2_main.py from ml-service/ and model files from classpath resources/ml/.
 */
@Slf4j
@Component
public class Bo2ServiceLauncher {

    @Value("${bo2.service.port:8002}")
    private int bo2Port;

    @Value("${bo2.service.enabled:true}")
    private boolean enabled;

    @Value("${ml.service.python:}")
    private String configuredPython;

    private Process uvicornProcess;

    private static final String[] MODEL_FILES = {
        "bo2_kmeans.joblib",
        "bo2_scaler.joblib",
        "bo2_user_item_matrix.joblib",
        "bo2_user_similarity.joblib",
        "bo2_service_catalog.json",
        "bo2_metadata.json",
        "bo2_user_profiles.json",
    };

    @PostConstruct
    public void start() {
        if (!enabled) { log.info("[BO2] Disabled."); return; }
        if (isRunning()) { log.info("[BO2] Already running on port {}", bo2Port); return; }
        try {
            Path workDir = prepareTempDir();
            launchUvicorn(workDir);
            waitUntilReady(30);
        } catch (Exception e) {
            log.error("[BO2] Failed to start: {} — service recommendation will use fallback.", e.getMessage());
        }
    }

    @PreDestroy
    public void stop() {
        if (uvicornProcess != null && uvicornProcess.isAlive()) {
            log.info("[BO2] Stopping process...");
            uvicornProcess.destroyForcibly();
        }
    }

    private Path prepareTempDir() throws Exception {
        Path workDir   = Path.of(System.getProperty("java.io.tmpdir"), "mawalni-bo2-service");
        Path modelsDir = workDir.resolve("models");
        Files.createDirectories(modelsDir);

        // Copy bo2_main.py from ml-service/
        Path mainPy = findMlServiceDir().resolve("bo2_main.py");
        if (Files.exists(mainPy)) {
            Files.copy(mainPy, workDir.resolve("main.py"), StandardCopyOption.REPLACE_EXISTING);
            log.info("[BO2] Copied bo2_main.py from {}", mainPy);
        } else {
            throw new FileNotFoundException("bo2_main.py not found at: " + mainPy);
        }

        // Copy requirements.txt from ml-service/
        Path reqTxt = findMlServiceDir().resolve("requirements.txt");
        if (Files.exists(reqTxt)) {
            Files.copy(reqTxt, workDir.resolve("requirements.txt"), StandardCopyOption.REPLACE_EXISTING);
        }

        // Copy model files from classpath resources/ml/
        for (String file : MODEL_FILES) {
            Path dest = modelsDir.resolve(file);
            try {
                ClassPathResource res = new ClassPathResource("ml/" + file);
                try (InputStream is = res.getInputStream()) {
                    Files.copy(is, dest, StandardCopyOption.REPLACE_EXISTING);
                    log.debug("[BO2] Copied model: {}", file);
                }
            } catch (Exception e) {
                log.warn("[BO2] Could not copy {}: {}", file, e.getMessage());
            }
        }

        log.info("[BO2] Work directory: {}", workDir);
        return workDir;
    }

    private Path findMlServiceDir() {
        for (String candidate : List.of("ml-service", "../ml-service", "backend-mawalni/ml-service")) {
            Path p = Path.of(candidate);
            if (Files.exists(p.resolve("bo2_main.py"))) return p;
        }
        return Path.of("ml-service");
    }

    private void launchUvicorn(Path workDir) throws Exception {
        installDependencies(workDir);
        String python = detectPython();
        List<String> cmd = List.of(
            python, "-m", "uvicorn", "main:app",
            "--host", "0.0.0.0",
            "--port", String.valueOf(bo2Port),
            "--log-level", "info"
        );
        log.info("[BO2] Starting: {}", String.join(" ", cmd));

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
                while ((line = reader.readLine()) != null) log.info("[BO2-FastAPI] {}", line);
            } catch (IOException ignored) {}
        }, "bo2-service-log");
        logThread.setDaemon(true);
        logThread.start();
    }

    private void installDependencies(Path workDir) {
        Path reqFile = workDir.resolve("requirements.txt");
        if (!Files.exists(reqFile)) return;
        log.info("[BO2] Installing/verifying Python dependencies...");
        try {
            ProcessBuilder pipPb = new ProcessBuilder(
                detectPython(), "-m", "pip", "install", "-r", reqFile.toString(), "-q", "--exists-action", "i"
            );
            pipPb.redirectErrorStream(true);
            pipPb.environment().putAll(System.getenv());
            Process pip = pipPb.start();
            try (BufferedReader r = new BufferedReader(new InputStreamReader(pip.getInputStream()))) {
                String line; while ((line = r.readLine()) != null) log.debug("[BO2-pip] {}", line);
            }
            int exit = pip.waitFor();
            if (exit != 0) log.warn("[BO2] pip install exited with code {}", exit);
            else log.info("[BO2] Dependencies verified.");
        } catch (Exception e) { log.warn("[BO2] pip install failed: {}", e.getMessage()); }
    }

    private void waitUntilReady(int maxSeconds) {
        String healthUrl = "http://localhost:" + bo2Port + "/health";
        for (int i = 0; i < maxSeconds; i++) {
            try {
                Thread.sleep(1000);
                HttpURLConnection conn = (HttpURLConnection) new URL(healthUrl).openConnection();
                conn.setConnectTimeout(1000); conn.setReadTimeout(1000);
                if (conn.getResponseCode() == 200) {
                    log.info("[BO2] FastAPI ready on port {} ✓", bo2Port); return;
                }
            } catch (Exception ignored) {}
        }
        log.warn("[BO2] FastAPI did not respond within {}s — will use fallback.", maxSeconds);
    }

    private boolean isRunning() {
        try {
            HttpURLConnection conn = (HttpURLConnection)
                new URL("http://localhost:" + bo2Port + "/health").openConnection();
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
