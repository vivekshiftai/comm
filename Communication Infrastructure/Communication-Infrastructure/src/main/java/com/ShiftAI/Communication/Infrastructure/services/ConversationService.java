package com.ShiftAI.Communication.Infrastructure.services;

import com.ShiftAI.Communication.Infrastructure.events.ConversationCreatedEvent;
import com.ShiftAI.Communication.Infrastructure.models.Conversation;
import com.ShiftAI.Communication.Infrastructure.models.User;
import com.ShiftAI.Communication.Infrastructure.models.Agent;
import com.ShiftAI.Communication.Infrastructure.repos.ConversationRepository;
import com.ShiftAI.Communication.Infrastructure.repos.UserRepository;
import com.ShiftAI.Communication.Infrastructure.repos.AgentRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class ConversationService {

    @Autowired
    private ConversationRepository conversationRepository;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private AgentRepository agentRepository;
    @Autowired
    private ApplicationEventPublisher eventPublisher;

    public List<Conversation> getAllConversations() {
        return conversationRepository.findAll();
    }

    public Optional<Conversation> getConversationById(UUID id) {
        return conversationRepository.findById(id);
    }

    public Conversation createConversation(Conversation conversation) {
        // Ensure user and agent exist before saving conversation
        User user = userRepository.findById(conversation.getUser().getUserId())
                .orElseThrow(() -> new RuntimeException("User not found"));
        Agent agent = agentRepository.findById(conversation.getAgent().getId())
                .orElseThrow(() -> new RuntimeException("Agent not found"));

        conversation.setUser(user);
        conversation.setAgent(agent);
        conversation.setStartedAt(Instant.now());
        Conversation savedConversation = conversationRepository.save(conversation);
        
        // Publish event for automatic embedding generation
        eventPublisher.publishEvent(new ConversationCreatedEvent(savedConversation));
        
        return savedConversation;
    }

    public Conversation updateConversation(UUID id, Conversation conversationDetails) {
        Conversation conversation = conversationRepository.findById(id).orElseThrow(() -> new RuntimeException("Conversation not found with id " + id));

        conversation.setExternalId(conversationDetails.getExternalId());
        conversation.setChannel(conversationDetails.getChannel());
        conversation.setTopic(conversationDetails.getTopic());
        conversation.setStartedAt(conversationDetails.getStartedAt());
        conversation.setEndedAt(conversationDetails.getEndedAt());
        conversation.setMetadata(conversationDetails.getMetadata());

        // Update user and agent if provided and exist
        if (conversationDetails.getUser() != null && conversationDetails.getUser().getUserId() != null) {
            User user = userRepository.findById(conversationDetails.getUser().getUserId())
                    .orElseThrow(() -> new RuntimeException("User not found"));
            conversation.setUser(user);
        }
        if (conversationDetails.getAgent() != null && conversationDetails.getAgent().getId() != null) {
            Agent agent = agentRepository.findById(conversationDetails.getAgent().getId())
                    .orElseThrow(() -> new RuntimeException("Agent not found"));
            conversation.setAgent(agent);
        }

        return conversationRepository.save(conversation);
    }

    public void deleteConversation(UUID id) {
        conversationRepository.deleteById(id);
    }

    public List<Conversation> getConversationsByUser(User user) {
        return conversationRepository.findByUser(user);
    }

    public List<Conversation> getConversationsByAgent(Agent agent) {
        return conversationRepository.findByAgent(agent);
    }

    public List<Conversation> getConversationsByChannel(String channel) {
        return conversationRepository.findByChannel(channel);
    }

    public List<Conversation> getConversationsByStartedAtBetween(Instant start, Instant end) {
        return conversationRepository.findByStartedAtBetween(start, end);
    }

    public List<Conversation> getConversationsByUserAndAgent(User user, Agent agent) {
        return conversationRepository.findByUserAndAgent(user, agent);
    }

    public UserRepository getUserRepository() {
        return userRepository;
    }

    public AgentRepository getAgentRepository() {
        return agentRepository;
    }
}
