package com.example.resumematch;

import java.util.regex.Pattern;

/**
 * Splits a job description into the part listing required skills and the part listing
 * nice-to-have skills.
 *
 * <p>The text is read one line or sentence at a time. A line or sentence that <em>starts</em>
 * with a heading such as "Nice to have", "Preferred qualifications" or "Bonus" switches to the
 * nice-to-have part, and one starting with "Requirements", "Required" or "Must have" switches back.
 * A sentence that only mentions "is a plus" or "preferred" somewhere is nice-to-have on its own,
 * without switching what follows.
 *
 * @param required text where skills count as required
 * @param optional text where skills count as nice to have
 */
public record JobSections(String required, String optional) {

    private static final String OPTIONAL_WORDS =
            "nice[\\s-]to[\\s-]haves?|good[\\s-]to[\\s-]haves?|preferred|bonus(?:\\s+points)?|pluses"
                    + "|desired|desirable|a\\s+plus|optional|extra\\s+credit";
    private static final String REQUIRED_WORDS =
            "requirements?|required|must[\\s-]haves?|minimum\\s+qualifications|basic\\s+qualifications"
                    + "|qualifications|what\\s+you(?:'|’)?ll\\s+need|you\\s+have|responsibilities";

    // Optional words are checked first, so "Preferred qualifications" is optional.
    private static final Pattern OPTIONAL_HEADING =
            Pattern.compile("^[\\s\\p{Punct}•·–—]*(?:" + OPTIONAL_WORDS + ")\\b", Pattern.CASE_INSENSITIVE);
    private static final Pattern REQUIRED_HEADING =
            Pattern.compile("^[\\s\\p{Punct}•·–—]*(?:" + REQUIRED_WORDS + ")\\b", Pattern.CASE_INSENSITIVE);
    private static final Pattern OPTIONAL_ANYWHERE =
            Pattern.compile("\\b(?:" + OPTIONAL_WORDS + ")\\b", Pattern.CASE_INSENSITIVE);

    /** Lines, and sentences within lines (a period, semicolon, ! or ? followed by a space). */
    private static final Pattern SEGMENT_BREAK = Pattern.compile("\\R|(?<=[.;!?])\\s+");

    public static JobSections of(String jobText) {
        StringBuilder required = new StringBuilder();
        StringBuilder optional = new StringBuilder();
        boolean inOptionalPart = false;

        for (String segment : SEGMENT_BREAK.split(jobText == null ? "" : jobText)) {
            if (OPTIONAL_HEADING.matcher(segment).find()) {
                inOptionalPart = true;
            } else if (REQUIRED_HEADING.matcher(segment).find()) {
                inOptionalPart = false;
            }
            boolean optionalHere = inOptionalPart || OPTIONAL_ANYWHERE.matcher(segment).find();
            (optionalHere ? optional : required).append(segment).append('\n');
        }
        return new JobSections(required.toString(), optional.toString());
    }
}
