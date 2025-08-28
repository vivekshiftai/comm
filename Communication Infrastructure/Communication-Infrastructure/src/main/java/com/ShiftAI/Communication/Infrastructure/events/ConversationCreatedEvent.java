package com.ShiftAI.Communication.Infrastructure.events;

import com.ShiftAI.Communication.Infrastructure.models.Conversation;

public class ConversationCreatedEvent {
    private final Conversation conversation;
    
    public ConversationCreatedEvent(Conversation conversation) {
        this.conversation = conversation;
    }
    
    public Conversation getConversation() {
        return conversation;
    }
} 