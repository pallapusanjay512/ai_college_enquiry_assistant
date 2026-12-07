package com.collegeassistant.controller;

import com.collegeassistant.model.CollegeDocument;
import com.collegeassistant.repo.CollegeDocumentRepository;
import com.collegeassistant.service.CollegeCatalog;
import com.collegeassistant.service.StudentWorkspaceService;
import com.collegeassistant.service.StudentWorkspaceService.*;
import com.collegeassistant.service.PdfIngestionService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.Email;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import java.io.IOException;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "http://localhost:5173")
public class ApiController {
    private final CollegeDocumentRepository documents;
    private final PdfIngestionService ingestion;
    private final StudentWorkspaceService workspace;

    public ApiController(
        CollegeDocumentRepository documents,
        PdfIngestionService ingestion,
        StudentWorkspaceService workspace
    ) {
        this.documents = documents;
        this.ingestion = ingestion;
        this.workspace = workspace;
    }

    @GetMapping("/health")
    public Map<String, String> health() {
        return Map.of("status", "ok", "service", "AI College Enquiry Assistant");
    }

    @GetMapping("/colleges")
    public List<CollegeCatalog.CollegeInfo> colleges() {
        return CollegeCatalog.all();
    }

    @GetMapping("/documents")
    public List<Map<String, Object>> listDocuments(
        @RequestHeader(value = "X-College-Id", defaultValue = "1") Long collegeId
    ) {
        CollegeCatalog.get(collegeId);
        return documents.findByCollegeIdOrderByUploadedAtDesc(collegeId).stream().map(document ->
            Map.<String, Object>of("id", document.getId(), "title", document.getTitle(),
                "uploadedAt", document.getUploadedAt())).toList();
    }

    @PostMapping(value = "/documents", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Map<String, Object>> upload(
        @RequestHeader(value = "X-College-Id", defaultValue = "1") Long collegeId,
        @RequestParam("file") MultipartFile file
    ) throws IOException {
        CollegeCatalog.get(collegeId);
        CollegeDocument document = ingestion.ingest(collegeId, file);
        return ResponseEntity.ok(Map.of("id", document.getId(), "title", document.getTitle(),
            "message", "PDF uploaded and processed."));
    }

    @PostMapping("/chat")
    public ChatResponse ask(
        @RequestHeader("X-Student-Id") String studentId,
        @RequestHeader(value = "X-College-Id", defaultValue = "1") Long collegeId,
        @Valid @RequestBody ChatRequest request
    ) {
        return workspace.ask(studentId, collegeId, request.question(), request.conversationId());
    }

    @GetMapping("/enquiries")
    public List<EnquiryView> enquiries(@RequestHeader("X-Student-Id") String studentId) {
        return workspace.enquiries(studentId);
    }

    @PostMapping("/enquiries")
    public ResponseEntity<EnquiryView> submitEnquiry(
        @RequestHeader("X-Student-Id") String studentId,
        @RequestHeader(value = "X-College-Id", defaultValue = "1") Long collegeId,
        @Valid @RequestBody SubmitEnquiryRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(workspace.submitEnquiry(studentId, collegeId,
            request.studentName(), request.studentEmail(), request.studentPhone(), request.program(),
            request.question()));
    }

    @GetMapping("/saved-colleges")
    public List<SavedCollegeView> savedColleges(@RequestHeader("X-Student-Id") String studentId) {
        return workspace.savedColleges(studentId);
    }

    @PostMapping("/saved-colleges")
    public SavedCollegeView saveCollege(
        @RequestHeader("X-Student-Id") String studentId,
        @Valid @RequestBody SaveCollegeRequest request
    ) {
        return workspace.saveCollege(studentId, request.collegeId());
    }

    @DeleteMapping("/saved-colleges/{collegeId}")
    public ResponseEntity<Void> removeSavedCollege(
        @RequestHeader("X-Student-Id") String studentId,
        @PathVariable Long collegeId
    ) {
        workspace.removeSavedCollege(studentId, collegeId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/conversations")
    public List<ConversationView> conversations(@RequestHeader("X-Student-Id") String studentId) {
        return workspace.conversations(studentId);
    }

    @GetMapping("/conversations/{conversationId}/messages")
    public List<ChatMessageView> conversationMessages(
        @RequestHeader("X-Student-Id") String studentId,
        @PathVariable Long conversationId
    ) {
        return workspace.conversationMessages(studentId, conversationId);
    }

    @DeleteMapping("/conversations/{conversationId}")
    public ResponseEntity<Void> deleteConversation(
        @RequestHeader("X-Student-Id") String studentId,
        @PathVariable Long conversationId
    ) {
        workspace.deleteConversation(studentId, conversationId);
        return ResponseEntity.noContent().build();
    }

    public record ChatRequest(
        @NotBlank(message = "Enter a question first.")
        @Size(max = 2000, message = "Questions must be 2,000 characters or fewer.")
        String question,
        Long conversationId
    ) {}

    public record SaveCollegeRequest(Long collegeId) {}

    public record SubmitEnquiryRequest(
        @NotBlank @Size(max = 100) String studentName,
        @NotBlank @Email @Size(max = 254) String studentEmail,
        @NotBlank @Size(min = 7, max = 30) String studentPhone,
        @NotBlank @Size(max = 160) String program,
        @NotBlank @Size(max = 2000) String question
    ) {}
}
