package com.collegeassistant.service;

import com.collegeassistant.model.EnquiryStatus;
import com.collegeassistant.model.StudentEnquiry;
import com.collegeassistant.repo.StudentEnquiryRepository;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AdminEnquiryServiceTest {
    @Test
    void savesAStaffResponseAndStatusForTheConfiguredCollege() {
        StudentEnquiryRepository repository = mock(StudentEnquiryRepository.class);
        StudentEnquiry enquiry = new StudentEnquiry(
            "d2719d31-68e9-4c0a-a06c-a74ae56e31c2", 2L,
            "A Student", "student@example.test", "1234567890", "Computer Science",
            "When do applications open?"
        );
        when(repository.findByIdAndCollegeIdAndStudentNameIsNotNull(7L, 2L))
            .thenReturn(Optional.of(enquiry));
        when(repository.save(enquiry)).thenReturn(enquiry);
        AdminEnquiryService service = new AdminEnquiryService(repository, 2L);

        service.update(7L, EnquiryStatus.RESPONDED, "Applications open in June.");

        assertEquals(EnquiryStatus.RESPONDED, enquiry.getStatus());
        assertEquals("Applications open in June.", enquiry.getStaffReply());
        verify(repository).findByIdAndCollegeIdAndStudentNameIsNotNull(7L, 2L);
    }

    @Test
    void doesNotAllowAnAdminToReadOrUpdateAnotherCollegeEnquiry() {
        StudentEnquiryRepository repository = mock(StudentEnquiryRepository.class);
        when(repository.findByIdAndCollegeIdAndStudentNameIsNotNull(7L, 2L))
            .thenReturn(Optional.empty());
        AdminEnquiryService service = new AdminEnquiryService(repository, 2L);

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
            () -> service.update(7L, EnquiryStatus.IN_PROGRESS, null));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
    }

    @Test
    void requiresAReplyBeforeMarkingAnEnquiryResponded() {
        StudentEnquiryRepository repository = mock(StudentEnquiryRepository.class);
        AdminEnquiryService service = new AdminEnquiryService(repository, 1L);

        assertThrows(IllegalArgumentException.class,
            () -> service.update(7L, EnquiryStatus.RESPONDED, "  "));
    }

    @Test
    void doesNotSaveAStudentReplyWhileEnquiryIsStillOpen() {
        StudentEnquiryRepository repository = mock(StudentEnquiryRepository.class);
        AdminEnquiryService service = new AdminEnquiryService(repository, 1L);

        assertThrows(IllegalArgumentException.class,
            () -> service.update(7L, EnquiryStatus.IN_PROGRESS, "A premature response"));
    }
}
