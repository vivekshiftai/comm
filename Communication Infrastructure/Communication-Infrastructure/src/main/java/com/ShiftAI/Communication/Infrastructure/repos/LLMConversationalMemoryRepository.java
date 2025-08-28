package com.ShiftAI.Communication.Infrastructure.repos;

import com.ShiftAI.Communication.Infrastructure.models.LLMConversationalMemory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface LLMConversationalMemoryRepository extends JpaRepository<LLMConversationalMemory, UUID> {
    
    @Query("SELECT lcm FROM LLMConversationalMemory lcm WHERE lcm.user.userId = :userId AND lcm.agent.id = :agentId ORDER BY lcm.createdAt DESC")
    List<LLMConversationalMemory> findByUserIdAndAgentIdOrderByCreatedAtDesc(@Param("userId") UUID userId, @Param("agentId") UUID agentId);
}
