package com.ShiftAI.Communication.Infrastructure.services;

import com.ShiftAI.Communication.Infrastructure.models.Agent;
import com.ShiftAI.Communication.Infrastructure.repos.AgentRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class AgentService {

    @Autowired
    private AgentRepository agentRepository;

    public List<Agent> getAllAgents() {
        return agentRepository.findAll();
    }

    public Optional<Agent> getAgentById(UUID id) {
        return agentRepository.findById(id);
    }

    public Agent createAgent(Agent agent) {
        return agentRepository.save(agent);
    }

    public Agent updateAgent(UUID id, Agent agentDetails) {
        Agent agent = agentRepository.findById(id).orElseThrow(() -> new RuntimeException("Agent not found with id " + id));
        agent.setName(agentDetails.getName());
        agent.setPlatform(agentDetails.getPlatform());
        agent.setVersion(agentDetails.getVersion());
        agent.setMetadata(agentDetails.getMetadata());
        return agentRepository.save(agent);
    }

    public void deleteAgent(UUID id) {
        agentRepository.deleteById(id);
    }

    public Optional<Agent> findByNameAndPlatform(String name, String platform) {
        return agentRepository.findByNameAndPlatform(name, platform);
    }
} 