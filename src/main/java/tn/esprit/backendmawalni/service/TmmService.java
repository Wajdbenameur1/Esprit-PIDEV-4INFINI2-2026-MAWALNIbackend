package tn.esprit.backendmawalni.service;

import org.springframework.stereotype.Service;

import java.io.IOException;
import java.net.InetAddress;
import java.net.URI;
import java.net.UnknownHostException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class TmmService {

    private static final String OIF_URL = "https://oif.bct.gov.tn/";

    private static final Pattern TMM_PATTERN = Pattern.compile(
            "Taux\\s+moyen\\s+du\\s+march[ée]\\s+mon[ée]taire\\s*\\(TMM\\)\\s+du\\s+mois\\s+de\\s+[^:]+:\\s*([0-9]+[\\.,][0-9]+)\\s*%",
            Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE | Pattern.DOTALL
    );

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();

    private Double cachedTmm = null;
    private LocalDateTime lastSuccessfulFetch = null;

    public Double getCurrentTmm() {
        Exception lastError = null;

        for (int i = 1; i <= 2; i++) {
            try {
                System.out.println("Tentative #" + i + " récupération TMM depuis : " + OIF_URL);

                // Debug DNS
                try {
                    InetAddress address = InetAddress.getByName("oif.bct.gov.tn");
                    System.out.println("Host resolved: " + address.getHostAddress());
                } catch (UnknownHostException dnsError) {
                    throw new IllegalStateException("DNS non résolu pour oif.bct.gov.tn", dnsError);
                }

                String html = fetchHtml();
                Double tmm = extractTmm(html);

                if (tmm == null) {
                    throw new IllegalStateException("TMM introuvable dans la page officielle.");
                }

                cachedTmm = tmm;
                lastSuccessfulFetch = LocalDateTime.now();

                System.out.println("TMM fetched successfully = " + tmm);
                return tmm;

            } catch (Exception e) {
                lastError = e;
                System.err.println("Erreur récupération TMM : " + e.getClass().getSimpleName() + " - " + e.getMessage());
            }
        }

        if (cachedTmm != null) {
            System.out.println("Using cached TMM = " + cachedTmm + " from " + lastSuccessfulFetch);
            return cachedTmm;
        }

        // Fallback : valeur par défaut si le site BCT est inaccessible
        System.out.println("TMM unavailable — using default fallback value 7.97%");
        return 7.97;
    }

    private String fetchHtml() throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(OIF_URL))
                .timeout(Duration.ofSeconds(15))
                .header("User-Agent", "Mozilla/5.0")
                .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
                .header("Accept-Language", "fr-FR,fr;q=0.9,en;q=0.8")
                .GET()
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

        if (response.statusCode() != 200) {
            throw new IllegalStateException("Official site returned status code: " + response.statusCode());
        }

        String body = response.body();
        if (body == null || body.isBlank()) {
            throw new IllegalStateException("Empty HTML returned by official site.");
        }

        return body;
    }

    private Double extractTmm(String html) {
        if (html == null || html.isBlank()) {
            return null;
        }

        String normalized = html
                .replace("&nbsp;", " ")
                .replace("&#160;", " ")
                .replace("&eacute;", "é")
                .replace("&Eacute;", "É")
                .replace("&agrave;", "à")
                .replace("&Agrave;", "À")
                .replace("&rsquo;", "'")
                .replace("&lsquo;", "'")
                .replace("&quot;", "\"")
                .replace("&amp;", "&")
                .replaceAll("<[^>]*>", " ")
                .replace(",", ".")
                .replaceAll("\\s+", " ")
                .trim();

        Pattern pattern = Pattern.compile(
                "Taux\\s+moyen\\s+du\\s+marché\\s+monétaire\\s*\\(TMM\\)\\s+du\\s+mois\\s+de\\s+[^:]+:\\s*([0-9]+\\.[0-9]+)",
                Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE
        );

        Matcher matcher = pattern.matcher(normalized);

        if (matcher.find()) {
            String value = matcher.group(1);
            System.out.println("TMM trouvée = " + value);
            return Double.parseDouble(value);
        }

        System.out.println("DEBUG NORMALIZED HTML => " + normalized);
        return null;
    }

    public Double getCachedTmm() {
        return cachedTmm;
    }

    public LocalDateTime getLastSuccessfulFetch() {
        return lastSuccessfulFetch;
    }
}