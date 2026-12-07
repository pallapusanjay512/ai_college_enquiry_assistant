package com.collegeassistant.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "chat_conversations", indexes = @Index(
    name = "idx_conversation_student_updated", columnList = "studentId, updatedAt"))
public class ChatConversation {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, length = 36)
    private String studentId;
    @Column(nullable = false)
    private Long collegeId;
    @Column(nullable = false, length = 120)
    private String title;
    @Column(nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();
    @Column(nullable = false)
    private LocalDateTime updatedAt = LocalDateTime.now();

    public ChatConversation() {}
    public ChatConversation(String studentId, Long collegeId, String title) {
        this.studentId = studentId;
        this.collegeId = collegeId;
        this.title = title;
    }

    public void touch() { updatedAt = LocalDateTime.now(); }
    public Long getId() { return id; }
    public String getStudentId() { return studentId; }
    public Long getCollegeId() { return collegeId; }
    public String getTitle() { return title; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}
