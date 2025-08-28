package com.ShiftAI.Communication.Infrastructure.services;

import com.ShiftAI.Communication.Infrastructure.models.Agent;
import com.ShiftAI.Communication.Infrastructure.models.Conversation;
import com.ShiftAI.Communication.Infrastructure.models.Message;
import com.ShiftAI.Communication.Infrastructure.models.SenderType;
import com.ShiftAI.Communication.Infrastructure.models.User;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class SemanticSearchService {

    private static final double SIMILARITY_THRESHOLD = 0.85;

    private final OpenAIEmbeddingService openAIEmbeddingService;
    private final ConversationService conversationService;
    private final MessageService messageService;
    private final UserService userService;
    private final AgentService agentService;
    private final EmbeddingGenerationService embeddingGenerationService;

    /**
     * Find conversations that contain relevant messages using semantic search
     * @param userId User ID to search conversations for
     * @param agentId Agent ID to filter conversations
     * @param userQuery The user's query/question
     * @return List of conversations that contain relevant messages
     */
    public List<Conversation> findRelevantConversations(UUID userId, UUID agentId, String userQuery) {
        try {
            log.info("Finding conversations with relevant messages for user: {}, agent: {}, query: {}", userId, agentId, userQuery);

            // Get user and agent
            User user = userService.getUserById(userId)
                    .orElseThrow(() -> new RuntimeException("User not found with id: " + userId));
            Agent agent = agentService.getAgentById(agentId)
                    .orElseThrow(() -> new RuntimeException("Agent not found with id: " + agentId));

            // Get all conversations between user and agent
            List<Conversation> conversations = conversationService.getConversationsByUserAndAgent(user, agent);
            if (conversations.isEmpty()) {
                log.info("No conversations found between user {} and agent {}", userId, agentId);
                return new ArrayList<>();
            }

            // Find all relevant messages across all conversations
            List<Message> allRelevantMessages = findRelevantMessages(conversations, userQuery);
            
            // Group relevant messages by conversation
            Map<Conversation, List<Message>> conversationMessages = allRelevantMessages.stream()
                    .collect(Collectors.groupingBy(Message::getConversation));
            
            // Return conversations that have relevant messages
            List<Conversation> conversationsWithRelevantMessages = new ArrayList<>(conversationMessages.keySet());

            log.info("Found {} conversations with relevant messages out of {} total conversations", 
                    conversationsWithRelevantMessages.size(), conversations.size());

            return conversationsWithRelevantMessages;

        } catch (Exception e) {
            log.error("Error finding relevant conversations", e);
            throw new RuntimeException("Failed to find relevant conversations", e);
        }
    }

    /**
     * Find messages relevant to the user query within the given conversations
     * @param conversations List of conversations to search within
     * @param userQuery The user's query/question
     * @return List of relevant messages sorted by similarity
     */
    public List<Message> findRelevantMessages(List<Conversation> conversations, String userQuery) {
        try {
            log.info("Finding relevant messages in {} conversations for query: {}", conversations.size(), userQuery);

            if (conversations.isEmpty()) {
                return new ArrayList<>();
            }

            // Generate embedding for user query
            List<Double> queryEmbedding = openAIEmbeddingService.generateEmbedding(userQuery);

            List<Message> allRelevantMessages = new ArrayList<>();

            // Search messages in each conversation using stored embeddings
            for (Conversation conversation : conversations) {
                List<Message> messages = messageService.getMessagesByConversationOrderByTimestampAsc(conversation);
                
                // Find relevant user messages in this conversation
                List<Message> relevantUserMessages = messages.stream()
                    .filter(message -> message.getSender() == SenderType.HUMAN)
                    .filter(message -> {
                        double similarity = calculateMessageSimilarityWithStoredEmbedding(message, queryEmbedding);
                        return similarity >= SIMILARITY_THRESHOLD;
                    })
                    .toList();
                
                // If we found relevant user messages, include ALL messages in this conversation
                if (!relevantUserMessages.isEmpty()) {
                    log.info("Found {} relevant user messages in conversation {}, including all {} messages for context", 
                            relevantUserMessages.size(), conversation.getId(), messages.size());
                    allRelevantMessages.addAll(messages);
                }
            }

            // Sort by conversation and timestamp
            allRelevantMessages.sort((m1, m2) -> {
                // First sort by conversation
                int conversationCompare = m1.getConversation().getId().compareTo(m2.getConversation().getId());
                if (conversationCompare != 0) return conversationCompare;
                
                // Then sort by timestamp within conversation
                if (m1.getTimestamp() == null && m2.getTimestamp() == null) return 0;
                if (m1.getTimestamp() == null) return -1;
                if (m2.getTimestamp() == null) return 1;
                return m1.getTimestamp().compareTo(m2.getTimestamp());
            });

            log.info("Found {} total messages from conversations with relevant user messages", allRelevantMessages.size());
            return allRelevantMessages;

        } catch (Exception e) {
            log.error("Error finding relevant messages", e);
            throw new RuntimeException("Failed to find relevant messages", e);
        }
    }

    /**
     * Calculate similarity between a conversation and a query embedding using stored embedding
     */
    private double calculateConversationSimilarityWithStoredEmbedding(Conversation conversation, List<Double> queryEmbedding) {
        try {
            // Check if conversation has stored embedding
            if (conversation.getTopicEmbedding() == null) {
                log.warn("Conversation {} has no stored embedding, skipping", conversation.getId());
                return 0.0;
            }

            // Parse stored embedding
            List<Double> conversationEmbedding = embeddingGenerationService.parseEmbeddingFromJson(conversation.getTopicEmbedding());
            if (conversationEmbedding == null) {
                log.warn("Failed to parse embedding for conversation {}", conversation.getId());
                return 0.0;
            }

            // Calculate similarity
            return openAIEmbeddingService.calculateCosineSimilarity(queryEmbedding, conversationEmbedding);

        } catch (Exception e) {
            log.warn("Error calculating conversation similarity for conversation {}", conversation.getId(), e);
            return 0.0;
        }
    }

    /**
     * Calculate similarity between a message and a query embedding using stored embedding
     */
    private double calculateMessageSimilarityWithStoredEmbedding(Message message, List<Double> queryEmbedding) {
        try {
            // Check if message has stored embedding
            if (message.getMessageEmbedding() == null) {
                log.warn("Message {} has no stored embedding, skipping", message.getId());
                return 0.0;
            }

            // Parse stored embedding
            List<Double> messageEmbedding = embeddingGenerationService.parseEmbeddingFromJson(message.getMessageEmbedding());
            if (messageEmbedding == null) {
                log.warn("Failed to parse embedding for message {}", message.getId());
                return 0.0;
            }

            // Calculate similarity
            return openAIEmbeddingService.calculateCosineSimilarity(queryEmbedding, messageEmbedding);

        } catch (Exception e) {
            log.warn("Error calculating message similarity for message {}", message.getId(), e);
            return 0.0;
        }
    }

    // Helper classes for sorting by similarity
    private static class ConversationWithSimilarity {
        final Conversation conversation;
        final double similarity;

        ConversationWithSimilarity(Conversation conversation, double similarity) {
            this.conversation = conversation;
            this.similarity = similarity;
        }
    }

    private static class MessageWithSimilarity {
        final Message message;
        final double similarity;

        MessageWithSimilarity(Message message, double similarity) {
            this.message = message;
            this.similarity = similarity;
        }
    }
} 