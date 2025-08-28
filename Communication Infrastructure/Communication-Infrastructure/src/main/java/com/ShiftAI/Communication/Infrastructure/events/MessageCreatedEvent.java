package com.ShiftAI.Communication.Infrastructure.events;

import com.ShiftAI.Communication.Infrastructure.models.Message;

public class MessageCreatedEvent {
    private final Message message;
    
    public MessageCreatedEvent(Message message) {
        this.message = message;
    }
    
    public Message getMessage() {
        return message;
    }
} 