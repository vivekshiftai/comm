package com.ShiftAI.Communication.Infrastructure.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "Response containing compiled conversation context.")
public class ContextResponse {
    @Schema(description = "The compiled context prompt in plain text")
    private String compiledPrompt;
    
    @Schema(description = "AI response for follow-up queries (null for new topic queries)")
    private String aiResponse;
    
    @Schema(description = "Original user query")
    private String userQuery;
    
    @Schema(description = "User ID")
    private UUID userId;
    
    @Schema(description = "Agent ID")
    private UUID agentId;
    
    @Schema(description = "Total number of relevant conversations found")
    private Integer totalConversationsFound;
    
    @Schema(description = "Timestamp when the query was processed")
    private Instant queryTimestamp;
} 