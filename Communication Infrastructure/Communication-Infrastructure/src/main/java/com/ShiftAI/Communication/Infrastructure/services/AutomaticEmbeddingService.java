package com.ShiftAI.Communication.Infrastructure.services;

import com.ShiftAI.Communication.Infrastructure.events.ConversationCreatedEvent;
import com.ShiftAI.Communication.Infrastructure.events.MessageCreatedEvent;
import com.ShiftAI.Communication.Infrastructure.models.Conversation;
import com.ShiftAI.Communication.Infrastructure.models.Message;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
@ConditionalOnProperty(name = "embedding.auto-generate.enabled", havingValue = "true")
public class AutomaticEmbeddingService {

    private final EmbeddingGenerationService embeddingGenerationService;

    @EventListener
    // @Async  // Temporarily remove async for testing
    public void handleConversationCreated(ConversationCreatedEvent event) {
        Conversation conversation = event.getConversation();
        if (conversation.getTopic() != null && !conversation.getTopic().trim().isEmpty()) {
            try {
                log.info("Starting embedding generation for conversation: {}", conversation.getId());
                embeddingGenerationService.generateAndStoreConversationEmbedding(conversation);
                log.info("✅ Successfully generated and stored embedding for conversation: {}", conversation.getId());
            } catch (Exception e) {
                log.error("❌ Auto-embedding failed for conversation: {}", conversation.getId(), e);
            }
        }
    }

    @EventListener
    // @Async  // Temporarily remove async for testing
    public void handleMessageCreated(MessageCreatedEvent event) {
        Message message = event.getMessage();
        if (message.getMessage() != null && !message.getMessage().trim().isEmpty()) {
            try {
                log.info("Starting embedding generation for message: {}", message.getId());
                embeddingGenerationService.generateAndStoreMessageEmbedding(message);
                log.info("✅ Successfully generated and stored embedding for message: {}", message.getId());
            } catch (Exception e) {
                log.error("❌ Auto-embedding failed for message: {}", message.getId(), e);
            }
        }
    }
} 