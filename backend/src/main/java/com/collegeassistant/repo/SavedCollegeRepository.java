package com.collegeassistant.repo;

import com.collegeassistant.model.SavedCollege;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface SavedCollegeRepository extends JpaRepository<SavedCollege, Long> {
    List<SavedCollege> findByStudentIdOrderBySavedAtDesc(String studentId);
    Optional<SavedCollege> findByStudentIdAndCollegeId(String studentId, Long collegeId);
    void deleteByStudentIdAndCollegeId(String studentId, Long collegeId);
}
