package com.collegeassistant.repo;
import com.collegeassistant.model.CollegeDocument;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface CollegeDocumentRepository extends JpaRepository<CollegeDocument, Long> {
    List<CollegeDocument> findByCollegeIdOrderByUploadedAtDesc(Long collegeId);
}
