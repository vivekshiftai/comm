package com.ShiftAI.Communication.Infrastructure.services;

import com.ShiftAI.Communication.Infrastructure.models.Conversation;
import com.ShiftAI.Communication.Infrastructure.models.Message;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class EmbeddingGenerationService {

    private final OpenAIEmbeddingService openAIEmbeddingService;
    private final ConversationService conversationService;
    private final MessageService messageService;
    private final ObjectMapper objectMapper;

    /**
     * Generate and store embeddings for a conversation topic
     */
    public void generateAndStoreConversationEmbedding(Conversation conversation) {
        try {
            if (conversation.getTopic() == null || conversation.getTopic().trim().isEmpty()) {
                log.warn("Conversation {} has no topic, skipping embedding generation", conversation.getId());
                return;
            }

            // Generate embedding for topic
            List<Double> embedding = openAIEmbeddingService.generateEmbedding(conversation.getTopic());
            
            // Convert to JSON string
            String embeddingJson = objectMapper.writeValueAsString(embedding);
            
            // Update conversation with embedding
            conversation.setTopicEmbedding(embeddingJson);
            conversationService.updateConversation(conversation.getId(), conversation);
            
            log.info("Generated and stored embedding for conversation topic: {}", conversation.getTopic());

        } catch (Exception e) {
            log.error("Error generating embedding for conversation {}", conversation.getId(), e);
        }
    }

    /**
     * Generate and store embeddings for a message
     */
    public void generateAndStoreMessageEmbedding(Message message) {
        try {
            if (message.getMessage() == null || message.getMessage().trim().isEmpty()) {
                log.warn("Message {} has no content, skipping embedding generation", message.getId());
                return;
            }

            // Generate embedding for message
            List<Double> embedding = openAIEmbeddingService.generateEmbedding(message.getMessage());
            
            // Convert to JSON string
            String embeddingJson = objectMapper.writeValueAsString(embedding);
            
            // Update message with embedding
            message.setMessageEmbedding(embeddingJson);
            messageService.updateMessage(message.getId(), message);
            
            log.info("Generated and stored embedding for message: {}", message.getMessage().substring(0, Math.min(50, message.getMessage().length())) + "...");

        } catch (Exception e) {
            log.error("Error generating embedding for message {}", message.getId(), e);
        }
    }

    /**
     * Generate embeddings for all conversations without embeddings
     */
    public void generateEmbeddingsForAllConversations() {
        log.info("Starting embedding generation for all conversations...");
        
        List<Conversation> conversations = conversationService.getAllConversations();
        int count = 0;
        
        for (Conversation conversation : conversations) {
            if (conversation.getTopicEmbedding() == null && conversation.getTopic() != null) {
                generateAndStoreConversationEmbedding(conversation);
                count++;
            }
        }
        
        log.info("Generated embeddings for {} conversations", count);
    }

    /**
     * Generate embeddings for all messages without embeddings
     */
    public void generateEmbeddingsForAllMessages() {
        log.info("Starting embedding generation for all messages...");
        
        List<Message> messages = messageService.getAllMessages();
        int count = 0;
        
        for (Message message : messages) {
            if (message.getMessageEmbedding() == null && message.getMessage() != null) {
                generateAndStoreMessageEmbedding(message);
                count++;
            }
        }
        
        log.info("Generated embeddings for {} messages", count);
    }

    /**
     * Convert JSON string back to embedding list
     */
    public List<Double> parseEmbeddingFromJson(String embeddingJson) {
        try {
            return objectMapper.readValue(embeddingJson, objectMapper.getTypeFactory().constructCollectionType(List.class, Double.class));
        } catch (JsonProcessingException e) {
            log.error("Error parsing embedding JSON", e);
            return null;
        }
    }

    /**
     * Generate embeddings in batches to avoid timeouts and rate limits
     */
    public void generateEmbeddingsInBatches(int batchSize, long delayMs) {
        log.info("Starting batch embedding generation with batch size: {} and delay: {}ms", batchSize, delayMs);
        
        // Process conversations first
        List<Conversation> conversations = conversationService.getAllConversations();
        int conversationCount = 0;
        int totalConversations = 0;
        
        for (Conversation conversation : conversations) {
            if (conversation.getTopicEmbedding() == null && conversation.getTopic() != null) {
                generateAndStoreConversationEmbedding(conversation);
                conversationCount++;
                totalConversations++;
                
                if (conversationCount >= batchSize) {
                    log.info("Processed batch of {} conversations. Total processed: {}", batchSize, totalConversations);
                    conversationCount = 0;
                    try {
                        Thread.sleep(delayMs);
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        log.warn("Batch processing interrupted");
                        break;
                    }
                }
            }
        }
        
        log.info("Completed conversation embeddings. Total processed: {}", totalConversations);
        
        // Process messages in batches
        List<Message> messages = messageService.getAllMessages();
        int messageCount = 0;
        int totalMessages = 0;
        
        for (Message message : messages) {
            if (message.getMessageEmbedding() == null && message.getMessage() != null) {
                generateAndStoreMessageEmbedding(message);
                messageCount++;
                totalMessages++;
                
                if (messageCount >= batchSize) {
                    log.info("Processed batch of {} messages. Total processed: {}", batchSize, totalMessages);
                    messageCount = 0;
                    try {
                        Thread.sleep(delayMs);
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        log.warn("Batch processing interrupted");
                        break;
                    }
                }
            }
        }
        
        log.info("Completed batch embedding generation. Total conversations: {}, Total messages: {}", totalConversations, totalMessages);
    }
} 