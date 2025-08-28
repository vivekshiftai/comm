package com.ShiftAI.Communication.Infrastructure.controllers.dto;

import lombok.Data;
import lombok.NoArgsConstructor;
import io.swagger.v3.oas.annotations.media.Schema;

@Data
@NoArgsConstructor
@Schema(
    description = "Request body for initiating a session.",
    example = """
    {
      "username": "string",
      "userEmail": "string",
      "agentName": "string",
      "agentPlatform": "string",
      "agentVersion": "string",
      "channel": "string",
      "topic": "string",
      "userMetadata":"{}",
      "agentMetadata":"{}",
      "conversationMetadata":"{}"
    }
    """
)
public class InitiateSessionRequest {
    private String username;
    private String userEmail;
    private String agentName;
    private String agentPlatform;
    private String agentVersion;
    private String channel;
    private String topic;
    private String userMetadata;
    private String agentMetadata;
    private String conversationMetadata;
} 