package com.example.resumematch;

import org.springframework.stereotype.Service;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Compares the skills found in a resume with those found in a job description. */
@Service
public class SkillMatcher {

    /** A missing nice-to-have skill costs this much compared with a missing required one. */
    static final double OPTIONAL_WEIGHT = 0.5;

    private final SkillCatalog catalog;

    public SkillMatcher(SkillCatalog catalog) {
        this.catalog = catalog;
    }

    public MatchResult match(String resumeText, String jobText) {
        String resume = resumeText == null ? "" : resumeText;
        JobSections job = JobSections.of(jobText);

        Set<String> namedInResume = new LinkedHashSet<>();
        for (Skill skill : catalog.skills()) {
            if (skill.foundIn(resume)) {
                namedInResume.add(skill.name());
            }
        }
        Map<String, String> coveredBy = coveredSkills(namedInResume);

        List<String> inBoth = new ArrayList<>();
        List<String> missing = new ArrayList<>();
        List<String> extra = new ArrayList<>();
        List<String> niceToHave = new ArrayList<>();
        Map<String, String> usedCoverage = new LinkedHashMap<>();
        int requiredMatched = 0, requiredTotal = 0, optionalMatched = 0, optionalTotal = 0;

        for (Skill skill : catalog.skills()) {
            String name = skill.name();
            boolean required = skill.foundIn(job.required());
            boolean optional = !required && skill.foundIn(job.optional());
            boolean named = namedInResume.contains(name);
            boolean covered = named || coveredBy.containsKey(name);

            if (required || optional) {
                (covered ? inBoth : missing).add(name);
                if (covered && !named) {
                    usedCoverage.put(name, coveredBy.get(name));
                }
                if (optional) {
                    niceToHave.add(name);
                    optionalTotal++;
                    if (covered) optionalMatched++;
                } else {
                    requiredTotal++;
                    if (covered) requiredMatched++;
                }
            } else if (named) {
                extra.add(name);
            }
        }

        double possible = requiredTotal + OPTIONAL_WEIGHT * optionalTotal;
        double earned = requiredMatched + OPTIONAL_WEIGHT * optionalMatched;
        int percent = possible == 0 ? 0 : (int) Math.round(earned * 100 / possible);

        return new MatchResult(percent, inBoth, missing, extra, niceToHave, usedCoverage,
                new MatchResult.Tally(requiredMatched, requiredTotal),
                new MatchResult.Tally(optionalMatched, optionalTotal));
    }

    /**
     * Skills the resume covers without naming them, following "=>" rules transitively
     * (Express.js → Node.js → JavaScript). Maps each to the resume skill that led to it.
     */
    private Map<String, String> coveredSkills(Set<String> namedInResume) {
        Map<String, List<String>> implies = new LinkedHashMap<>();
        for (Skill skill : catalog.skills()) {
            implies.put(skill.name(), skill.implies());
        }
        Map<String, String> coveredBy = new LinkedHashMap<>();
        Deque<String[]> queue = new ArrayDeque<>();   // {skill, original resume skill}
        for (String name : namedInResume) {
            queue.add(new String[]{name, name});
        }
        while (!queue.isEmpty()) {
            String[] next = queue.poll();
            for (String covered : implies.getOrDefault(next[0], List.of())) {
                if (!namedInResume.contains(covered) && !coveredBy.containsKey(covered)) {
                    coveredBy.put(covered, next[1]);
                    queue.add(new String[]{covered, next[1]});
                }
            }
        }
        return coveredBy;
    }
}
