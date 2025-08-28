package com.ShiftAI.Communication.Infrastructure.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@NoArgsConstructor
@Schema(description = "Request body for retrieving conversation context.")
public class ContextRequest {
    @Schema(description = "User ID to search conversations for", required = true)
    private UUID userId;
    
    @Schema(description = "Agent ID to filter conversations", required = true)
    private UUID agentId;
    
    @Schema(description = "The user's query/question to find relevant context for", required = true)
    private String userQuery;
} 