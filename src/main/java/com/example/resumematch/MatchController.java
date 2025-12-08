package com.example.resumematch;

import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api")
@CrossOrigin // allow JS from localhost
public class MatchController {

    // Simple fixed skills list (you can add more)
    private static final List<String> SKILLS = Arrays.asList(
            "java", "python", "javascript", "html", "css",
            "spring", "react", "sql", "git", "docker"
    );

    @PostMapping("/match")
    public MatchResult matchSkills(@RequestBody MatchRequest request) {
        String resume = Optional.ofNullable(request.getResumeText()).orElse("").toLowerCase();
        String job = Optional.ofNullable(request.getJobText()).orElse("").toLowerCase();

        // Skills present in resume
        Set<String> resumeSkills = SKILLS.stream()
                .filter(resume::contains)
                .collect(Collectors.toCollection(LinkedHashSet::new));

        // Skills present in job description
        Set<String> jobSkills = SKILLS.stream()
                .filter(job::contains)
                .collect(Collectors.toCollection(LinkedHashSet::new));

        // Intersection
        Set<String> inBoth = new LinkedHashSet<>(resumeSkills);
        inBoth.retainAll(jobSkills);

        // Missing: in job but not in resume
        Set<String> missing = new LinkedHashSet<>(jobSkills);
        missing.removeAll(resumeSkills);

        // Extra: in resume but not in job
        Set<String> extra = new LinkedHashSet<>(resumeSkills);
        extra.removeAll(jobSkills);

        int matchPercent = 0;
        if (!jobSkills.isEmpty()) {
            matchPercent = (int) Math.round(
                    (inBoth.size() * 100.0) / jobSkills.size()
            );
        }

        return new MatchResult(
                matchPercent,
                new ArrayList<>(inBoth),
                new ArrayList<>(missing),
                new ArrayList<>(extra)
        );
    }
}
