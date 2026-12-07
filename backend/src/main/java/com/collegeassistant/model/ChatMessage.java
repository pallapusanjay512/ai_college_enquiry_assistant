package com.collegeassistant.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "chat_messages", indexes = @Index(
    name = "idx_chat_message_conversation_created", columnList = "conversationId, createdAt"))
public class ChatMessage {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false)
    private Long conversationId;
    @Column(nullable = false, length = 12)
    private String role;
    @Column(length = 48)
    private String mode;
    @Lob @Column(nullable = false, columnDefinition = "LONGTEXT")
    private String content;
    @Lob
    private String citationsJson;
    @Column(nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    public ChatMessage() {}
    public ChatMessage(Long conversationId, String role, String mode, String content, String citationsJson) {
        this.conversationId = conversationId;
        this.role = role;
        this.mode = mode;
        this.content = content;
        this.citationsJson = citationsJson;
    }

    public Long getId() { return id; }
    public Long getConversationId() { return conversationId; }
    public String getRole() { return role; }
    public String getMode() { return mode; }
    public String getContent() { return content; }
    public String getCitationsJson() { return citationsJson; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
