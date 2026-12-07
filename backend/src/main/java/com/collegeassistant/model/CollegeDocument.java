package com.collegeassistant.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "college_documents")
public class CollegeDocument {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long collegeId;
    private String title;
    private String originalFilename;
    private LocalDateTime uploadedAt = LocalDateTime.now();

    public CollegeDocument() {}
    public CollegeDocument(Long collegeId, String title, String originalFilename) {
        this.collegeId = collegeId; this.title = title; this.originalFilename = originalFilename;
    }
    public Long getId() { return id; }
    public Long getCollegeId() { return collegeId; }
    public String getTitle() { return title; }
    public String getOriginalFilename() { return originalFilename; }
    public LocalDateTime getUploadedAt() { return uploadedAt; }
}
