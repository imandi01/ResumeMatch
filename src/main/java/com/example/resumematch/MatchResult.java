package com.example.resumematch;

import java.util.List;
import java.util.Map;

/**
 * What the matcher found.
 *
 * @param matchPercent  weighted share of the job's skills the resume covers (0–100);
 *                      nice-to-have skills count half as much as required ones
 * @param skillsInBoth  skills in the job description that the resume covers
 * @param skillsMissing skills in the job description that the resume doesn't cover
 * @param skillsExtra   skills in the resume that the job description doesn't mention
 * @param niceToHave    job skills that only appear in a "nice to have" / "preferred" part of the job
 * @param coveredBy     for a matched skill the resume doesn't name directly, the resume skill
 *                      that covers it (e.g. "SQL" → "PostgreSQL")
 * @param required      matched / total counts for required skills
 * @param optional      matched / total counts for nice-to-have skills
 */
public record MatchResult(
        int matchPercent,
        List<String> skillsInBoth,
        List<String> skillsMissing,
        List<String> skillsExtra,
        List<String> niceToHave,
        Map<String, String> coveredBy,
        Tally required,
        Tally optional) {

    /** How many of a group of job skills the resume covers. */
    public record Tally(int matched, int total) {
    }
}
