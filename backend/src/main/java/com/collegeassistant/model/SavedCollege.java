package com.collegeassistant.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "saved_colleges", uniqueConstraints = @UniqueConstraint(
    name = "uk_saved_college_student_college", columnNames = {"studentId", "collegeId"}))
public class SavedCollege {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, length = 36)
    private String studentId;
    @Column(nullable = false)
    private Long collegeId;
    @Column(nullable = false)
    private LocalDateTime savedAt = LocalDateTime.now();

    public SavedCollege() {}
    public SavedCollege(String studentId, Long collegeId) {
        this.studentId = studentId;
        this.collegeId = collegeId;
    }

    public Long getId() { return id; }
    public String getStudentId() { return studentId; }
    public Long getCollegeId() { return collegeId; }
    public LocalDateTime getSavedAt() { return savedAt; }
}
