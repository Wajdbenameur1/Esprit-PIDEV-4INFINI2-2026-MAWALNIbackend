package tn.esprit.backendmawalni.client;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import tn.esprit.backendmawalni.dto.SuggestionResponse;
import tn.esprit.backendmawalni.dto.SuggestionWrapper;

import java.time.Duration;
import java.util.Collections;
import java.util.List;
import java.util.Map;

@Component
public class MlSuggestionClient {

    private final WebClient webClient;

    public MlSuggestionClient(@Value("${ml.service.url}") String mlServiceUrl) {
        this.webClient = WebClient.builder()
                .baseUrl(mlServiceUrl)
                .defaultHeader("Content-Type", "application/json")
                .build();
    }

    public List<SuggestionResponse> getSuggestions(String commentText, int topK) {
        try {
            Map<String, Object> requestBody = Map.of(
                    "text",  commentText,
                    "top_k", topK
            );
            SuggestionWrapper wrapper = webClient.post()
                    .uri("/api/comments/suggest")
                    .bodyValue(requestBody)
                    .retrieve()
                    .bodyToMono(SuggestionWrapper.class)
                    .timeout(Duration.ofSeconds(5))
                    .block();

            if (wrapper == null || wrapper.getSuggestions() == null) return Collections.emptyList();

            return wrapper.getSuggestions().stream()
                    .map(content -> {
                        SuggestionResponse r = new SuggestionResponse();
                        r.setContent(content);
                        return r;
                    })
                    .toList();
        } catch (Exception e) {
            System.err.println("[MlSuggestionClient] FastAPI unreachable : " + e.getMessage());
            return Collections.emptyList();
        }
    }
}
