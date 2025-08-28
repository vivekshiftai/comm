package com.ShiftAI.Communication.Infrastructure.repos;

import com.ShiftAI.Communication.Infrastructure.models.Message;
import com.ShiftAI.Communication.Infrastructure.models.Conversation;
import com.ShiftAI.Communication.Infrastructure.models.SenderType;
import com.ShiftAI.Communication.Infrastructure.models.MessageType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface MessageRepository extends JpaRepository<Message, UUID> {
    List<Message> findByConversation(Conversation conversation);
    List<Message> findByConversationOrderByTimestampAsc(Conversation conversation);
    List<Message> findByIntent(String intent);
    List<Message> findBySender(SenderType sender);
    List<Message> findByMessageType(MessageType messageType);
} 