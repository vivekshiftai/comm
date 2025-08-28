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
public class OpenAIChatCompletionService {

    @Value("${openai.api.key}")
    private String apiKey;

    @Value("${openai.chat.model:gpt-3.5-turbo}")
    private String model;

    @Value("${openai.base-url:https://api.openai.com/v1}")
    private String baseUrl;

    private final WebClient webClient;
    private final ObjectMapper objectMapper;

    public OpenAIChatCompletionService(WebClient webClient) {
        this.webClient = webClient;
        this.objectMapper = new ObjectMapper();
    }

    /**
     * Generate AI-compiled context prompt using chat completions
     * @param userQuery The user's original query
     * @param rawContext The raw context data from conversations and messages
     * @return AI-compiled context prompt in plain text format
     */
    public String generateContextPrompt(String userQuery, String rawContext) {
        try {
            log.info("Generating AI-compiled context prompt for query: {}", userQuery);

            String systemPrompt = "You are an AI assistant that compiles conversation context into a structured template for LLM consumption.\n" +
                    "Use the exact structure below to provide full context for answering a user query.\n\n" +

                    "# CONVERSATION MEMORY CONTEXT\n\n" +

                    "## USER QUERY\n" +
                    "{user_query}  <-- The latest user input that triggered this prompt\n\n" +

                    "## RELEVANT CONVERSATION HISTORY\n" +
                    "{Insert N most relevant past conversations that help answer the current query}\n" +
                    "Each entry should include:\n" +
                    "- **Conversation {X} (Topic: {topic}, Date: {timestamp})**\n" +
                    "- **Context:** {One-line summary of what the user and bot discussed}\n" +
                    "- **Key Messages:**\n" +
                    "  - **HUMAN:** {user message}\n" +
                    "  - **BOT:** {only meaningful responses with actual content}\n" +
                    "  - ...(repeat as needed)...\n\n" +

                    "## EXTRACTED KNOWLEDGE BASE\n" +
                    "### Key Facts\n" +
                    "{Extract specific insights: report types, data patterns, user intent, missing details}\n\n" +

                    "### Important Details\n" +
                    "{Specific patterns, user behavior, response quality, data gaps}\n\n" +

                    "### User Preferences or Patterns (Optional)\n" +
                    "{E.g., prefers tabular output, asks for weekly summaries, etc.}\n\n" +

                    "## CONTEXT ANALYSIS\n" +
                    "### What the User is Asking\n" +
                    "{Interpret the user's intent clearly}\n\n" +

                    "### How This Relates to Previous Conversations\n" +
                    "{Link relevant memory parts to current query}\n\n" +

                    "### Missing Information\n" +
                    "{Be specific: what data, metrics, names, time periods are missing}\n\n" +

                    "## RESPONSE GUIDANCE\n" +
                    "- Only use information grounded in the context above.\n" +
                    "- Prefer clear and concise responses.\n" +
                    "- Use bullet points or tables if they improve readability.\n" +
                    "- Ask clarifying questions if the request lacks details.\n" +
                    "- Keep tone consistent with prior messages (e.g., friendly, concise, formal).\n";

            String userPrompt = String.format(
                    "User Query: %s Conversation Context: %s " +
                    "Please compile this context using the exact template structure provided above. " +
                    "IMPORTANT INSTRUCTIONS: " +
                    "1. Extract meaningful insights, don't just repeat messages. " +
                    "2. Skip meaningless bot responses (like just bot names). " +
                    "3. Identify specific patterns, data types, and missing information. " +
                    "4. Be specific in missing information section - what data/metrics/names are missing. " +
                    "5. Avoid repetition across sections. " +
                    "6. Focus on actionable and useful information. " +
                    "Use proper line breaks and spacing throughout the response. Do not use escaped characters like \\n.",
                    userQuery, rawContext
            );

            Map<String, Object> message1 = Map.of("role", "system", "content", systemPrompt);
            Map<String, Object> message2 = Map.of("role", "user", "content", userPrompt);

            Map<String, Object> requestBody = Map.of(
                    "model", model,
                    "messages", List.of(message1, message2),
                    "temperature", 0.3,
                    "max_tokens", 1000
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
                throw new RuntimeException("Empty response from OpenAI Chat API");
            }

            JsonNode jsonNode = objectMapper.readTree(response);
            JsonNode choicesNode = jsonNode.get("choices");
            
            if (choicesNode == null || !choicesNode.isArray() || choicesNode.size() == 0) {
                throw new RuntimeException("Invalid response format from OpenAI Chat API");
            }

            JsonNode messageNode = choicesNode.get(0).get("message");
            if (messageNode == null) {
                throw new RuntimeException("No message found in OpenAI Chat API response");
            }

            String compiledPrompt = messageNode.get("content").asText();
            
            log.info("Successfully generated AI-compiled context prompt with {} characters", compiledPrompt.length());
            return compiledPrompt;

        } catch (WebClientResponseException e) {
            log.error("OpenAI Chat API error: {} - {}", e.getStatusCode(), e.getResponseBodyAsString());
            throw new RuntimeException("Failed to generate context prompt: " + e.getStatusText(), e);
        } catch (Exception e) {
            log.error("Error generating context prompt", e);
            throw new RuntimeException("Failed to generate context prompt", e);
        }
    }

    /**
     * Generate conversational response using chat completions with memory
     * @param userQuery The user's query
     * @param memoryPrompt The conversation memory prompt
     * @return AI response for the user query
     */
    public String generateConversationalResponse(String userQuery, String memoryPrompt) {
        try {
            log.info("Generating conversational response for query: {}", userQuery);

            String systemPrompt = "You are a helpful AI assistant with access to conversation memory. " +
                    "Use the provided conversation context to provide relevant and contextual responses. " +
                    "Be conversational, helpful, and maintain context from previous interactions.";

            Map<String, Object> message1 = Map.of("role", "system", "content", systemPrompt);
            Map<String, Object> message2 = Map.of("role", "system", "content", memoryPrompt);
            Map<String, Object> message3 = Map.of("role", "user", "content", userQuery);

            Map<String, Object> requestBody = Map.of(
                    "model", model,
                    "messages", List.of(message1, message2, message3),
                    "temperature", 0.7,
                    "max_tokens", 500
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
                throw new RuntimeException("Empty response from OpenAI Chat API");
            }

            JsonNode jsonNode = objectMapper.readTree(response);
            JsonNode choicesNode = jsonNode.get("choices");
            
            if (choicesNode == null || !choicesNode.isArray() || choicesNode.size() == 0) {
                throw new RuntimeException("Invalid response format from OpenAI Chat API");
            }

            JsonNode messageNode = choicesNode.get(0).get("message");
            if (messageNode == null) {
                throw new RuntimeException("No message found in OpenAI Chat API response");
            }

            String aiResponse = messageNode.get("content").asText();
            
            log.info("Successfully generated conversational response with {} characters", aiResponse.length());
            return aiResponse;

        } catch (WebClientResponseException e) {
            log.error("OpenAI Chat API error: {} - {}", e.getStatusCode(), e.getResponseBodyAsString());
            throw new RuntimeException("Failed to generate conversational response: " + e.getStatusText(), e);
        } catch (Exception e) {
            log.error("Error generating conversational response", e);
            throw new RuntimeException("Failed to generate conversational response", e);
        }
    }
} 