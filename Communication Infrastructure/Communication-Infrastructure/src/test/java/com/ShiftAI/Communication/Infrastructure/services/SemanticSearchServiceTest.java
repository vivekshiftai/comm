package com.ShiftAI.Communication.Infrastructure.services;

import com.ShiftAI.Communication.Infrastructure.models.Agent;
import com.ShiftAI.Communication.Infrastructure.models.Conversation;
import com.ShiftAI.Communication.Infrastructure.models.Message;
import com.ShiftAI.Communication.Infrastructure.models.User;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SemanticSearchServiceTest {

    @Mock
    private OpenAIEmbeddingService openAIEmbeddingService;

    @Mock
    private ConversationService conversationService;

    @Mock
    private MessageService messageService;

    @Mock
    private UserService userService;

    @Mock
    private AgentService agentService;

    @InjectMocks
    private SemanticSearchService semanticSearchService;

    @Test
    void testFindRelevantConversations_NoConversationsFound() {
        // Arrange
        UUID userId = UUID.randomUUID();
        UUID agentId = UUID.randomUUID();
        String userQuery = "test query";

        User user = new User();
        user.setUserId(userId);
        Agent agent = new Agent();
        agent.setId(agentId);

        when(userService.getUserById(userId)).thenReturn(Optional.of(user));
        when(agentService.getAgentById(agentId)).thenReturn(Optional.of(agent));
        when(conversationService.getConversationsByUserAndAgent(user, agent)).thenReturn(Collections.emptyList());

        // Act
        List<Conversation> result = semanticSearchService.findRelevantConversations(userId, agentId, userQuery);

        // Assert
        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    @Test
    void testFindRelevantConversations_UserNotFound() {
        // Arrange
        UUID userId = UUID.randomUUID();
        UUID agentId = UUID.randomUUID();
        String userQuery = "test query";

        when(userService.getUserById(userId)).thenReturn(Optional.empty());

        // Act & Assert
        assertThrows(RuntimeException.class, () -> {
            semanticSearchService.findRelevantConversations(userId, agentId, userQuery);
        });
    }

    @Test
    void testFindRelevantConversations_AgentNotFound() {
        // Arrange
        UUID userId = UUID.randomUUID();
        UUID agentId = UUID.randomUUID();
        String userQuery = "test query";

        User user = new User();
        user.setUserId(userId);

        when(userService.getUserById(userId)).thenReturn(Optional.of(user));
        when(agentService.getAgentById(agentId)).thenReturn(Optional.empty());

        // Act & Assert
        assertThrows(RuntimeException.class, () -> {
            semanticSearchService.findRelevantConversations(userId, agentId, userQuery);
        });
    }
} 