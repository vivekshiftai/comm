package com.ShiftAI.Communication.Infrastructure.repos;

import com.ShiftAI.Communication.Infrastructure.models.Conversation;
import com.ShiftAI.Communication.Infrastructure.models.User;
import com.ShiftAI.Communication.Infrastructure.models.Agent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ConversationRepository extends JpaRepository<Conversation, UUID> {
    List<Conversation> findByUser(User user);
    List<Conversation> findByAgent(Agent agent);
    List<Conversation> findByChannel(String channel);
    List<Conversation> findByTopic(String topic);
    Optional<Conversation> findByExternalId(String externalId);
    List<Conversation> findByUserAndAgent(User user, Agent agent);
    List<Conversation> findByUserAndChannel(User user, String channel);
    List<Conversation> findByStartedAtBetween(Instant start, Instant end);
} 