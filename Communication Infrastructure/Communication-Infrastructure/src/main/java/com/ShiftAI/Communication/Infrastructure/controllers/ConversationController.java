package com.ShiftAI.Communication.Infrastructure.controllers;

import com.ShiftAI.Communication.Infrastructure.models.Conversation;
import com.ShiftAI.Communication.Infrastructure.models.Agent;
import com.ShiftAI.Communication.Infrastructure.models.User;
import com.ShiftAI.Communication.Infrastructure.services.ConversationService;
import com.ShiftAI.Communication.Infrastructure.controllers.dto.CreateConversationRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/conversations")
public class ConversationController {

    @Autowired
    private ConversationService conversationService;

    @PostMapping
    public ResponseEntity<Conversation> createConversation(@RequestBody CreateConversationRequest request) {
        User user = conversationService.getUserRepository().findById(request.getUserId())
            .orElseThrow(() -> new RuntimeException("User not found"));
        Agent agent = conversationService.getAgentRepository().findById(request.getAgentId())
            .orElseThrow(() -> new RuntimeException("Agent not found"));
        Conversation conversation = Conversation.builder()
            .externalId(request.getExternalId())
            .user(user)
            .agent(agent)
            .channel(request.getChannel())
            .topic(request.getTopic())
            .startedAt(request.getStartedAt())
            .endedAt(request.getEndedAt())
            .metadata(request.getMetadata())
            .build();
        Conversation createdConversation = conversationService.createConversation(conversation);
        return new ResponseEntity<>(createdConversation, HttpStatus.CREATED);
    }

    @GetMapping
    public ResponseEntity<List<Conversation>> getAllConversations() {
        List<Conversation> conversations = conversationService.getAllConversations();
        return ResponseEntity.ok(conversations);
    }

    @GetMapping("/{id}")
    public ResponseEntity<Conversation> getConversationById(@PathVariable UUID id) {
        return conversationService.getConversationById(id)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @PutMapping("/{id}")
    public ResponseEntity<Conversation> updateConversation(@PathVariable UUID id, @RequestBody Conversation conversationDetails) {
        try {
            Conversation updatedConversation = conversationService.updateConversation(id, conversationDetails);
            return ResponseEntity.ok(updatedConversation);
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteConversation(@PathVariable UUID id) {
        try {
            conversationService.deleteConversation(id);
            return ResponseEntity.noContent().build();
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }
    }

    @GetMapping("/user/{userId}")
    public ResponseEntity<List<Conversation>> getConversationsByUserId(@PathVariable UUID userId) {
        // You'll need to fetch the User object first, perhaps from a UserService
        // For now, let's assume you have a way to get a User object from an ID
        User user = new User(); // Placeholder
        user.setUserId(userId);
        List<Conversation> conversations = conversationService.getConversationsByUser(user);
        return ResponseEntity.ok(conversations);
    }

    @GetMapping("/agent/{agentId}")
    public ResponseEntity<List<Conversation>> getConversationsByAgentId(@PathVariable UUID agentId) {
        // Similar to user, fetch Agent object first
        Agent agent = new Agent(); // Placeholder
        agent.setId(agentId);
        List<Conversation> conversations = conversationService.getConversationsByAgent(agent);
        return ResponseEntity.ok(conversations);
    }

    @GetMapping("/channel/{channel}")
    public ResponseEntity<List<Conversation>> getConversationsByChannel(@PathVariable String channel) {
        List<Conversation> conversations = conversationService.getConversationsByChannel(channel);
        return ResponseEntity.ok(conversations);
    }

    @GetMapping("/time-range")
    public ResponseEntity<List<Conversation>> getConversationsByStartedAtBetween(
            @RequestParam @org.springframework.format.annotation.DateTimeFormat(iso = org.springframework.format.annotation.DateTimeFormat.ISO.DATE_TIME) Instant start,
            @RequestParam @org.springframework.format.annotation.DateTimeFormat(iso = org.springframework.format.annotation.DateTimeFormat.ISO.DATE_TIME) Instant end) {
        List<Conversation> conversations = conversationService.getConversationsByStartedAtBetween(start, end);
        return ResponseEntity.ok(conversations);
    }
} 