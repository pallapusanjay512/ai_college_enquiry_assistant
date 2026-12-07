package com.collegeassistant.service;

import com.collegeassistant.model.EnquiryStatus;
import com.collegeassistant.model.StudentEnquiry;
import com.collegeassistant.repo.StudentEnquiryRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class AdminEnquiryService {
    private final StudentEnquiryRepository enquiries;
    private final Long collegeId;

    public AdminEnquiryService(
        StudentEnquiryRepository enquiries,
        @Value("${app.admin.college-id:1}") Long collegeId
    ) {
        this.enquiries = enquiries;
        this.collegeId = collegeId;
    }

    public AdminProfile profile() {
        CollegeCatalog.CollegeInfo college = CollegeCatalog.get(collegeId);
        return new AdminProfile(college.id(), college.name());
    }

    public List<AdminEnquiryView> enquiries() {
        return enquiries.findByCollegeIdAndStudentNameIsNotNullOrderByCreatedAtDesc(collegeId).stream()
            .map(this::toView)
            .toList();
    }

    @Transactional
    public AdminEnquiryView update(Long enquiryId, EnquiryStatus status, String staffReply) {
        if (status == EnquiryStatus.RESPONDED && (staffReply == null || staffReply.isBlank())) {
            throw new IllegalArgumentException("Add a response before marking this enquiry as responded.");
        }
        if (status != EnquiryStatus.RESPONDED && staffReply != null && !staffReply.isBlank()) {
            throw new IllegalArgumentException("A student response can only be saved when the status is Responded.");
        }
        StudentEnquiry enquiry = enquiries.findByIdAndCollegeIdAndStudentNameIsNotNull(enquiryId, collegeId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Enquiry not found."));
        enquiry.updateStaffResponse(status, staffReply == null ? null : staffReply.trim());
        return toView(enquiries.save(enquiry));
    }

    private AdminEnquiryView toView(StudentEnquiry enquiry) {
        CollegeCatalog.CollegeInfo college = CollegeCatalog.get(enquiry.getCollegeId());
        return new AdminEnquiryView(enquiry.getId(), college.id(), college.name(), enquiry.getStudentName(),
            enquiry.getStudentEmail(), enquiry.getStudentPhone(), enquiry.getProgram(), enquiry.getQuestion(),
            enquiry.getCreatedAt(), enquiry.getStatus(), enquiry.getStaffReply());
    }

    public record AdminProfile(Long collegeId, String collegeName) {}
    public record AdminEnquiryView(
        Long id, Long collegeId, String collegeName, String studentName, String studentEmail,
        String studentPhone, String program, String question, LocalDateTime createdAt,
        EnquiryStatus status, String staffReply
    ) {}
}
