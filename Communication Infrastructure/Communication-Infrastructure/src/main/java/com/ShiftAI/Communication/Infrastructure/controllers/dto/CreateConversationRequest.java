package com.ShiftAI.Communication.Infrastructure.controllers.dto;

import com.ShiftAI.Communication.Infrastructure.models.Agent;
import com.ShiftAI.Communication.Infrastructure.models.User;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.Instant;
import java.util.UUID;

@Data
@NoArgsConstructor
public class CreateConversationRequest {
    private String externalId;
    private UUID userId;
    private UUID agentId;
    private String channel;
    private String topic;
    private Instant startedAt;
    private Instant endedAt;
    private String metadata;
} 