package com.ShiftAI.Communication.Infrastructure.controllers;

import com.ShiftAI.Communication.Infrastructure.models.Message;
import com.ShiftAI.Communication.Infrastructure.models.Conversation;
import com.ShiftAI.Communication.Infrastructure.models.SenderType;
import com.ShiftAI.Communication.Infrastructure.models.MessageType;
import com.ShiftAI.Communication.Infrastructure.services.MessageService;
import com.ShiftAI.Communication.Infrastructure.services.ConversationService;
import com.ShiftAI.Communication.Infrastructure.controllers.dto.CreateMessageRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;
import java.util.Map;

@RestController
@RequestMapping("/api/messages")
public class MessageController {

    @Autowired
    private MessageService messageService;
    @Autowired
    private ConversationService conversationService;

    @PostMapping
    public ResponseEntity<Message> createMessage(@RequestBody CreateMessageRequest request) {
        Conversation conversation = conversationService.getConversationById(request.getConversationId())
                .orElseThrow(() -> new RuntimeException("Conversation not found"));
        Message message = Message.builder()
            .conversation(conversation)
            .sender(request.getSenderType())
            .message(request.getMessageContent())
            .timestamp(request.getTimestamp())
            .intent(request.getIntent())
            .entities(request.getEntities())
            .annotations(request.getAnnotations())
            .messageType(request.getMessageType())
            .sourceEvent(request.getSourceEvent())
            .build();
        Message createdMessage = messageService.createMessage(message);
        return new ResponseEntity<>(createdMessage, HttpStatus.CREATED);
    }

    @GetMapping
    public ResponseEntity<List<Message>> getAllMessages() {
        List<Message> messages = messageService.getAllMessages();
        return ResponseEntity.ok(messages);
    }

    @GetMapping("/{id}")
    public ResponseEntity<Message> getMessageById(@PathVariable UUID id) {
        return messageService.getMessageById(id)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @PutMapping("/{id}")
    public ResponseEntity<Message> updateMessage(@PathVariable UUID id, @RequestBody Message messageDetails) {
        try {
            Message updatedMessage = messageService.updateMessage(id, messageDetails);
            return ResponseEntity.ok(updatedMessage);
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteMessage(@PathVariable UUID id) {
        try {
            messageService.deleteMessage(id);
            return ResponseEntity.noContent().build();
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }
    }

    @GetMapping("/conversation/{conversationId}")
    public ResponseEntity<List<Message>> getMessagesByConversationId(@PathVariable UUID conversationId) {
        Conversation conversation = conversationService.getConversationById(conversationId)
                .orElseThrow(() -> new RuntimeException("Conversation not found"));
        List<Message> messages = messageService.getMessagesByConversation(conversation);
        return ResponseEntity.ok(messages);
    }

    @GetMapping("/conversation/{conversationId}/sorted")
    public ResponseEntity<List<Message>> getMessagesByConversationIdSorted(@PathVariable UUID conversationId) {
        Conversation conversation = conversationService.getConversationById(conversationId)
                .orElseThrow(() -> new RuntimeException("Conversation not found"));
        List<Message> messages = messageService.getMessagesByConversationOrderByTimestampAsc(conversation);
        return ResponseEntity.ok(messages);
    }

    @GetMapping("/sender/{senderType}")
    public ResponseEntity<List<Message>> getMessagesBySenderType(@PathVariable SenderType senderType) {
        List<Message> messages = messageService.getMessagesBySender(senderType);
        return ResponseEntity.ok(messages);
    }

    @GetMapping("/intent/{intent}")
    public ResponseEntity<List<Message>> getMessagesByIntent(@PathVariable String intent) {
        List<Message> messages = messageService.getMessagesByIntent(intent);
        return ResponseEntity.ok(messages);
    }

    @GetMapping("/message-type/{messageType}")
    public ResponseEntity<List<Message>> getMessagesByMessageType(@PathVariable MessageType messageType) {
        List<Message> messages = messageService.getMessagesByMessageType(messageType);
        return ResponseEntity.ok(messages);
    }
} 