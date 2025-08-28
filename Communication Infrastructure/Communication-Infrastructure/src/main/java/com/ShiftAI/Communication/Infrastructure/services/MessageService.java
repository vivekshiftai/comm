package com.ShiftAI.Communication.Infrastructure.services;

import com.ShiftAI.Communication.Infrastructure.events.MessageCreatedEvent;
import com.ShiftAI.Communication.Infrastructure.models.Message;
import com.ShiftAI.Communication.Infrastructure.models.Conversation;
import com.ShiftAI.Communication.Infrastructure.models.SenderType;
import com.ShiftAI.Communication.Infrastructure.models.MessageType;
import com.ShiftAI.Communication.Infrastructure.repos.MessageRepository;
import com.ShiftAI.Communication.Infrastructure.repos.ConversationRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.Map;

@Service
public class MessageService {

    @Autowired
    private MessageRepository messageRepository;
    @Autowired
    private ConversationRepository conversationRepository;
    @Autowired
    private ApplicationEventPublisher eventPublisher;

    public List<Message> getAllMessages() {
        return messageRepository.findAll();
    }

    public Optional<Message> getMessageById(UUID id) {
        return messageRepository.findById(id);
    }

    public Message createMessage(Message message) {
        Conversation conversation = conversationRepository.findById(message.getConversation().getId())
                .orElseThrow(() -> new RuntimeException("Conversation not found"));
        message.setConversation(conversation);
        message.setTimestamp(Instant.now());
        Message savedMessage = messageRepository.save(message);
        
        // Publish event for automatic embedding generation
        eventPublisher.publishEvent(new MessageCreatedEvent(savedMessage));
        
        return savedMessage;
    }

    public Message updateMessage(UUID id, Message messageDetails) {
        Message message = messageRepository.findById(id).orElseThrow(() -> new RuntimeException("Message not found with id " + id));
        message.setSender(messageDetails.getSender());
        message.setMessage(messageDetails.getMessage());
        message.setTimestamp(messageDetails.getTimestamp());
        message.setIntent(messageDetails.getIntent());
        message.setEntities(messageDetails.getEntities());
        message.setAnnotations(messageDetails.getAnnotations());
        message.setMessageType(messageDetails.getMessageType());
        message.setSourceEvent(messageDetails.getSourceEvent());

        if (messageDetails.getConversation() != null && messageDetails.getConversation().getId() != null) {
            Conversation conversation = conversationRepository.findById(messageDetails.getConversation().getId())
                    .orElseThrow(() -> new RuntimeException("Conversation not found"));
            message.setConversation(conversation);
        }
        return messageRepository.save(message);
    }

    public void deleteMessage(UUID id) {
        messageRepository.deleteById(id);
    }

    public List<Message> getMessagesByConversation(Conversation conversation) {
        return messageRepository.findByConversation(conversation);
    }

    public List<Message> getMessagesByConversationOrderByTimestampAsc(Conversation conversation) {
        return messageRepository.findByConversationOrderByTimestampAsc(conversation);
    }

    public List<Message> getMessagesBySender(SenderType sender) {
        return messageRepository.findBySender(sender);
    }

    public List<Message> getMessagesByIntent(String intent) {
        return messageRepository.findByIntent(intent);
    }

    public List<Message> getMessagesByMessageType(MessageType messageType) {
        return messageRepository.findByMessageType(messageType);
    }
} 