package com.collegeassistant.service;

import com.collegeassistant.model.CollegeDocument;
import com.collegeassistant.model.DocumentChunk;
import com.collegeassistant.repo.CollegeDocumentRepository;
import com.collegeassistant.repo.DocumentChunkRepository;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import java.io.IOException;
import java.util.*;

@Service
public class PdfIngestionService {
    private final CollegeDocumentRepository documents;
    private final DocumentChunkRepository chunks;

    public PdfIngestionService(CollegeDocumentRepository documents, DocumentChunkRepository chunks) {
        this.documents = documents; this.chunks = chunks;
    }

    public CollegeDocument ingest(Long collegeId, MultipartFile file) throws IOException {
        String filename = file.getOriginalFilename();
        if (file.isEmpty() || filename == null || !filename.toLowerCase(Locale.ROOT).endsWith(".pdf"))
            throw new IllegalArgumentException("Please upload a non-empty PDF file.");
        byte[] bytes = file.getBytes();
        try (PDDocument pdf = Loader.loadPDF(bytes)) {
            CollegeDocument doc = documents.save(new CollegeDocument(collegeId, filename, filename));
            PDFTextStripper stripper = new PDFTextStripper();
            for (int page = 1; page <= pdf.getNumberOfPages(); page++) {
                stripper.setStartPage(page); stripper.setEndPage(page);
                String text = stripper.getText(pdf).replaceAll("\\s+", " ").trim();
                if (text.isBlank()) continue;
                for (String part : split(text, 900)) {
                    chunks.save(new DocumentChunk(collegeId, doc.getId(), page, part));
                }
            }
            return doc;
        }
    }

    private List<String> split(String text, int max) {
        List<String> out = new ArrayList<>();
        for (int i = 0; i < text.length(); i += max) {
            int end = Math.min(text.length(), i + max);
            out.add(text.substring(i, end));
        }
        return out;
    }
}
