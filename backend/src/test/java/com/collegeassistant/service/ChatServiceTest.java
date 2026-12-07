package com.collegeassistant.service;

import com.collegeassistant.model.DocumentChunk;
import com.collegeassistant.repo.CollegeDocumentRepository;
import com.collegeassistant.repo.DocumentChunkRepository;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ChatServiceTest {
    @Test
    void answersWebsiteQuestionWithMatchingUrlAndConciseCitation() {
        DocumentChunkRepository chunks = mock(DocumentChunkRepository.class);
        CollegeDocumentRepository documents = mock(CollegeDocumentRepository.class);
        when(chunks.findByCollegeId(1L)).thenReturn(List.of(new DocumentChunk(
            1L, 10L, 1, "1 IIT Bombay https://www.iitb.ac.in/ 2 IIT Delhi https://home.iitd.ac.in/ 3 IIT Madras https://www.iitm.ac.in/"
        )));
        when(documents.findByCollegeIdOrderByUploadedAtDesc(1L)).thenReturn(List.of());

        ChatService.Answer response = new ChatService(chunks, documents)
            .answer(1L, "Which website is listed for IIT Delhi?");

        assertEquals("The website listed for IIT Delhi is https://home.iitd.ac.in/.", response.answer());
        assertEquals(1, response.citations().size());
        assertEquals("IIT Delhi https://home.iitd.ac.in/", response.citations().get(0).excerpt());
    }

    @Test
    void answersWithOnlyTheRelevantOfficialExcerpt() {
        DocumentChunkRepository chunks = mock(DocumentChunkRepository.class);
        CollegeDocumentRepository documents = mock(CollegeDocumentRepository.class);
        when(chunks.findByCollegeId(1L)).thenReturn(List.of(new DocumentChunk(
            1L, 10L, 4, "Admissions open in June. The annual tuition fee is announced by the college. Hostel applications open in July."
        )));
        when(documents.findByCollegeIdOrderByUploadedAtDesc(1L)).thenReturn(List.of());

        ChatService.Answer response = new ChatService(chunks, documents).answer(1L, "What is the tuition fee?");

        assertEquals("evidence-only", response.mode());
        assertEquals(1, response.citations().size());
        assertEquals(4, response.citations().get(0).pageNumber());
        org.junit.jupiter.api.Assertions.assertTrue(response.answer().contains("couldn’t find a specific amount"));
        org.junit.jupiter.api.Assertions.assertTrue(response.citations().get(0).excerpt().contains("annual tuition fee"));
        org.junit.jupiter.api.Assertions.assertFalse(response.citations().get(0).excerpt().contains("Hostel applications"));
    }

    @Test
    void explainsWhenNoUploadedEvidenceMatches() {
        DocumentChunkRepository chunks = mock(DocumentChunkRepository.class);
        CollegeDocumentRepository documents = mock(CollegeDocumentRepository.class);
        when(chunks.findByCollegeId(1L)).thenReturn(List.of());

        ChatService.Answer response = new ChatService(chunks, documents).answer(1L, "What is the tuition fee?");

        assertEquals("insufficient-evidence", response.mode());
        assertEquals(List.of(), response.citations());
        org.junit.jupiter.api.Assertions.assertTrue(response.answer().contains("couldn’t find this"));
    }
}
