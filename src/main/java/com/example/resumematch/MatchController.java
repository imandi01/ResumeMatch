package com.example.resumematch;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class MatchController {

    /** Longest text accepted for either field, to keep requests reasonable. */
    static final int MAX_LENGTH = 50_000;

    private final SkillMatcher matcher;
    private final SkillCatalog catalog;
    private final TextExtractor extractor;

    public MatchController(SkillMatcher matcher, SkillCatalog catalog, TextExtractor extractor) {
        this.matcher = matcher;
        this.catalog = catalog;
        this.extractor = extractor;
    }

    @PostMapping("/match")
    public MatchResult match(@RequestBody MatchRequest request) {
        String resume = require(request.resumeText(), "resume");
        String job = require(request.jobText(), "job description");
        return matcher.match(resume, job);
    }

    /** Text pulled from an uploaded file, cut to {@link #MAX_LENGTH} if needed. */
    public record ExtractedText(String text, boolean truncated) {
    }

    /** Reads the text out of an uploaded PDF, Word (.docx) or text file. */
    @PostMapping("/extract")
    public ExtractedText extract(@RequestParam("file") MultipartFile file) throws IOException {
        if (file.isEmpty()) {
            throw new InvalidInputException("The file is empty.");
        }
        String text;
        try {
            text = extractor.extract(file.getOriginalFilename(), file.getBytes()).strip();
        } catch (TextExtractor.UnreadableFileException e) {
            throw new InvalidInputException(e.getMessage());
        }
        if (text.isEmpty()) {
            throw new InvalidInputException(
                    "No text found in this file. If it's a scanned image, paste the text instead.");
        }
        boolean truncated = text.length() > MAX_LENGTH;
        return new ExtractedText(truncated ? text.substring(0, MAX_LENGTH) : text, truncated);
    }

    /** The skills the matcher knows about, so the page can show them. */
    @GetMapping("/skills")
    public List<String> skills() {
        return catalog.names();
    }

    @ExceptionHandler(InvalidInputException.class)
    public ResponseEntity<Map<String, String>> handleInvalidInput(InvalidInputException e) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("error", e.getMessage()));
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<Map<String, String>> handleTooLarge(MaxUploadSizeExceededException e) {
        return ResponseEntity.status(HttpStatus.PAYLOAD_TOO_LARGE)
                .body(Map.of("error", "That file is too large (max 5 MB)."));
    }

    private static String require(String text, String field) {
        if (text == null || text.isBlank()) {
            throw new InvalidInputException("Please paste the " + field + ".");
        }
        if (text.length() > MAX_LENGTH) {
            throw new InvalidInputException(
                    "The " + field + " is too long (max " + MAX_LENGTH + " characters).");
        }
        return text;
    }

    static class InvalidInputException extends RuntimeException {
        InvalidInputException(String message) {
            super(message);
        }
    }
}
