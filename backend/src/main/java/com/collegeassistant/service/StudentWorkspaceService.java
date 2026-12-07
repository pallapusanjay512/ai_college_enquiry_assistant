package com.collegeassistant.service;

import com.collegeassistant.model.*;
import com.collegeassistant.repo.*;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
public class StudentWorkspaceService {
    private static final TypeReference<List<ChatService.Citation>> CITATION_LIST = new TypeReference<>() {};

    private final ChatService chat;
    private final SavedCollegeRepository savedColleges;
    private final StudentEnquiryRepository enquiries;
    private final ChatConversationRepository conversations;
    private final ChatMessageRepository messages;
    private final ObjectMapper objectMapper;

    public StudentWorkspaceService(
        ChatService chat,
        SavedCollegeRepository savedColleges,
        StudentEnquiryRepository enquiries,
        ChatConversationRepository conversations,
        ChatMessageRepository messages,
        ObjectMapper objectMapper
    ) {
        this.chat = chat;
        this.savedColleges = savedColleges;
        this.enquiries = enquiries;
        this.conversations = conversations;
        this.messages = messages;
        this.objectMapper = objectMapper;
    }

    public List<SavedCollegeView> savedColleges(String studentId) {
        String owner = validateStudentId(studentId);
        return savedColleges.findByStudentIdOrderBySavedAtDesc(owner).stream()
            .map(saved -> new SavedCollegeView(saved.getId(), saved.getCollegeId(),
                CollegeCatalog.get(saved.getCollegeId()).name(), saved.getSavedAt()))
            .toList();
    }

    @Transactional
    public SavedCollegeView saveCollege(String studentId, Long collegeId) {
        String owner = validateStudentId(studentId);
        CollegeCatalog.CollegeInfo college = CollegeCatalog.get(collegeId);
        SavedCollege saved = savedColleges.findByStudentIdAndCollegeId(owner, collegeId)
            .orElseGet(() -> savedColleges.save(new SavedCollege(owner, collegeId)));
        return new SavedCollegeView(saved.getId(), collegeId, college.name(), saved.getSavedAt());
    }

    @Transactional
    public void removeSavedCollege(String studentId, Long collegeId) {
        String owner = validateStudentId(studentId);
        CollegeCatalog.get(collegeId);
        savedColleges.deleteByStudentIdAndCollegeId(owner, collegeId);
    }

    public List<EnquiryView> enquiries(String studentId) {
        String owner = validateStudentId(studentId);
        return enquiries.findByStudentIdOrderByCreatedAtDesc(owner).stream()
            .map(enquiry -> new EnquiryView(enquiry.getId(), enquiry.getCollegeId(),
                CollegeCatalog.get(enquiry.getCollegeId()).name(), enquiry.getQuestion(),
                enquiry.getAnswer(), enquiry.getConversationId(), enquiry.getCreatedAt(),
                enquiry.getStatus(), enquiry.getStaffReply()))
            .toList();
    }

    @Transactional
    public EnquiryView submitEnquiry(
        String studentId, Long collegeId, String studentName, String studentEmail,
        String studentPhone, String program, String question
    ) {
        String owner = validateStudentId(studentId);
        CollegeCatalog.CollegeInfo college = CollegeCatalog.get(collegeId);
        StudentEnquiry enquiry = enquiries.save(new StudentEnquiry(owner, collegeId,
            studentName.trim(), studentEmail.trim(), studentPhone.trim(), program.trim(), question.trim()));
        return new EnquiryView(enquiry.getId(), collegeId, college.name(), enquiry.getQuestion(),
            null, null, enquiry.getCreatedAt(), enquiry.getStatus(), null);
    }

    public List<ConversationView> conversations(String studentId) {
        String owner = validateStudentId(studentId);
        return conversations.findByStudentIdOrderByUpdatedAtDesc(owner).stream()
            .map(conversation -> {
                String preview = messages.findFirstByConversationIdOrderByCreatedAtDesc(conversation.getId())
                    .map(ChatMessage::getContent).orElse("");
                return new ConversationView(conversation.getId(), conversation.getCollegeId(),
                    CollegeCatalog.get(conversation.getCollegeId()).name(), conversation.getTitle(),
                    preview, conversation.getCreatedAt(), conversation.getUpdatedAt());
            })
            .toList();
    }

    public List<ChatMessageView> conversationMessages(String studentId, Long conversationId) {
        String owner = validateStudentId(studentId);
        ChatConversation conversation = conversations.findByIdAndStudentId(conversationId, owner)
            .orElseThrow(() -> new IllegalArgumentException("That chat could not be found in this student profile."));
        return messages.findByConversationIdOrderByCreatedAtAsc(conversation.getId()).stream()
            .map(message -> new ChatMessageView(message.getId(), message.getRole(), message.getMode(), message.getContent(),
                readCitations(message.getCitationsJson()), message.getCreatedAt()))
            .toList();
    }

    @Transactional
    public void deleteConversation(String studentId, Long conversationId) {
        String owner = validateStudentId(studentId);
        ChatConversation conversation = conversations.findByIdAndStudentId(conversationId, owner)
            .orElseThrow(() -> new IllegalArgumentException("That chat could not be found in this student profile."));
        messages.deleteByConversationId(conversation.getId());
        enquiries.deleteByConversationIdAndStudentId(conversation.getId(), owner);
        conversations.delete(conversation);
    }

    @Transactional
    public ChatResponse ask(String studentId, Long collegeId, String question, Long conversationId) {
        String owner = validateStudentId(studentId);
        CollegeCatalog.get(collegeId);
        if (question == null || question.isBlank())
            throw new IllegalArgumentException("Enter a question first.");
        if (question.length() > 2000)
            throw new IllegalArgumentException("Questions must be 2,000 characters or fewer.");

        ChatService.Answer answer = chat.answer(collegeId, question);
        ChatConversation conversation;
        if (conversationId == null) {
            conversation = conversations.save(new ChatConversation(owner, collegeId, title(question)));
        } else {
            conversation = conversations.findByIdAndStudentIdAndCollegeId(conversationId, owner, collegeId)
                .orElseThrow(() -> new IllegalArgumentException(
                    "That chat is not available for this student profile and selected college."));
        }

        messages.save(new ChatMessage(conversation.getId(), "user", null, question, "[]"));
        messages.save(new ChatMessage(conversation.getId(), "assistant", answer.mode(), answer.answer(),
            writeCitations(answer.citations())));
        enquiries.save(new StudentEnquiry(owner, collegeId, conversation.getId(), question, answer.answer()));
        conversation.touch();
        conversations.save(conversation);
        return new ChatResponse(conversation.getId(), answer.answer(), answer.citations(), answer.mode());
    }

    private String validateStudentId(String studentId) {
        try {
            if (studentId == null || !studentId.matches(
                "(?i)[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}"))
                throw new IllegalArgumentException();
            return UUID.fromString(studentId).toString();
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Student profile is invalid. Refresh the page and try again.");
        }
    }

    private String title(String question) {
        String normalized = question.replaceAll("\\s+", " ").trim();
        return normalized.length() <= 120 ? normalized : normalized.substring(0, 117) + "...";
    }

    private String writeCitations(List<ChatService.Citation> citations) {
        try {
            return objectMapper.writeValueAsString(citations);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Could not save the answer sources.", ex);
        }
    }

    private List<ChatService.Citation> readCitations(String citationsJson) {
        if (citationsJson == null || citationsJson.isBlank()) return List.of();
        try {
            return objectMapper.readValue(citationsJson, CITATION_LIST);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Could not load the saved answer sources.", ex);
        }
    }

    public record SavedCollegeView(Long id, Long collegeId, String name, LocalDateTime savedAt) {}
    public record EnquiryView(Long id, Long collegeId, String collegeName, String question,
                              String answer, Long conversationId, LocalDateTime createdAt,
                              EnquiryStatus status, String staffReply) {}
    public record ConversationView(Long id, Long collegeId, String collegeName, String title,
                                   String preview, LocalDateTime createdAt, LocalDateTime updatedAt) {}
    public record ChatMessageView(Long id, String role, String mode, String content, List<ChatService.Citation> citations,
                                  LocalDateTime createdAt) {}
    public record ChatResponse(Long conversationId, String answer, List<ChatService.Citation> citations, String mode) {}
}
