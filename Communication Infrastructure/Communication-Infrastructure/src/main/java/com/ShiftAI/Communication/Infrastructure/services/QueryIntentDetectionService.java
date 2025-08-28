package com.ShiftAI.Communication.Infrastructure.services;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Map;

@Service
@Slf4j
public class QueryIntentDetectionService {

    @Value("${openai.api.key}")
    private String apiKey;

    @Value("${openai.chat.model:gpt-3.5-turbo}")
    private String model;

    @Value("${openai.base-url:https://api.openai.com/v1}")
    private String baseUrl;

    private final WebClient webClient;
    private final ObjectMapper objectMapper;

    public QueryIntentDetectionService(WebClient webClient) {
        this.webClient = webClient;
        this.objectMapper = new ObjectMapper();
    }

    /**
     * Detect if a query is a follow-up or new topic based on conversation history
     * @param userQuery The current user query
     * @param conversationHistory The conversation history (user queries and AI responses)
     * @return "FOLLOW_UP" or "NEW_TOPIC"
     */
    public String detectIntent(String userQuery, String conversationHistory) {
        try {
            log.info("Detecting intent for query: {}", userQuery);

            String systemPrompt = "You are an AI assistant that classifies user queries based on their intent and relationship to conversation history.\n\n" +
                    "Classification rules:\n" +
                    "1. FOLLOW_UP: The query is a continuation, clarification, or elaboration of the previous conversation context. " +
                    "These are vague requests that need context from recent conversation.\n" +
                    "2. NEW_TOPIC: The query asks for specific information, data, reports, or introduces a new subject. " +
                    "These require searching for specific content.\n\n" +
                    "Decision Process:\n" +
                    "1. First, analyze the CURRENT QUERY independently\n" +
                    "2. If the query asks for specific information, data, reports, or documents → NEW_TOPIC\n" +
                    "3. If the query is vague and needs context to understand → FOLLOW_UP\n" +
                    "4. The conversation history should only influence if the query references previous context\n\n" +
                    "IMPORTANT: Focus on the QUERY CONTENT, not the conversation history quality.\n" +
                    "Respond with only: FOLLOW_UP or NEW_TOPIC";

            String userPrompt = String.format(
                    "Conversation History:\n%s\n\nCurrent Query: %s\n\n" +
                    "IMPORTANT: Focus on the CURRENT QUERY content first.\n\n" +
                    "If the query asks for specific information, data, reports, or documents → NEW_TOPIC\n" +
                    "If the query is vague and needs context to understand → FOLLOW_UP\n\n" +
                    "The conversation history quality should NOT affect your decision.\n" +
                    "Classify this query as FOLLOW_UP or NEW_TOPIC:",
                    conversationHistory, userQuery
            );

            Map<String, Object> message1 = Map.of("role", "system", "content", systemPrompt);
            Map<String, Object> message2 = Map.of("role", "user", "content", userPrompt);

            Map<String, Object> requestBody = Map.of(
                    "model", model,
                    "messages", List.of(message1, message2),
                    "temperature", 0.1,
                    "max_tokens", 10
            );

            String response = webClient.post()
                    .uri(baseUrl + "/chat/completions")
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + apiKey)
                    .header(HttpHeaders.CONTENT_TYPE, "application/json")
                    .bodyValue(requestBody)
                    .retrieve()
                    .bodyToMono(String.class)
                    .block();

            if (response == null) {
                log.warn("Empty response from OpenAI, defaulting to NEW_TOPIC");
                return "NEW_TOPIC";
            }

            JsonNode jsonNode = objectMapper.readTree(response);
            JsonNode choicesNode = jsonNode.get("choices");
            
            if (choicesNode == null || !choicesNode.isArray() || choicesNode.size() == 0) {
                log.warn("Invalid response format from OpenAI, defaulting to NEW_TOPIC");
                return "NEW_TOPIC";
            }

            JsonNode messageNode = choicesNode.get(0).get("message");
            if (messageNode == null) {
                log.warn("No message found in OpenAI response, defaulting to NEW_TOPIC");
                return "NEW_TOPIC";
            }

            String intent = messageNode.get("content").asText().trim().toUpperCase();
            
            // Debug: Log the raw response and conversation history
            log.info("Raw OpenAI response: {}", response);
            log.info("Raw intent from OpenAI: '{}'", messageNode.get("content").asText().trim());
            log.info("Conversation history provided to LLM: {}", conversationHistory);
            
            // Validate the response
            if (intent.equals("FOLLOW_UP") || intent.equals("NEW_TOPIC")) {
                log.info("Detected intent: {}", intent);
                return intent;
            } else {
                log.warn("Invalid intent detected: {}, defaulting to NEW_TOPIC", intent);
                return "NEW_TOPIC";
            }

        } catch (WebClientResponseException e) {
            log.error("OpenAI API error during intent detection: {} - {}", e.getStatusCode(), e.getResponseBodyAsString());
            return "NEW_TOPIC"; // Default to NEW_TOPIC on error
        } catch (Exception e) {
            log.error("Error during intent detection", e);
            return "NEW_TOPIC"; // Default to NEW_TOPIC on error
        }
    }
}
