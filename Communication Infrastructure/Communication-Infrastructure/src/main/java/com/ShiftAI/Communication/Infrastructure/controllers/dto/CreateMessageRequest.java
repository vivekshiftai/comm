package com.ShiftAI.Communication.Infrastructure.controllers.dto;

import com.ShiftAI.Communication.Infrastructure.models.MessageType;
import com.ShiftAI.Communication.Infrastructure.models.SenderType;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Data
@NoArgsConstructor
public class CreateMessageRequest {
    private UUID conversationId;
    private SenderType senderType;
    private String messageContent;
    private Instant timestamp;
    private String intent;
    private Map<String, Object> entities;
    private Map<String, Object> annotations;
    private MessageType messageType;
    private Map<String, Object> sourceEvent;
} 