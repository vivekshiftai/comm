package com.ShiftAI.Communication.Infrastructure.services;

import com.ShiftAI.Communication.Infrastructure.models.Conversation;
import com.ShiftAI.Communication.Infrastructure.models.ContextWindow;
import com.ShiftAI.Communication.Infrastructure.models.Message;
import com.ShiftAI.Communication.Infrastructure.services.OpenAIChatCompletionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class ContextCompilationService {

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")
            .withZone(ZoneId.systemDefault());

    private final MessageService messageService;
    private final OpenAIChatCompletionService openAIChatCompletionService;
    private final ContextWindowService contextWindowService;

    /**
     * Compile context from conversations and messages into a structured prompt
     * @param userQuery The original user query
     * @param conversations List of relevant conversations
     * @param relevantMessages List of relevant messages
     * @return Compiled context as plain text
     */
    public String compileContext(String userQuery, List<Conversation> conversations, List<Message> relevantMessages) {
        try {
            log.info("Compiling context for {} conversations and {} messages", conversations.size(), relevantMessages.size());

            StringBuilder contextBuilder = new StringBuilder();
            
            // Start with the user's query to set context
            contextBuilder.append("**User Query:** ").append(userQuery).append(" ");
            
            // Add detailed context about relevant conversations
            if (conversations.isEmpty()) {
                contextBuilder.append("No relevant conversation history found for this query. ");
            } else {
                contextBuilder.append("**Relevant Conversation Context:** ");
                
                // Sort conversations by relevance (most recent first)
                conversations.sort((c1, c2) -> {
                    if (c1.getStartedAt() == null && c2.getStartedAt() == null) return 0;
                    if (c1.getStartedAt() == null) return 1;
                    if (c2.getStartedAt() == null) return -1;
                    return c2.getStartedAt().compareTo(c1.getStartedAt());
                });
                
                // Filter conversations to only include those with relevant messages
                List<Conversation> relevantConversations = conversations.stream()
                    .filter(conversation -> {
                        // Check if this conversation has any relevant messages
                        return relevantMessages.stream()
                            .anyMatch(message -> 
                                message.getConversation() != null && 
                                message.getConversation().getId().equals(conversation.getId())
                            );
                    })
                    .toList();
                
                log.info("Filtered from {} total conversations to {} relevant conversations", 
                    conversations.size(), relevantConversations.size());
                
                for (int i = 0; i < relevantConversations.size(); i++) {
                    Conversation conversation = relevantConversations.get(i);
                    
                    // Add conversation summary
                    contextBuilder.append("**Conversation ").append(i + 1).append(":** ");
                    if (conversation.getTopic() != null && !conversation.getTopic().trim().isEmpty()) {
                        contextBuilder.append(conversation.getTopic());
                    } else {
                        contextBuilder.append("General discussion");
                    }
                    
                    if (conversation.getStartedAt() != null) {
                        contextBuilder.append(" (Date: ").append(DATE_FORMATTER.format(conversation.getStartedAt())).append(")");
                    }
                    contextBuilder.append(" ");
                    
                    // Add relevant messages from this conversation
                    List<Message> conversationMessages = relevantMessages.stream()
                        .filter(m -> m.getConversation() != null && m.getConversation().getId().equals(conversation.getId()))
                        .sorted((m1, m2) -> {
                            if (m1.getTimestamp() == null && m2.getTimestamp() == null) return 0;
                            if (m1.getTimestamp() == null) return -1;
                            if (m2.getTimestamp() == null) return 1;
                            return m1.getTimestamp().compareTo(m2.getTimestamp());
                        })
                        .toList();
                    
                    if (!conversationMessages.isEmpty()) {
                        contextBuilder.append("**Key Messages:** ");
                        
                        for (Message message : conversationMessages) {
                            String senderLabel = message.getSender() != null ? message.getSender().name() : "UNKNOWN";
                            String messageText = message.getMessage() != null ? message.getMessage() : "";
                            
                            // Skip meaningless bot responses
                            if (senderLabel.equals("BOT") && (messageText.trim().isEmpty() || 
                                messageText.length() < 5)) {
                                continue;
                            }
                            
                            // Include all meaningful messages for context
                            if (senderLabel.equals("HUMAN")) {
                                contextBuilder.append("• **HUMAN:** ").append(messageText).append(" ");
                            } else if (senderLabel.equals("BOT") && !messageText.trim().isEmpty()) {
                                contextBuilder.append("• **BOT:** ").append(messageText).append(" ");
                            }
                        }
                    }
                    
                    // Add conversation metadata only if meaningful
                    if (conversation.getAgent() != null && conversation.getAgent().getName() != null) {
                        contextBuilder.append("**Agent:** ").append(conversation.getAgent().getName()).append(" ");
                    }
                    
                    // Only add duration if it's meaningful (more than 1 minute)
                    if (conversation.getStartedAt() != null && conversation.getEndedAt() != null) {
                        Duration duration = Duration.between(conversation.getStartedAt(), conversation.getEndedAt());
                        long minutes = duration.toMinutes();
                        if (minutes > 1) {
                            contextBuilder.append("**Duration:** ").append(minutes).append(" minutes ");
                        }
                    }
                    
                    contextBuilder.append(" ");
                }
                
                // Add summary of all relevant information
                if (!relevantMessages.isEmpty()) {
                    contextBuilder.append("**Summary of Relevant Information:** ");
                    
                    // Extract meaningful information from messages
                    List<String> keyPoints = relevantMessages.stream()
                        .map(m -> m.getMessage() != null ? m.getMessage() : "")
                        .filter(msg -> !msg.trim().isEmpty())
                        .filter(msg -> msg.length() > 5) // Skip very short messages
                        .toList();
                    
                    for (String point : keyPoints) {
                        contextBuilder.append("• ").append(point).append(" ");
                    }
                    contextBuilder.append(" ");
                }
            }
            
            // Add current context for the query
            contextBuilder.append("**Current Context:** ");
            contextBuilder.append("Based on the conversation history above, provide a detailed response to: ").append(userQuery).append(" ");

            String compiledContext = contextBuilder.toString();
            log.info("Successfully compiled context with {} characters", compiledContext.length());
            
            return compiledContext;

        } catch (Exception e) {
            log.error("Error compiling context", e);
            throw new RuntimeException("Failed to compile context", e);
        }
    }

    /**
     * Compile context in a concise format for quick responses
     */
    public String compileConciseContext(String userQuery, List<Conversation> conversations, List<Message> relevantMessages) {
        try {
            log.info("Compiling concise context for {} conversations and {} messages", conversations.size(), relevantMessages.size());

            StringBuilder contextBuilder = new StringBuilder();
            contextBuilder.append("Previous relevant conversations and messages:\n\n");

            if (!conversations.isEmpty()) {
                for (Conversation conversation : conversations) {
                    if (conversation.getTopic() != null && !conversation.getTopic().trim().isEmpty()) {
                        contextBuilder.append("Topic: ").append(conversation.getTopic()).append("\n");
                    }
                }
                contextBuilder.append("\n");
            }

            if (!relevantMessages.isEmpty()) {
                // Sort messages by timestamp
                relevantMessages.sort((m1, m2) -> {
                    if (m1.getTimestamp() == null && m2.getTimestamp() == null) return 0;
                    if (m1.getTimestamp() == null) return -1;
                    if (m2.getTimestamp() == null) return 1;
                    return m1.getTimestamp().compareTo(m2.getTimestamp());
                });

                for (Message message : relevantMessages) {
                    String senderLabel = message.getSender() != null ? message.getSender().name() : "UNKNOWN";
                    String messageText = message.getMessage() != null ? message.getMessage() : "";
                    
                    contextBuilder.append(senderLabel).append(": ").append(messageText).append("\n");
                }
                contextBuilder.append("\n");
            }

            contextBuilder.append("Current query: ").append(userQuery);

            String compiledContext = contextBuilder.toString();
            log.info("Successfully compiled concise context with {} characters", compiledContext.length());
            
            return compiledContext;

        } catch (Exception e) {
            log.error("Error compiling concise context", e);
            throw new RuntimeException("Failed to compile concise context", e);
        }
    }

    /**
     * Compile context in JSON format for structured data processing
     */
    public String compileJsonContext(String userQuery, List<Conversation> conversations, List<Message> relevantMessages) {
        try {
            log.info("Compiling JSON context for {} conversations and {} messages", conversations.size(), relevantMessages.size());

            StringBuilder contextBuilder = new StringBuilder();
            contextBuilder.append("{\n");
            contextBuilder.append("  \"system_instruction\": \"You are an AI assistant with access to conversation history. Use the provided context to respond.\",\n");
            contextBuilder.append("  \"conversations\": [\n");

            for (int i = 0; i < conversations.size(); i++) {
                Conversation conversation = conversations.get(i);
                contextBuilder.append("    {\n");
                contextBuilder.append("      \"id\": \"").append(conversation.getId()).append("\",\n");
                
                if (conversation.getTopic() != null) {
                    contextBuilder.append("      \"topic\": \"").append(conversation.getTopic().replace("\"", "\\\"")).append("\",\n");
                }
                
                if (conversation.getAgent() != null && conversation.getAgent().getName() != null) {
                    contextBuilder.append("      \"agent\": \"").append(conversation.getAgent().getName()).append("\",\n");
                }
                
                if (conversation.getChannel() != null) {
                    contextBuilder.append("      \"channel\": \"").append(conversation.getChannel()).append("\",\n");
                }
                
                if (conversation.getStartedAt() != null) {
                    contextBuilder.append("      \"started_at\": \"").append(DATE_FORMATTER.format(conversation.getStartedAt())).append("\",\n");
                }
                
                contextBuilder.append("      \"messages\": [\n");
                
                // Filter messages for this conversation
                List<Message> conversationMessages = relevantMessages.stream()
                    .filter(m -> m.getConversation() != null && m.getConversation().getId().equals(conversation.getId()))
                    .sorted((m1, m2) -> {
                        if (m1.getTimestamp() == null && m2.getTimestamp() == null) return 0;
                        if (m1.getTimestamp() == null) return -1;
                        if (m2.getTimestamp() == null) return 1;
                        return m1.getTimestamp().compareTo(m2.getTimestamp());
                    })
                    .toList();
                
                for (int j = 0; j < conversationMessages.size(); j++) {
                    Message message = conversationMessages.get(j);
                    contextBuilder.append("        {\n");
                    contextBuilder.append("          \"sender\": \"").append(message.getSender() != null ? message.getSender().name() : "UNKNOWN").append("\",\n");
                    contextBuilder.append("          \"message\": \"").append(message.getMessage() != null ? message.getMessage().replace("\"", "\\\"") : "").append("\",\n");
                    
                    if (message.getTimestamp() != null) {
                        contextBuilder.append("          \"timestamp\": \"").append(DATE_FORMATTER.format(message.getTimestamp())).append("\"\n");
                    } else {
                        contextBuilder.append("          \"timestamp\": null\n");
                    }
                    
                    if (j < conversationMessages.size() - 1) {
                        contextBuilder.append("        },\n");
                    } else {
                        contextBuilder.append("        }\n");
                    }
                }
                
                contextBuilder.append("      ]\n");
                
                if (i < conversations.size() - 1) {
                    contextBuilder.append("    },\n");
                } else {
                    contextBuilder.append("    }\n");
                }
            }
            
            contextBuilder.append("  ],\n");
            contextBuilder.append("  \"current_query\": \"").append(userQuery.replace("\"", "\\\"")).append("\",\n");
            contextBuilder.append("  \"instructions\": [\n");
            contextBuilder.append("    \"Use the conversation history to provide contextually relevant information\",\n");
            contextBuilder.append("    \"If the history contains relevant information, reference it in your response\",\n");
            contextBuilder.append("    \"If no relevant history is found, respond based on your general knowledge\",\n");
            contextBuilder.append("    \"Be concise but comprehensive in your response\"\n");
            contextBuilder.append("  ]\n");
            contextBuilder.append("}");

            String compiledContext = contextBuilder.toString();
            log.info("Successfully compiled JSON context with {} characters", compiledContext.length());
            
            return compiledContext;

        } catch (Exception e) {
            log.error("Error compiling JSON context", e);
            throw new RuntimeException("Failed to compile JSON context", e);
        }
    }

    /**
     * Compile context using AI chat completions to generate a structured plain text prompt
     * @param userQuery The original user query
     * @param conversations List of relevant conversations
     * @param relevantMessages List of relevant messages
     * @return AI-compiled context prompt in plain text format
     */
    public String compileAIContext(String userQuery, List<Conversation> conversations, List<Message> relevantMessages) {
        try {
            log.info("Compiling AI context for {} conversations and {} messages", conversations.size(), relevantMessages.size());

            // First, compile the raw context using the existing method
            String rawContext = compileContext(userQuery, conversations, relevantMessages);
            
            // Use AI chat completions to generate a structured JSON prompt
            String aiCompiledPrompt = openAIChatCompletionService.generateContextPrompt(userQuery, rawContext);
            
            log.info("Successfully compiled AI context with {} characters", aiCompiledPrompt.length());
            return aiCompiledPrompt;

        } catch (Exception e) {
            log.error("Error compiling AI context", e);
            throw new RuntimeException("Failed to compile AI context", e);
        }
    }

    /**
     * UNIFIED MEMORY APPROACH: Compile context using both short-term (Redis) and long-term (MySQL) memory
     * @param userId The user ID
     * @param agentId The agent ID
     * @param userQuery The current user query
     * @param conversations List of relevant conversations from long-term memory
     * @param relevantMessages List of relevant messages from long-term memory
     * @return AI-compiled context prompt using unified memory
     */
    public String compileUnifiedContext(UUID userId, UUID agentId, String userQuery, 
                                      List<Conversation> conversations, List<Message> relevantMessages) {
        try {
            log.info("Compiling unified context for userId={}, agentId={}, {} conversations, {} messages", 
                    userId, agentId, conversations.size(), relevantMessages.size());

            // 1. Get context window from Redis (short-term memory)
            ContextWindow contextWindow = contextWindowService.getActiveContextWindow(userId, agentId);
            
            // 2. Build unified context combining both memories
            StringBuilder unifiedContextBuilder = new StringBuilder();
            
            // Add current query
            unifiedContextBuilder.append("**Current Query:** ").append(userQuery).append("\n\n");
            
            // Add context window (recent turns) if available
            if (contextWindow.getRecentTurns() != null && !contextWindow.getRecentTurns().isEmpty()) {
                unifiedContextBuilder.append("**Recent Conversation Context:**\n");
                for (int i = 0; i < contextWindow.getRecentTurns().size(); i++) {
                    ContextWindow.ConversationTurn turn = contextWindow.getRecentTurns().get(i);
                    unifiedContextBuilder.append("Turn ").append(i + 1).append(":\n");
                    unifiedContextBuilder.append("- User: ").append(turn.getUserQuery()).append("\n");
                    unifiedContextBuilder.append("- Context: ").append(turn.getCompiledPrompt()).append("\n");
                    unifiedContextBuilder.append("- Time: ").append(turn.getTimestamp()).append("\n\n");
                }
            }
            
            // Add current summary if available
            if (contextWindow.getCurrentSummary() != null && !contextWindow.getCurrentSummary().trim().isEmpty()) {
                unifiedContextBuilder.append("**Current Summary:** ").append(contextWindow.getCurrentSummary()).append("\n\n");
            }
            
            // Add long-term memory (historical conversations and messages)
            if (!conversations.isEmpty() || !relevantMessages.isEmpty()) {
                unifiedContextBuilder.append("**Historical Context:**\n");
                
                // Add conversations
                for (int i = 0; i < conversations.size(); i++) {
                    Conversation conversation = conversations.get(i);
                    unifiedContextBuilder.append("**Conversation ").append(i + 1).append(":** ");
                    if (conversation.getTopic() != null && !conversation.getTopic().trim().isEmpty()) {
                        unifiedContextBuilder.append(conversation.getTopic());
                    } else {
                        unifiedContextBuilder.append("General discussion");
                    }
                    
                    if (conversation.getStartedAt() != null) {
                        unifiedContextBuilder.append(" (Date: ").append(DATE_FORMATTER.format(conversation.getStartedAt())).append(")");
                    }
                    unifiedContextBuilder.append("\n");
                    
                    // Add relevant messages from this conversation
                    List<Message> conversationMessages = relevantMessages.stream()
                        .filter(m -> m.getConversation() != null && m.getConversation().getId().equals(conversation.getId()))
                        .sorted((m1, m2) -> {
                            if (m1.getTimestamp() == null && m2.getTimestamp() == null) return 0;
                            if (m1.getTimestamp() == null) return -1;
                            if (m2.getTimestamp() == null) return 1;
                            return m1.getTimestamp().compareTo(m2.getTimestamp());
                        })
                        .toList();
                    
                    for (Message message : conversationMessages) {
                        String senderLabel = message.getSender() != null ? message.getSender().name() : "UNKNOWN";
                        String messageText = message.getMessage() != null ? message.getMessage() : "";
                        
                        if (!messageText.trim().isEmpty()) {
                            unifiedContextBuilder.append("- ").append(senderLabel).append(": ").append(messageText).append("\n");
                        }
                    }
                    unifiedContextBuilder.append("\n");
                }
            }
            
            // Add instructions for the LLM
            unifiedContextBuilder.append("**Instructions:** Based on the recent conversation context and historical information above, ");
            unifiedContextBuilder.append("provide a comprehensive response to the current query. ");
            unifiedContextBuilder.append("Use both the immediate context and relevant historical information to give the most helpful answer.");

            String unifiedContext = unifiedContextBuilder.toString();
            
            // 3. Use AI to compile the unified context into a structured prompt
            String compiledPrompt = openAIChatCompletionService.generateContextPrompt(userQuery, unifiedContext);
            
            log.info("Successfully compiled unified context with {} characters, final prompt: {} characters", 
                    unifiedContext.length(), compiledPrompt.length());
            
            return compiledPrompt;

        } catch (Exception e) {
            log.error("Error compiling unified context", e);
            throw new RuntimeException("Failed to compile unified context", e);
        }
    }
} 