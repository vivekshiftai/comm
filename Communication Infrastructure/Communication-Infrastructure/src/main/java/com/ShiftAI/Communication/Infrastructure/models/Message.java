package com.ShiftAI.Communication.Infrastructure.models;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import lombok.*;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import com.vladmihalcea.hibernate.type.json.JsonType;
import org.hibernate.annotations.Type;

@Entity
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Table(name = "messages")
@JsonIgnoreProperties(ignoreUnknown = true)
public class Message {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "conversation_id", nullable = false)
    private Conversation conversation;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private SenderType sender;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String message;

    @Column(nullable = false)
    private Instant timestamp;

    private String intent;

    @Type(JsonType.class)
    @Column(columnDefinition = "JSON")
    private Map<String, Object> entities;

    @Type(JsonType.class)
    @Column(columnDefinition = "JSON")
    private Map<String, Object> annotations;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private MessageType messageType;

    @Type(JsonType.class)
    @Column(columnDefinition = "JSON")
    private Map<String, Object> sourceEvent;

    @Column(columnDefinition = "JSON")
    private String messageEmbedding;
} 