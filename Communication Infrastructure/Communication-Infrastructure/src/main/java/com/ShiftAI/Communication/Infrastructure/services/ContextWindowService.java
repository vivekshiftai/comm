package com.ShiftAI.Communication.Infrastructure.services;

import com.ShiftAI.Communication.Infrastructure.models.ContextWindow;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class ContextWindowService {

    private final RedisTemplate<String, String> redisTemplate;
    private final ObjectMapper objectMapper;
    
    private static final int MAX_TURNS = 10;
    private static final Duration TTL = Duration.ofHours(24);

    public ContextWindow getActiveContextWindow(UUID userId, UUID agentId) {
        try {
            String key = getContextWindowKey(userId, agentId);
            String contextWindowJson = redisTemplate.opsForValue().get(key);
            
            if (contextWindowJson == null) {
                // Create new context window
                ContextWindow newWindow = ContextWindow.builder()
                        .recentTurns(new ArrayList<>())
                        .currentSummary("")
                        .metadata(new HashMap<>())
                        .lastUpdated(Instant.now())
                        .windowStart(Instant.now())
                        .build();
                
                // Save to Redis
                saveContextWindow(userId, agentId, newWindow);
                return newWindow;
            }
            
            ContextWindow contextWindow = objectMapper.readValue(contextWindowJson, ContextWindow.class);
            log.info("Retrieved context window from Redis | userId={}, agentId={}, turns={}", 
                    userId, agentId, contextWindow.getRecentTurns().size());
            return contextWindow;
            
        } catch (JsonProcessingException e) {
            log.error("Error deserializing context window", e);
            return createDefaultContextWindow();
        }
    }

    public void updateContextWindow(UUID userId, UUID agentId, String userQuery, String compiledPrompt) {
        try {
            String key = getContextWindowKey(userId, agentId);
            
            // Get current context window directly from Redis
            String currentJson = redisTemplate.opsForValue().get(key);
            ContextWindow contextWindow;
            
            if (currentJson == null) {
                // Create new context window
                contextWindow = ContextWindow.builder()
                        .recentTurns(new ArrayList<>())
                        .currentSummary("")
                        .metadata(new HashMap<>())
                        .lastUpdated(Instant.now())
                        .windowStart(Instant.now())
                        .build();
            } else {
                contextWindow = objectMapper.readValue(currentJson, ContextWindow.class);
            }
            
            // Add new turn
            ContextWindow.ConversationTurn newTurn = ContextWindow.ConversationTurn.builder()
                    .userQuery(userQuery)
                    .compiledPrompt(compiledPrompt)
                    .timestamp(Instant.now())
                    .build();
            
            List<ContextWindow.ConversationTurn> turns = new ArrayList<>(contextWindow.getRecentTurns());
            turns.add(0, newTurn); // Add to beginning
            
            // Keep only recent turns
            if (turns.size() > MAX_TURNS) {
                turns = turns.subList(0, MAX_TURNS);
            }
            
            // Update context window
            contextWindow.setRecentTurns(turns);
            contextWindow.setLastUpdated(Instant.now());
            
            // Update summary atomically
            String summary = compiledPrompt.length() > 500 ? 
                    compiledPrompt.substring(0, 500) + "..." : compiledPrompt;
            contextWindow.setCurrentSummary(summary);
            
            // Save to Redis
            String contextWindowJson = objectMapper.writeValueAsString(contextWindow);
            redisTemplate.opsForValue().set(key, contextWindowJson, TTL);
            
            log.info("Updated context window in Redis | userId={}, agentId={}, turns={}, summaryLength={}", 
                    userId, agentId, turns.size(), summary.length());
                    
        } catch (Exception e) {
            log.error("Error updating context window", e);
        }
    }

    public void updateSummary(UUID userId, UUID agentId, String summary) {
        try {
            ContextWindow contextWindow = getActiveContextWindow(userId, agentId);
            contextWindow.setCurrentSummary(summary);
            contextWindow.setLastUpdated(Instant.now());
            
            saveContextWindow(userId, agentId, contextWindow);
            
            log.info("Updated summary in context window | userId={}, agentId={}, summaryLength={}", 
                    userId, agentId, summary != null ? summary.length() : 0);
                    
        } catch (Exception e) {
            log.error("Error updating summary", e);
        }
    }

    public boolean hasActiveContext(UUID userId, UUID agentId) {
        String key = getContextWindowKey(userId, agentId);
        return Boolean.TRUE.equals(redisTemplate.hasKey(key));
    }

    private void saveContextWindow(UUID userId, UUID agentId, ContextWindow contextWindow) {
        try {
            String key = getContextWindowKey(userId, agentId);
            String contextWindowJson = objectMapper.writeValueAsString(contextWindow);
            redisTemplate.opsForValue().set(key, contextWindowJson, TTL);
        } catch (JsonProcessingException e) {
            log.error("Error serializing context window", e);
        }
    }

    private String getContextWindowKey(UUID userId, UUID agentId) {
        return String.format("context_window:%s:%s", userId, agentId);
    }

    private ContextWindow createDefaultContextWindow() {
        return ContextWindow.builder()
                .recentTurns(new ArrayList<>())
                .currentSummary("")
                .metadata(new HashMap<>())
                .lastUpdated(Instant.now())
                .windowStart(Instant.now())
                .build();
    }
}
