package com.onlyswapx.skill.domain;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

@Service
@Slf4j
public class GeminiService {
    @Value("${gemini.api-key:}")
    private String apiKey;

    private final WebClient webClient;

    public GeminiService(WebClient.Builder builder) {
        this.webClient = builder
                .baseUrl("https://generativelanguage.googleapis.com/v1beta")
                .build();
    }

    @Async("taskExecutor")
    public CompletableFuture<List<Double>> getEmbeddingAsync(String text) {
        try {
            Map<String, Object> request = Map.of(
                    "content", Map.of("parts", List.of(Map.of("text", text)))
            );

            Map<String, Object> response = webClient.post()
                    .uri("/models/gemini-embedding-001:embedContent")
                    .header("x-goog-api-key", apiKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .bodyValue(request)
                    .retrieve()
                    .bodyToMono(Map.class)
                    .block();

            if (response != null && response.containsKey("embedding")) {
                @SuppressWarnings("unchecked")
                Map<String, Object> embedding = (Map<String, Object>) response.get("embedding");
                @SuppressWarnings("unchecked")
                List<Number> values = (List<Number>) embedding.get("values");
                List<Double> result = values.stream().map(Number::doubleValue).toList();
                log.info("[ASYNC] Embedding generated, {} dimensions", result.size());
                return CompletableFuture.completedFuture(result);
            }
            log.warn("[ASYNC] Empty embedding response");
            return CompletableFuture.completedFuture(List.of());
        } catch (Exception e) {
            log.error("[ASYNC] Error generating embedding: {}", e.getMessage());
            return CompletableFuture.completedFuture(List.of());
        }
    }
}
