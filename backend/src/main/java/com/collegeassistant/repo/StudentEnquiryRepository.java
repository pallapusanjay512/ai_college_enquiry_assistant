package com.collegeassistant.repo;

import com.collegeassistant.model.StudentEnquiry;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface StudentEnquiryRepository extends JpaRepository<StudentEnquiry, Long> {
    List<StudentEnquiry> findByStudentIdOrderByCreatedAtDesc(String studentId);
    List<StudentEnquiry> findByCollegeIdAndStudentNameIsNotNullOrderByCreatedAtDesc(Long collegeId);
    Optional<StudentEnquiry> findByIdAndCollegeIdAndStudentNameIsNotNull(Long id, Long collegeId);
    void deleteByConversationIdAndStudentId(Long conversationId, String studentId);
}
