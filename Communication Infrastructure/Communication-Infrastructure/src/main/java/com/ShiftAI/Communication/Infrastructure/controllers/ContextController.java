package com.ShiftAI.Communication.Infrastructure.controllers;

import com.ShiftAI.Communication.Infrastructure.dto.ContextRequest;
import com.ShiftAI.Communication.Infrastructure.dto.ContextResponse;
import com.ShiftAI.Communication.Infrastructure.models.Conversation;
import com.ShiftAI.Communication.Infrastructure.models.Message;
import com.ShiftAI.Communication.Infrastructure.services.ContextCompilationService;
import com.ShiftAI.Communication.Infrastructure.services.SemanticSearchService;
import com.ShiftAI.Communication.Infrastructure.services.ContextWindowService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import java.time.Instant;
import java.util.List;

@RestController
@RequestMapping("/api/context")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Context Retrieval", description = "API endpoints for retrieving conversation context using semantic search")
public class ContextController {

    private final SemanticSearchService semanticSearchService;
    private final ContextCompilationService contextCompilationService;
    private final ContextWindowService contextWindowService;

    @PostMapping("/retrieve")
    @Operation(
        summary = "Retrieve conversation context",
        description = "Retrieve relevant conversation context based on user query using semantic search"
    )
    @ApiResponses(value = {
        @ApiResponse(
            responseCode = "200",
            description = "Context retrieved successfully",
            content = @Content(schema = @Schema(implementation = ContextResponse.class))
        ),
        @ApiResponse(
            responseCode = "400",
            description = "Invalid request parameters"
        ),
        @ApiResponse(
            responseCode = "404",
            description = "User or agent not found"
        ),
        @ApiResponse(
            responseCode = "500",
            description = "Internal server error"
        )
    })
    public ResponseEntity<ContextResponse> retrieveContext(@Valid @RequestBody ContextRequest request) {
        try {
            log.info("Processing context retrieval request for user: {}, agent: {}, query: {}", 
                    request.getUserId(), request.getAgentId(), request.getUserQuery());

            // Validate input parameters
            if (request.getUserId() == null) {
                return ResponseEntity.badRequest().build();
            }
            if (request.getAgentId() == null) {
                return ResponseEntity.badRequest().build();
            }
            if (request.getUserQuery() == null || request.getUserQuery().trim().isEmpty()) {
                return ResponseEntity.badRequest().build();
            }

            // Find relevant conversations
            List<Conversation> relevantConversations = semanticSearchService.findRelevantConversations(
                    request.getUserId(), 
                    request.getAgentId(), 
                    request.getUserQuery()
            );

            // Find relevant messages within those conversations
            List<Message> relevantMessages = semanticSearchService.findRelevantMessages(
                    relevantConversations, 
                    request.getUserQuery()
            );

            // Compile context
            String compiledPrompt = contextCompilationService.compileContext(
                    request.getUserQuery(), 
                    relevantConversations, 
                    relevantMessages
            );

            // Count only conversations that have relevant messages
            long relevantConversationCount = relevantConversations.stream()
                .filter(conversation -> 
                    relevantMessages.stream()
                        .anyMatch(message -> 
                            message.getConversation() != null && 
                            message.getConversation().getId().equals(conversation.getId())
                        )
                )
                .count();

            // Build response
            ContextResponse response = ContextResponse.builder()
                    .compiledPrompt(compiledPrompt)
                    .aiResponse(null)
                    .userQuery(request.getUserQuery())
                    .userId(request.getUserId())
                    .agentId(request.getAgentId())
                    .totalConversationsFound((int) relevantConversationCount)
                    .queryTimestamp(Instant.now())
                    .build();

            log.info("Successfully retrieved context with {} relevant conversations found", relevantConversationCount);
            return ResponseEntity.ok(response);

        } catch (RuntimeException e) {
            log.error("Error processing context retrieval request", e);
            
            // Check if it's a "not found" error
            if (e.getMessage() != null && e.getMessage().contains("not found")) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(ContextResponse.builder()
                                .compiledPrompt("Error: " + e.getMessage())
                                .userQuery(request.getUserQuery())
                                .userId(request.getUserId())
                                .agentId(request.getAgentId())
                                .totalConversationsFound(0)
                                .queryTimestamp(Instant.now())
                                .build());
            }
            
            // Return 500 for other errors
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(ContextResponse.builder()
                            .compiledPrompt("Error: Failed to retrieve context. Please try again later.")
                            .aiResponse(null)
                            .userQuery(request.getUserQuery())
                            .userId(request.getUserId())
                            .agentId(request.getAgentId())
                            .totalConversationsFound(0)
                            .queryTimestamp(Instant.now())
                            .build());
        }
    }

    @PostMapping("/retrieve/concise")
    @Operation(
        summary = "Retrieve concise conversation context",
        description = "Retrieve relevant conversation context in a concise format for quick responses"
    )
    public ResponseEntity<ContextResponse> retrieveConciseContext(@Valid @RequestBody ContextRequest request) {
        try {
            log.info("Processing concise context retrieval request for user: {}, agent: {}, query: {}", 
                    request.getUserId(), request.getAgentId(), request.getUserQuery());

            // Validate input parameters
            if (request.getUserId() == null || request.getAgentId() == null || 
                request.getUserQuery() == null || request.getUserQuery().trim().isEmpty()) {
                return ResponseEntity.badRequest().build();
            }

            // Find relevant conversations and messages
            List<Conversation> relevantConversations = semanticSearchService.findRelevantConversations(
                    request.getUserId(), request.getAgentId(), request.getUserQuery());
            List<Message> relevantMessages = semanticSearchService.findRelevantMessages(
                    relevantConversations, request.getUserQuery());

            // Compile concise context
            String compiledPrompt = contextCompilationService.compileConciseContext(
                    request.getUserQuery(), relevantConversations, relevantMessages);

            // Build response
            ContextResponse response = ContextResponse.builder()
                    .compiledPrompt(compiledPrompt)
                    .aiResponse(null)
                    .userQuery(request.getUserQuery())
                    .userId(request.getUserId())
                    .agentId(request.getAgentId())
                    .totalConversationsFound(relevantConversations.size())
                    .queryTimestamp(Instant.now())
                    .build();

            log.info("Successfully retrieved concise context with {} conversations found", relevantConversations.size());
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("Error processing concise context retrieval request", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(ContextResponse.builder()
                            .compiledPrompt("Error: Failed to retrieve concise context. Please try again later.")
                            .aiResponse(null)
                            .userQuery(request.getUserQuery())
                            .userId(request.getUserId())
                            .agentId(request.getAgentId())
                            .totalConversationsFound(0)
                            .queryTimestamp(Instant.now())
                            .build());
        }
    }

    @PostMapping("/retrieve/json")
    @Operation(
        summary = "Retrieve conversation context in JSON format",
        description = "Retrieve relevant conversation context in structured JSON format for programmatic processing"
    )
    public ResponseEntity<ContextResponse> retrieveJsonContext(@Valid @RequestBody ContextRequest request) {
        try {
            log.info("Processing JSON context retrieval request for user: {}, agent: {}, query: {}", 
                    request.getUserId(), request.getAgentId(), request.getUserQuery());

            // Validate input parameters
            if (request.getUserId() == null || request.getAgentId() == null || 
                request.getUserQuery() == null || request.getUserQuery().trim().isEmpty()) {
                return ResponseEntity.badRequest().build();
            }

            // Find relevant conversations and messages
            List<Conversation> relevantConversations = semanticSearchService.findRelevantConversations(
                    request.getUserId(), request.getAgentId(), request.getUserQuery());
            List<Message> relevantMessages = semanticSearchService.findRelevantMessages(
                    relevantConversations, request.getUserQuery());

            // Compile JSON context
            String compiledPrompt = contextCompilationService.compileJsonContext(
                    request.getUserQuery(), relevantConversations, relevantMessages);

            // Build response
            ContextResponse response = ContextResponse.builder()
                    .compiledPrompt(compiledPrompt)
                    .aiResponse(null)
                    .userQuery(request.getUserQuery())
                    .userId(request.getUserId())
                    .agentId(request.getAgentId())
                    .totalConversationsFound(relevantConversations.size())
                    .queryTimestamp(Instant.now())
                    .build();

            log.info("Successfully retrieved JSON context with {} conversations found", relevantConversations.size());
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("Error processing JSON context retrieval request", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(ContextResponse.builder()
                            .compiledPrompt("Error: Failed to retrieve JSON context. Please try again later.")
                            .aiResponse(null)
                            .userQuery(request.getUserQuery())
                            .userId(request.getUserId())
                            .agentId(request.getAgentId())
                            .totalConversationsFound(0)
                            .queryTimestamp(Instant.now())
                            .build());
        }
    }

    @PostMapping("/retrieve/ai-compiled")
    @Operation(
        summary = "Retrieve AI-compiled conversation context using unified memory",
        description = "Retrieve relevant conversation context using both short-term (Redis) and long-term (MySQL) memory, then compile it using AI chat completions"
    )
    @ApiResponses(value = {
        @ApiResponse(
            responseCode = "200",
            description = "AI-compiled context retrieved successfully",
            content = @Content(schema = @Schema(implementation = ContextResponse.class))
        ),
        @ApiResponse(
            responseCode = "400",
            description = "Invalid request parameters"
        ),
        @ApiResponse(
            responseCode = "404",
            description = "User or agent not found"
        ),
        @ApiResponse(
            responseCode = "500",
            description = "Internal server error or OpenAI API failure"
        )
    })
    public ResponseEntity<ContextResponse> retrieveAICompiledContext(@Valid @RequestBody ContextRequest request) {
        try {
            log.info("Processing unified memory AI-compiled context retrieval for user: {}, agent: {}, query: {}", 
                    request.getUserId(), request.getAgentId(), request.getUserQuery());

            // Validate input parameters
            if (request.getUserId() == null || request.getAgentId() == null || 
                request.getUserQuery() == null || request.getUserQuery().trim().isEmpty()) {
                return ResponseEntity.badRequest().build();
            }

            // Step 1: Get relevant conversations and messages from long-term memory (MySQL)
            List<Conversation> relevantConversations = semanticSearchService.findRelevantConversations(
                    request.getUserId(), request.getAgentId(), request.getUserQuery());
            List<Message> relevantMessages = semanticSearchService.findRelevantMessages(
                    relevantConversations, request.getUserQuery());

            // Step 2: Use unified memory approach to compile context
            String compiledPrompt = contextCompilationService.compileUnifiedContext(
                    request.getUserId(), 
                    request.getAgentId(), 
                    request.getUserQuery(), 
                    relevantConversations, 
                    relevantMessages
            );

            // Step 3: Update context window with the new turn (includes summary update)
            contextWindowService.updateContextWindow(
                    request.getUserId(), 
                    request.getAgentId(), 
                    request.getUserQuery(), 
                    compiledPrompt
            );

            // Step 5: Count relevant conversations for response
            int totalConversationsFound = (int) relevantConversations.stream()
                .filter(conversation -> 
                    relevantMessages.stream()
                        .anyMatch(message -> 
                            message.getConversation() != null && 
                            message.getConversation().getId().equals(conversation.getId())
                        )
                )
                .count();

            // Step 6: Build response
            ContextResponse response = ContextResponse.builder()
                    .compiledPrompt(compiledPrompt)
                    .aiResponse(null) // We're returning context prompt, not LLM response
                    .userQuery(request.getUserQuery())
                    .userId(request.getUserId())
                    .agentId(request.getAgentId())
                    .totalConversationsFound(totalConversationsFound)
                    .queryTimestamp(Instant.now())
                    .build();

            log.info("Successfully generated unified context prompt with {} conversations found", totalConversationsFound);
            return ResponseEntity.ok(response);

        } catch (RuntimeException e) {
            log.error("Error processing unified memory AI-compiled context retrieval request", e);
            
            // Check if it's a "not found" error
            if (e.getMessage() != null && e.getMessage().contains("not found")) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(ContextResponse.builder()
                                .compiledPrompt("Error: " + e.getMessage())
                                .aiResponse(null)
                                .userQuery(request.getUserQuery())
                                .userId(request.getUserId())
                                .agentId(request.getAgentId())
                                .totalConversationsFound(0)
                                .queryTimestamp(Instant.now())
                                .build());
            }
            
            // Return 500 for other errors
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(ContextResponse.builder()
                            .compiledPrompt("Error: Failed to retrieve unified context. Please try again later.")
                            .aiResponse(null)
                            .userQuery(request.getUserQuery())
                            .userId(request.getUserId())
                            .agentId(request.getAgentId())
                            .totalConversationsFound(0)
                            .queryTimestamp(Instant.now())
                            .build());
        }
    }

    @GetMapping("/health")
    @Operation(summary = "Health check", description = "Check if the context retrieval service is healthy")
    public ResponseEntity<String> health() {
        return ResponseEntity.ok("Context retrieval service is healthy");
    }
} 