package com.ShiftAI.Communication.Infrastructure.services;

import com.ShiftAI.Communication.Infrastructure.models.Agent;
import com.ShiftAI.Communication.Infrastructure.models.LLMConversationalMemory;
import com.ShiftAI.Communication.Infrastructure.models.User;
import com.ShiftAI.Communication.Infrastructure.repos.AgentRepository;
import com.ShiftAI.Communication.Infrastructure.repos.LLMConversationalMemoryRepository;
import com.ShiftAI.Communication.Infrastructure.repos.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class ConversationalMemoryService {

    private final LLMConversationalMemoryRepository llmConversationalMemoryRepository;
    private final UserRepository userRepository;
    private final AgentRepository agentRepository;

    /**
     * Store conversation memory with AI compiled context and response
     */
    public LLMConversationalMemory storeConversationMemory(UUID userId, UUID agentId, String aiCompiledContext, String aiResponse, String userQuery) {
        try {
            User user = userRepository.findById(userId)
                    .orElseThrow(() -> new RuntimeException("User not found with ID: " + userId));
            
            Agent agent = agentRepository.findById(agentId)
                    .orElseThrow(() -> new RuntimeException("Agent not found with ID: " + agentId));

            LLMConversationalMemory memory = LLMConversationalMemory.builder()
                    .user(user)
                    .agent(agent)
                    .aiCompiledContext(aiCompiledContext)
                    .aiResponse(aiResponse)
                    .userQuery(userQuery)
                    .build();

            LLMConversationalMemory savedMemory = llmConversationalMemoryRepository.save(memory);
            log.info("Stored conversation memory for user: {}, agent: {}", userId, agentId);
            return savedMemory;

        } catch (Exception e) {
            log.error("Error storing conversation memory", e);
            throw new RuntimeException("Failed to store conversation memory", e);
        }
    }

    /**
     * Retrieve all conversation history for a user-agent pair
     */
    public List<LLMConversationalMemory> getConversationHistory(UUID userId, UUID agentId) {
        try {
            List<LLMConversationalMemory> history = llmConversationalMemoryRepository
                    .findByUserIdAndAgentIdOrderByCreatedAtDesc(userId, agentId);
            
            log.info("Retrieved {} conversation memory records for user: {}, agent: {}", 
                    history.size(), userId, agentId);
            return history;

        } catch (Exception e) {
            log.error("Error retrieving conversation history", e);
            throw new RuntimeException("Failed to retrieve conversation history", e);
        }
    }

    /**
     * Build conversation history string for intent detection
     */
    public String buildConversationHistoryString(List<LLMConversationalMemory> history) {
        if (history == null || history.isEmpty()) {
            return "No previous conversation history available.";
        }

        StringBuilder historyBuilder = new StringBuilder();
        historyBuilder.append("Previous Conversation History:\n\n");

        // Limit to last 5 conversations to avoid overwhelming the LLM
        int maxConversations = Math.min(history.size(), 10);
        
        for (int i = 0; i < maxConversations; i++) {
            LLMConversationalMemory memory = history.get(i);
            historyBuilder.append("--- Conversation ").append(i + 1).append(" ---\n");
            
            if (memory.getUserQuery() != null && !memory.getUserQuery().trim().isEmpty()) {
                String uq = memory.getUserQuery().trim();
                if (uq.length() > 300) {
                    uq = uq.substring(0, 300) + "... [truncated]";
                }
                historyBuilder.append("User Query: ").append(uq).append("\n");
            }

            if (memory.getAiCompiledContext() != null && !memory.getAiCompiledContext().trim().isEmpty()) {
                // Truncate very long contexts to keep history manageable
                String context = memory.getAiCompiledContext().trim();
                if (context.length() > 500) {
                    context = context.substring(0, 500) + "... [truncated]";
                }
                historyBuilder.append("Context: ").append(context).append("\n");
            }
            
            if (memory.getAiResponse() != null && !memory.getAiResponse().trim().isEmpty()) {
                // Truncate very long responses to keep history manageable
                String response = memory.getAiResponse().trim();
                if (response.length() > 300) {
                    response = response.substring(0, 300) + "... [truncated]";
                }
                historyBuilder.append("AI Response: ").append(response).append("\n");
            }
            
            historyBuilder.append("Timestamp: ").append(memory.getCreatedAt()).append("\n\n");
        }

        return historyBuilder.toString();
    }

    /**
     * Build memory prompt for chat completion
     */
    public String buildMemoryPrompt(List<LLMConversationalMemory> history) {
        if (history == null || history.isEmpty()) {
            return "No previous conversation context available.";
        }

        StringBuilder memoryBuilder = new StringBuilder();
        memoryBuilder.append("Conversation Memory Context:\n\n");

        // Use the most recent context as primary memory
        LLMConversationalMemory mostRecent = history.get(0);
        if (mostRecent.getAiCompiledContext() != null && !mostRecent.getAiCompiledContext().trim().isEmpty()) {
            String context = mostRecent.getAiCompiledContext().trim();
            // Remove any existing headers to avoid duplication
            context = context.replaceAll("^(Conversation Memory Context:|# CONVERSATION MEMORY CONTEXT)\\s*\\n*", "");
            context = context.replaceAll("\\n*Recent Conversation Flow:.*$", ""); // Remove trailing conversation flow
            memoryBuilder.append(context.trim()).append("\n\n");
        } else {
            // If no recent context, try to find any context from recent history
            for (int i = 1; i < Math.min(history.size(), 3); i++) {
                LLMConversationalMemory memory = history.get(i);
                if (memory.getAiCompiledContext() != null && !memory.getAiCompiledContext().trim().isEmpty()) {
                    String context = memory.getAiCompiledContext().trim();
                    // Remove any existing headers to avoid duplication
                    context = context.replaceAll("^(Conversation Memory Context:|# CONVERSATION MEMORY CONTEXT)\\s*\\n*", "");
                    context = context.replaceAll("\\n*Recent Conversation Flow:.*$", ""); // Remove trailing conversation flow
                    memoryBuilder.append(context.trim()).append("\n\n");
                    break;
                }
            }
        }

        // Add recent AI responses for conversation flow
        memoryBuilder.append("Recent Conversation Flow:\n");
        int responseCount = 0;
        for (int i = 0; i < Math.min(history.size(), 3) && responseCount < 3; i++) { // Last 3 responses
            LLMConversationalMemory memory = history.get(i);
            if (memory.getUserQuery() != null && !memory.getUserQuery().trim().isEmpty()) {
                memoryBuilder.append("- USER: ").append(memory.getUserQuery().trim()).append("\n");
            }
            if (memory.getAiResponse() != null && !memory.getAiResponse().trim().isEmpty()) {
                memoryBuilder.append("- ").append(memory.getAiResponse().trim()).append("\n");
                responseCount++;
            }
        }

        return memoryBuilder.toString();
    }
}
