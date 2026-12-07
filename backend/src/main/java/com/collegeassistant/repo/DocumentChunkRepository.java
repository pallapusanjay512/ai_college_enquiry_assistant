package com.collegeassistant.repo;
import com.collegeassistant.model.DocumentChunk;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface DocumentChunkRepository extends JpaRepository<DocumentChunk, Long> {
    List<DocumentChunk> findByCollegeId(Long collegeId);
    void deleteByDocumentIdAndCollegeId(Long documentId, Long collegeId);
}
