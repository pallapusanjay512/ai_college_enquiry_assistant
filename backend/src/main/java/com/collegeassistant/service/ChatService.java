package com.collegeassistant.service;

import com.collegeassistant.model.*;
import com.collegeassistant.repo.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Service
public class ChatService {
    private static final Set<String> IGNORED_TERMS = Set.of(
        "the", "and", "for", "with", "what", "when", "where", "which", "who", "how",
        "does", "can", "could", "would", "should", "tell", "show", "give", "find",
        "about", "from", "college", "please", "this", "that", "are", "is", "was",
        "were", "have", "has", "had", "you", "your", "me", "into", "their", "they");

    private final DocumentChunkRepository chunks;
    private final CollegeDocumentRepository documents;
    private final RestClient rest = RestClient.create();

    @Value("${app.llm.api-url:}") private String apiUrl;
    @Value("${app.llm.api-key:}") private String apiKey;
    @Value("${app.llm.model:gpt-4o-mini}") private String model;

    public ChatService(DocumentChunkRepository chunks, CollegeDocumentRepository documents) {
        this.chunks = chunks;
        this.documents = documents;
    }

    public Answer answer(Long collegeId, String question) {
        if (question == null || question.isBlank()) throw new IllegalArgumentException("Enter a question first.");
        if (question.length() > 2000) throw new IllegalArgumentException("Questions must be 2,000 characters or fewer.");

        List<String> terms = Arrays.stream(question.toLowerCase(Locale.ROOT).split("[^a-z0-9]+"))
            .filter(term -> term.length() > 2 && !IGNORED_TERMS.contains(term))
            .distinct().toList();
        if (terms.isEmpty()) return insufficientEvidence();

        Set<String> seenChunks = new HashSet<>();
        List<ScoredChunk> matches = chunks.findByCollegeId(collegeId).stream()
            .map(chunk -> new ScoredChunk(chunk, score(chunk.getContent(), terms)))
            .filter(match -> match.score() > 0)
            .filter(match -> seenChunks.add(match.chunk().getDocumentId() + ":" +
                match.chunk().getPageNumber() + ":" + match.chunk().getContent()))
            .sorted(Comparator.comparingInt(ScoredChunk::score).reversed())
            .limit(3).toList();
        if (matches.isEmpty()) return insufficientEvidence();

        Map<Long, CollegeDocument> docMap = documents.findByCollegeIdOrderByUploadedAtDesc(collegeId)
            .stream().collect(Collectors.toMap(CollegeDocument::getId, document -> document));
        WebsiteAnswer websiteAnswer = findWebsiteAnswer(question, matches);
        List<Citation> citations = (websiteAnswer == null
            ? matches.stream().map(ScoredChunk::chunk).toList()
            : List.of(websiteAnswer.chunk()))
            .stream().map(chunk -> {
                CollegeDocument document = docMap.get(chunk.getDocumentId());
                String excerpt = websiteAnswer != null && chunk == websiteAnswer.chunk()
                    ? websiteAnswer.excerpt()
                    : relevantExcerpt(chunk.getContent(), terms);
                return new Citation(document == null ? "College document" : document.getTitle(),
                    chunk.getPageNumber(), excerpt);
            }).toList();

        String evidence = citations.stream()
            .map(citation -> "Source: " + citation.documentTitle() + ", page " + citation.pageNumber() +
                "\n" + citation.excerpt())
            .collect(Collectors.joining("\n\n"));
        String answer = configuredLlm()
            ? askLlm(question, evidence)
            : websiteAnswer != null
                ? websiteAnswer.answer()
                : formatEvidence(question, citations);

        return new Answer(answer, citations, configuredLlm() ? "llm-with-retrieved-evidence" : "evidence-only");
    }

    private Answer insufficientEvidence() {
        return new Answer(
            "I couldn’t find this in the selected college’s uploaded documents. Try asking with the course or topic name, or check with the college office for the latest information.",
            List.of(), "insufficient-evidence");
    }

    private int score(String content, List<String> terms) {
        String normalized = content.toLowerCase(Locale.ROOT);
        int score = 0;
        for (String term : terms) {
            Matcher matcher = Pattern.compile("(?<![a-z0-9])" + Pattern.quote(term) + "(?![a-z0-9])")
                .matcher(normalized);
            while (matcher.find()) score++;
        }
        return score;
    }

    private String relevantExcerpt(String content, List<String> terms) {
        String normalized = content.replaceAll("\\s+", " ").trim();
        List<String> sentences = Arrays.stream(normalized.split("(?<=[.!?])\\s+"))
            .map(String::trim).filter(sentence -> !sentence.isBlank()).toList();
        if (sentences.size() < 2) return truncate(normalized, 600);

        List<String> relevant = sentences.stream()
            .sorted(Comparator.comparingInt((String sentence) -> score(sentence, terms)).reversed())
            .filter(sentence -> score(sentence, terms) > 0)
            .limit(3).toList();
        if (relevant.isEmpty()) return truncate(normalized, 600);
        return truncate(String.join(" ", relevant), 600);
    }

    private String truncate(String value, int maxLength) {
        if (value.length() <= maxLength) return value;
        int end = value.lastIndexOf(' ', maxLength - 1);
        return value.substring(0, end > 0 ? end : maxLength) + "…";
    }

    private String formatEvidence(String question, List<Citation> citations) {
        String normalizedQuestion = question.toLowerCase(Locale.ROOT);
        boolean asksAboutFees = normalizedQuestion.matches(".*\\b(fee|fees|tuition|cost|costs|deposit|deposits)\\b.*");
        if (asksAboutFees) {
            boolean includesAmount = citations.stream().anyMatch(citation ->
                citation.excerpt().matches("(?is).*\\b(?:INR|rupees?|Rs\\.?|₹)\\s*\\d[\\d,.]*.*") ||
                citation.excerpt().matches("(?is).*\\d[\\d,.]*\\s*(?:INR|rupees?).*"));
            if (!includesAmount) {
                return "The uploaded documents mention fee-related information, but I couldn’t find a specific amount. " +
                    "Ask the college office for the current tuition, deposits, hostel fees, and other charges. " +
                    "The related passages are shown in the cited pages below.";
            }
        }
        return "I found related information in the uploaded college documents. Review the cited passages below for the exact wording. " +
            "If you mean a particular course or intake year, include it in your question so I can narrow the search.";
    }

    private WebsiteAnswer findWebsiteAnswer(String question, List<ScoredChunk> matches) {
        if (!question.toLowerCase(Locale.ROOT).matches(".*\\b(website|websites|url|urls|link|links)\\b.*"))
            return null;

        Set<String> ignored = new HashSet<>(IGNORED_TERMS);
        ignored.addAll(Set.of("official", "website", "websites", "url", "urls", "link", "links",
            "listed", "institution"));
        List<String> targetTerms = Arrays.stream(question.toLowerCase(Locale.ROOT).split("[^a-z0-9]+"))
            .filter(term -> term.length() > 2 && !ignored.contains(term)).toList();
        if (targetTerms.isEmpty()) return null;

        String targetPattern = targetTerms.stream().map(Pattern::quote)
            .collect(Collectors.joining("[^a-z0-9]+"));
        Pattern target = Pattern.compile(targetPattern, Pattern.CASE_INSENSITIVE);
        Pattern url = Pattern.compile("https?://\\S+", Pattern.CASE_INSENSITIVE);
        for (ScoredChunk match : matches) {
            String content = match.chunk().getContent();
            Matcher targetMatch = target.matcher(content);
            while (targetMatch.find()) {
                Matcher urlMatch = url.matcher(content);
                urlMatch.region(targetMatch.end(), Math.min(content.length(), targetMatch.end() + 180));
                if (urlMatch.find()) {
                    String address = urlMatch.group().replaceAll("[.,;:)]+$", "");
                    String excerpt = targetMatch.group() + " " + address;
                    return new WebsiteAnswer(match.chunk(), excerpt,
                        "The website listed for " + targetMatch.group() + " is " + address + ".");
                }
            }
        }
        return null;
    }

    private boolean configuredLlm() {
        return apiUrl != null && !apiUrl.isBlank() && apiKey != null && !apiKey.isBlank();
    }

    private String askLlm(String question, String evidence) {
        try {
            Map<String, Object> body = Map.of("model", model, "temperature", 0.1,
                "messages", List.of(
                    Map.of("role", "system", "content",
                        "You are a clear, patient college guidance assistant for students. Answer in plain language. " +
                        "Start with the direct answer, then use short steps or bullets when useful. Explain college terms simply. " +
                        "Use only the supplied college document evidence; never guess or invent dates, fees, eligibility, or promises. " +
                        "If evidence is incomplete or does not answer the question, say exactly what is missing and recommend contacting the college. " +
                        "Keep the answer concise and do not claim information is current unless the document states its date.\n\nEVIDENCE:\n" + evidence),
                    Map.of("role", "user", "content", question)));
            Map<?, ?> response = rest.post().uri(apiUrl)
                .header("Authorization", "Bearer " + apiKey)
                .contentType(MediaType.APPLICATION_JSON).body(body).retrieve().body(Map.class);
            Object choicesValue = response == null ? null : response.get("choices");
            if (!(choicesValue instanceof List<?> choices) || choices.isEmpty() ||
                !(choices.get(0) instanceof Map<?, ?> choice) ||
                !(choice.get("message") instanceof Map<?, ?> message) ||
                !(message.get("content") instanceof String content) || content.isBlank()) {
                throw new AiProviderException("The AI answering service returned an empty response. Please try again.");
            }
            return content.trim();
        } catch (RestClientException ex) {
            throw new AiProviderException("The AI answering service is unavailable. Please try again shortly.", ex);
        }
    }

    private record ScoredChunk(DocumentChunk chunk, int score) {}
    private record WebsiteAnswer(DocumentChunk chunk, String excerpt, String answer) {}
    public record Citation(String documentTitle, Integer pageNumber, String excerpt) {}
    public record Answer(String answer, List<Citation> citations, String mode) {}
}
