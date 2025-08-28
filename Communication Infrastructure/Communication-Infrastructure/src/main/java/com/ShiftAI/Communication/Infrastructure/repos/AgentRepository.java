package com.ShiftAI.Communication.Infrastructure.repos;

import com.ShiftAI.Communication.Infrastructure.models.Agent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface AgentRepository extends JpaRepository<Agent, UUID> {
    List<Agent> findByPlatform(String platform);
    List<Agent> findByName(String name);
    List<Agent> findByVersion(String version);
    Optional<Agent> findByNameAndPlatform(String name, String platform);
} 