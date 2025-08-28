package com.ShiftAI.Communication.Infrastructure.controllers.dto;

import com.ShiftAI.Communication.Infrastructure.models.MessageType;
import com.ShiftAI.Communication.Infrastructure.models.SenderType;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.util.Map;

@Data
@NoArgsConstructor
@Schema(
    description = "Request body for sending a message in a session.",
    example = """
    {
      "senderType": "HUMAN",
      "messageContent": "Hello, how can I help you?\",
      "messageType": "TEXT",
      "intent": "greeting",
      "entities": "{}",
      "annotations": "{}",
      "sourceEvent": "{}"
    }
    """
)
public class SendMessageRequest {
    @Schema(
        description = "Type of the sender (HUMAN or BOT)",
        example = "HUMAN",
        required = true
    )
    private SenderType senderType;

    @Schema(
        description = "Content of the message",
        example = "Hello, how can I help you?",
        required = true
    )
    private String messageContent;

    @Schema(
        description = "Type of the message (TEXT, IMAGE, VIDEO, FILE)",
        example = "TEXT",
        required = true
    )
    private MessageType messageType;

    @Schema(
        description = "Intent detected in the message",
        example = "greeting"
    )
    private String intent;

    @Schema(
        description = "Entities extracted from the message",
        example = "{}"
    )
    private Map<String, Object> entities;

    @Schema(
        description = "Annotations for the message",
        example = "{}"
    )
    private Map<String, Object> annotations;

    @Schema(
        description = "Source event for the message",
        example = ""
    )
    private Map<String, Object> sourceEvent;
} 