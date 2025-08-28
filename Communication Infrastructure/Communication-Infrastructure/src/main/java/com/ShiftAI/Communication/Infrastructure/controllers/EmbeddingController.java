package com.ShiftAI.Communication.Infrastructure.controllers;

import com.ShiftAI.Communication.Infrastructure.services.EmbeddingGenerationService;
import com.ShiftAI.Communication.Infrastructure.repos.ConversationRepository;
import com.ShiftAI.Communication.Infrastructure.repos.MessageRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/embeddings")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Embedding Management", description = "API endpoints for managing embeddings")
public class EmbeddingController {

    private final EmbeddingGenerationService embeddingGenerationService;
    private final ConversationRepository conversationRepository;
    private final MessageRepository messageRepository;

    @PostMapping("/generate/conversations")
    @Operation(summary = "Generate embeddings for all conversations", description = "Generate and store embeddings for conversation topics")
    public ResponseEntity<String> generateConversationEmbeddings() {
        try {
            log.info("Starting conversation embedding generation...");
            embeddingGenerationService.generateEmbeddingsForAllConversations();
            return ResponseEntity.ok("Conversation embeddings generated successfully");
        } catch (Exception e) {
            log.error("Error generating conversation embeddings", e);
            return ResponseEntity.internalServerError().body("Error generating conversation embeddings: " + e.getMessage());
        }
    }

    @PostMapping("/generate/messages")
    @Operation(summary = "Generate embeddings for all messages", description = "Generate and store embeddings for messages")
    public ResponseEntity<String> generateMessageEmbeddings() {
        try {
            log.info("Starting message embedding generation...");
            embeddingGenerationService.generateEmbeddingsForAllMessages();
            return ResponseEntity.ok("Message embeddings generated successfully");
        } catch (Exception e) {
            log.error("Error generating message embeddings", e);
            return ResponseEntity.internalServerError().body("Error generating message embeddings: " + e.getMessage());
        }
    }

    @PostMapping("/generate/all")
    @Operation(summary = "Generate embeddings for all data", description = "Generate embeddings for both conversations and messages")
    public ResponseEntity<String> generateAllEmbeddings() {
        try {
            log.info("Starting embedding generation for all data...");
            embeddingGenerationService.generateEmbeddingsForAllConversations();
            embeddingGenerationService.generateEmbeddingsForAllMessages();
            return ResponseEntity.ok("All embeddings generated successfully");
        } catch (Exception e) {
            log.error("Error generating embeddings", e);
            return ResponseEntity.internalServerError().body("Error generating embeddings: " + e.getMessage());
        }
    }

    @PostMapping("/generate/batch")
    @Operation(summary = "Generate embeddings in batches", description = "Generate embeddings in smaller batches to avoid timeouts")
    public ResponseEntity<String> generateEmbeddingsInBatches(
            @RequestParam(defaultValue = "50") int batchSize,
            @RequestParam(defaultValue = "1000") long delayMs) {
        try {
            log.info("Starting batch embedding generation with batch size: {} and delay: {}ms", batchSize, delayMs);
            embeddingGenerationService.generateEmbeddingsInBatches(batchSize, delayMs);
            return ResponseEntity.ok("Batch embedding generation completed successfully");
        } catch (Exception e) {
            log.error("Error in batch embedding generation", e);
            return ResponseEntity.internalServerError().body("Error in batch embedding generation: " + e.getMessage());
        }
    }

    @GetMapping("/health")
    @Operation(summary = "Embedding service health check")
    public ResponseEntity<String> health() {
        return ResponseEntity.ok("Embedding service is healthy");
    }

    @GetMapping("/stats")
    @Operation(summary = "Get data statistics", description = "Get total conversations and messages count with cost/time estimates")
    public ResponseEntity<Map<String, Object>> getDataStats() {
        try {
            long conversationCount = conversationRepository.count();
            long messageCount = messageRepository.count();
            
            Map<String, Object> stats = new HashMap<>();
            stats.put("totalConversations", conversationCount);
            stats.put("totalMessages", messageCount);
            stats.put("estimatedCost", calculateEstimatedCost(conversationCount, messageCount));
            stats.put("estimatedTime", calculateEstimatedTime(conversationCount, messageCount));
            
            return ResponseEntity.ok(stats);
        } catch (Exception e) {
            log.error("Error getting data stats", e);
            return ResponseEntity.status(500)
                    .body(Map.of("error", "Failed to get data stats: " + e.getMessage()));
        }
    }
    
    private String calculateEstimatedCost(long conversations, long messages) {
        // OpenAI text-embedding-ada-002: $0.0001 per 1K tokens
        // Rough estimate: 100 tokens per conversation topic, 50 tokens per message
        double totalTokens = (conversations * 100) + (messages * 50);
        double costUSD = (totalTokens / 1000) * 0.0001;
        return String.format("$%.4f USD", costUSD);
    }
    
    private String calculateEstimatedTime(long conversations, long messages) {
        // Rough estimate: 1 second per API call
        long totalCalls = conversations + messages;
        long seconds = totalCalls;
        if (seconds < 60) {
            return seconds + " seconds";
        } else if (seconds < 3600) {
            return (seconds / 60) + " minutes";
        } else {
            return (seconds / 3600) + " hours";
        }
    }
} 