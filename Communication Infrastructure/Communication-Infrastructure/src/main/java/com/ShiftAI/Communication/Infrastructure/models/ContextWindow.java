package com.ShiftAI.Communication.Infrastructure.models;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.List;
import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ContextWindow {
    private List<ConversationTurn> recentTurns;
    private String currentSummary;
    private Map<String, Object> metadata;
    private Instant lastUpdated;
    private Instant windowStart;
    
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class ConversationTurn {
        private String userQuery;
        private String compiledPrompt;
        private Instant timestamp;
    }
}
