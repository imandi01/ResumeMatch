package com.example.resumematch;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import org.springframework.mock.web.MockMultipartFile;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class MatchControllerTest {

    @Autowired
    private MockMvc mvc;

    @Test
    void returnsMatchResult() throws Exception {
        mvc.perform(post("/api/match")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"resumeText\":\"Java and SQL\",\"jobText\":\"Java, SQL, Docker\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.matchPercent").value(67))
                .andExpect(jsonPath("$.skillsInBoth[0]").value("Java"))
                .andExpect(jsonPath("$.skillsMissing[0]").value("Docker"));
    }

    @Test
    void rejectsBlankInput() throws Exception {
        mvc.perform(post("/api/match")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"resumeText\":\"  \",\"jobText\":\"Java\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Please paste the resume."));
    }

    @Test
    void rejectsOversizedInput() throws Exception {
        String huge = "a".repeat(MatchController.MAX_LENGTH + 1);
        mvc.perform(post("/api/match")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"resumeText\":\"Java\",\"jobText\":\"" + huge + "\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void listsKnownSkills() throws Exception {
        mvc.perform(get("/api/skills"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0]").value("Java"));
    }

    @Test
    void extractsTextFromUploadedPdf() throws Exception {
        var file = new MockMultipartFile("file", "resume.pdf", "application/pdf",
                TextExtractorTest.pdf("Java developer"));
        mvc.perform(multipart("/api/extract").file(file))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.text").value("Java developer"))
                .andExpect(jsonPath("$.truncated").value(false));
    }

    @Test
    void rejectsUnsupportedUpload() throws Exception {
        var file = new MockMultipartFile("file", "photo.png", "image/png", new byte[]{1, 2, 3});
        mvc.perform(multipart("/api/extract").file(file))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").exists());
    }

    @Test
    void returnsBreakdownAndCoverage() throws Exception {
        mvc.perform(post("/api/match")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"resumeText\":\"PostgreSQL\",\"jobText\":\"SQL. Nice to have: AWS\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.coveredBy.SQL").value("PostgreSQL"))
                .andExpect(jsonPath("$.niceToHave[0]").value("AWS"))
                .andExpect(jsonPath("$.required.matched").value(1))
                .andExpect(jsonPath("$.optional.total").value(1));
    }
}
