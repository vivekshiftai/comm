package com.ShiftAI.Communication.Infrastructure.services;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Map;

@Service
@Slf4j
public class OpenAIEmbeddingService {

    @Value("${openai.api.key}")
    private String apiKey;

    @Value("${openai.model:text-embedding-ada-002}")
    private String model;

    @Value("${openai.base-url:https://api.openai.com/v1}")
    private String baseUrl;

    private final WebClient webClient;
    private final ObjectMapper objectMapper;

    public OpenAIEmbeddingService(WebClient webClient) {
        this.webClient = webClient;
        this.objectMapper = new ObjectMapper();
    }

    /**
     * Generate embedding for the given text using OpenAI API
     * @param text The text to generate embedding for
     * @return List of embedding values
     * @throws RuntimeException if API call fails
     */
    public List<Double> generateEmbedding(String text) {
        try {
            log.debug("Generating embedding for text: {}", text.substring(0, Math.min(100, text.length())) + "...");

            Map<String, Object> requestBody = Map.of(
                    "input", text,
                    "model", model
            );

            String response = webClient.post()
                    .uri(baseUrl + "/embeddings")
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + apiKey)
                    .bodyValue(requestBody)
                    .retrieve()
                    .bodyToMono(String.class)
                    .block();

            if (response == null) {
                throw new RuntimeException("Empty response from OpenAI API");
            }

            JsonNode jsonNode = objectMapper.readTree(response);
            JsonNode dataNode = jsonNode.get("data");
            
            if (dataNode == null || !dataNode.isArray() || dataNode.size() == 0) {
                throw new RuntimeException("Invalid response format from OpenAI API");
            }

            JsonNode embeddingNode = dataNode.get(0).get("embedding");
            if (embeddingNode == null || !embeddingNode.isArray()) {
                throw new RuntimeException("No embedding found in OpenAI API response");
            }

            List<Double> embedding = objectMapper.convertValue(embeddingNode, 
                    objectMapper.getTypeFactory().constructCollectionType(List.class, Double.class));

            log.debug("Successfully generated embedding with {} dimensions", embedding.size());
            return embedding;

        } catch (WebClientResponseException e) {
            log.error("OpenAI API error: {} - {}", e.getStatusCode(), e.getResponseBodyAsString());
            throw new RuntimeException("Failed to generate embedding: " + e.getStatusText(), e);
        } catch (Exception e) {
            log.error("Error generating embedding", e);
            throw new RuntimeException("Failed to generate embedding", e);
        }
    }

    /**
     * Calculate cosine similarity between two embedding vectors
     * @param embedding1 First embedding vector
     * @param embedding2 Second embedding vector
     * @return Cosine similarity score between 0 and 1
     */
    public double calculateCosineSimilarity(List<Double> embedding1, List<Double> embedding2) {
        if (embedding1 == null || embedding2 == null) {
            return 0.0;
        }

        if (embedding1.size() != embedding2.size()) {
            log.warn("Embedding dimensions don't match: {} vs {}", embedding1.size(), embedding2.size());
            return 0.0;
        }

        double dotProduct = 0.0;
        double norm1 = 0.0;
        double norm2 = 0.0;

        for (int i = 0; i < embedding1.size(); i++) {
            double val1 = embedding1.get(i);
            double val2 = embedding2.get(i);
            
            dotProduct += val1 * val2;
            norm1 += val1 * val1;
            norm2 += val2 * val2;
        }

        double denominator = Math.sqrt(norm1) * Math.sqrt(norm2);
        if (denominator == 0.0) {
            return 0.0;
        }

        double similarity = dotProduct / denominator;
        return Math.max(0.0, Math.min(1.0, similarity)); // Ensure result is between 0 and 1
    }
} 