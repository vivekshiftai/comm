package com.ShiftAI.Communication.Infrastructure.controllers;

import com.ShiftAI.Communication.Infrastructure.models.*;
import com.ShiftAI.Communication.Infrastructure.services.*;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ShiftAI.Communication.Infrastructure.controllers.dto.InitiateSessionRequest;
import com.ShiftAI.Communication.Infrastructure.controllers.dto.SendMessageRequest;

@RestController
@RequestMapping("/api/session")
@RequiredArgsConstructor
public class SessionController {
    private final UserService userService;
    private final AgentService agentService;
    private final ConversationService conversationService;
    private final MessageService messageService;
    private final ObjectMapper objectMapper;

    // 1. Initiate a Conversation Session
    @PostMapping("/initiate")
    public ResponseEntity<Conversation> initiateSession(@RequestBody InitiateSessionRequest request) {
        try {
            // Find or create User
            User user = userService.getUserByUsername(request.getUsername())
                    .orElseGet(() -> userService.createUser(User.builder()
                            .username(request.getUsername())
                            .email(request.getUserEmail())
                            .metadata(request.getUserMetadata())
                            .build()));
            // Find or create Agent
            Agent agent = agentService.findByNameAndPlatform(request.getAgentName(), request.getAgentPlatform())
                    .orElseGet(() -> agentService.createAgent(Agent.builder()
                            .name(request.getAgentName())
                            .platform(request.getAgentPlatform())
                            .version(request.getAgentVersion())
                            .metadata(request.getAgentMetadata())
                            .build()));
            // Create Conversation
            Conversation conversation = Conversation.builder()
                    .externalId(UUID.randomUUID().toString())
                    .user(user)
                    .agent(agent)
                    .channel(request.getChannel())
                    .topic(request.getTopic())
                    .metadata(request.getConversationMetadata())
                    .startedAt(Instant.now())
                    .build();
            Conversation created = conversationService.createConversation(conversation);
            return new ResponseEntity<>(created, HttpStatus.CREATED);
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.badRequest().body(null);
        }
    }

    @PostMapping("/{conversationId}/message")
    public ResponseEntity<Message> sendMessage(@PathVariable UUID conversationId, @RequestBody SendMessageRequest request) {
        try {
            Conversation conversation = conversationService.getConversationById(conversationId)
                    .orElseThrow(() -> new RuntimeException("Conversation not found"));
            Message message = Message.builder()
                    .conversation(conversation)
                    .sender(request.getSenderType())
                    .message(request.getMessageContent())
                    .timestamp(Instant.now())
                    .intent(request.getIntent())
                    .entities(request.getEntities())
                    .annotations(request.getAnnotations())
                    .messageType(request.getMessageType())
                    .sourceEvent(request.getSourceEvent())
                    .build();
            Message created = messageService.createMessage(message);
            return new ResponseEntity<>(created, HttpStatus.CREATED);
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.badRequest().body(null);
        }
    }

    // 3. End a Conversation Session
    @PostMapping("/{conversationId}/end")
    public ResponseEntity<Conversation> endSession(@PathVariable UUID conversationId) {
        try {
            Conversation conversation = conversationService.getConversationById(conversationId)
                    .orElseThrow(() -> new RuntimeException("Conversation not found"));
            conversation.setEndedAt(Instant.now());
            Conversation updated = conversationService.updateConversation(conversationId, conversation);
            return ResponseEntity.ok(updated);
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.badRequest().body(null);
        }
    }
} 