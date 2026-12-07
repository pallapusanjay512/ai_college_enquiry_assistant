package com.collegeassistant.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "student_enquiries", indexes = @Index(
    name = "idx_enquiry_student_created", columnList = "studentId, createdAt"))
public class StudentEnquiry {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, length = 36)
    private String studentId;
    @Column(nullable = false)
    private Long collegeId;
    @Column
    private Long conversationId;
    @Column(nullable = false, length = 2000)
    private String question;
    @Lob @Column(columnDefinition = "LONGTEXT")
    private String answer;
    @Column(length = 100)
    private String studentName;
    @Column(length = 254)
    private String studentEmail;
    @Column(length = 30)
    private String studentPhone;
    @Column(length = 160)
    private String program;
    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private EnquiryStatus status = EnquiryStatus.NEW;
    @Lob @Column(columnDefinition = "LONGTEXT")
    private String staffReply;
    @Column(nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    public StudentEnquiry() {}
    public StudentEnquiry(String studentId, Long collegeId, Long conversationId, String question, String answer) {
        this.studentId = studentId;
        this.collegeId = collegeId;
        this.conversationId = conversationId;
        this.question = question;
        this.answer = answer;
        this.status = EnquiryStatus.AI_ANSWERED;
    }

    public StudentEnquiry(
        String studentId, Long collegeId, String studentName, String studentEmail,
        String studentPhone, String program, String question
    ) {
        this.studentId = studentId;
        this.collegeId = collegeId;
        this.studentName = studentName;
        this.studentEmail = studentEmail;
        this.studentPhone = studentPhone;
        this.program = program;
        this.question = question;
    }

    public void updateStaffResponse(EnquiryStatus status, String staffReply) {
        this.status = status;
        if (status == EnquiryStatus.RESPONDED && staffReply != null && !staffReply.isBlank()) {
            this.staffReply = staffReply;
        }
    }

    public Long getId() { return id; }
    public String getStudentId() { return studentId; }
    public Long getCollegeId() { return collegeId; }
    public Long getConversationId() { return conversationId; }
    public String getQuestion() { return question; }
    public String getAnswer() { return answer; }
    public String getStudentName() { return studentName; }
    public String getStudentEmail() { return studentEmail; }
    public String getStudentPhone() { return studentPhone; }
    public String getProgram() { return program; }
    public EnquiryStatus getStatus() {
        return status != null ? status : studentName == null ? EnquiryStatus.AI_ANSWERED : EnquiryStatus.NEW;
    }
    public String getStaffReply() { return staffReply; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
