package com.collegeassistant.model;

import jakarta.persistence.*;

@Entity
@Table(name = "document_chunks", indexes = @Index(name = "idx_chunk_college", columnList = "collegeId"))
public class DocumentChunk {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long collegeId;
    private Long documentId;
    private Integer pageNumber;
    @Column(length = 6000)
    private String content;

    public DocumentChunk() {}
    public DocumentChunk(Long collegeId, Long documentId, Integer pageNumber, String content) {
        this.collegeId = collegeId; this.documentId = documentId;
        this.pageNumber = pageNumber; this.content = content;
    }
    public Long getId() { return id; }
    public Long getCollegeId() { return collegeId; }
    public Long getDocumentId() { return documentId; }
    public Integer getPageNumber() { return pageNumber; }
    public String getContent() { return content; }
}
