package com.collegeassistant.controller;

import com.collegeassistant.model.EnquiryStatus;
import com.collegeassistant.service.AdminEnquiryService;
import com.collegeassistant.service.AdminEnquiryService.AdminEnquiryView;
import com.collegeassistant.service.AdminEnquiryService.AdminProfile;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin")
public class AdminController {
    private final AdminEnquiryService adminEnquiries;

    public AdminController(AdminEnquiryService adminEnquiries) {
        this.adminEnquiries = adminEnquiries;
    }

    @GetMapping("/profile")
    public AdminProfile profile() {
        return adminEnquiries.profile();
    }

    @GetMapping("/enquiries")
    public List<AdminEnquiryView> enquiries() {
        return adminEnquiries.enquiries();
    }

    @PatchMapping("/enquiries/{enquiryId}")
    public AdminEnquiryView updateEnquiry(
        @PathVariable Long enquiryId,
        @Valid @RequestBody UpdateEnquiryRequest request
    ) {
        return adminEnquiries.update(enquiryId, request.status(), request.staffReply());
    }

    public record UpdateEnquiryRequest(
        @NotNull EnquiryStatus status,
        @Size(max = 4000, message = "Responses must be 4,000 characters or fewer.")
        String staffReply
    ) {}
}
