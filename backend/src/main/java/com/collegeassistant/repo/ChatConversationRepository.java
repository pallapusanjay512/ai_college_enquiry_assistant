package com.collegeassistant.repo;

import com.collegeassistant.model.ChatConversation;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface ChatConversationRepository extends JpaRepository<ChatConversation, Long> {
    List<ChatConversation> findByStudentIdOrderByUpdatedAtDesc(String studentId);
    Optional<ChatConversation> findByIdAndStudentIdAndCollegeId(Long id, String studentId, Long collegeId);
    Optional<ChatConversation> findByIdAndStudentId(Long id, String studentId);
}
