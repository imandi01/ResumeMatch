package com.example.resumematch;

import java.util.List;
import java.util.regex.Pattern;

/**
 * One skill, with the regular expression that finds any of its names in text.
 *
 * @param name    the name shown to the user, e.g. "Node.js"
 * @param pattern matches the name or any alias as a whole word, ignoring case
 * @param implies names of other skills that having this one also covers, e.g. PostgreSQL covers SQL
 */
public record Skill(String name, Pattern pattern, List<String> implies) {

    // A skill name must not sit inside a longer word: "java" must not match
    // "javascript", and "git" must not match "digital".
    private static final String BEFORE = "(?<![\\p{Alnum}+#.])";
    private static final String AFTER = "(?![\\p{Alnum}+#])";

    /** Builds a skill from its display name and any other names it goes by. */
    public static Skill of(String name, List<String> aliases) {
        return of(name, aliases, List.of());
    }

    /** Builds a skill that also covers the named other skills. */
    public static Skill of(String name, List<String> aliases, List<String> implies) {
        StringBuilder alternatives = new StringBuilder(toRegex(name));
        for (String alias : aliases) {
            alternatives.append('|').append(toRegex(alias));
        }
        Pattern pattern = Pattern.compile(
                BEFORE + "(?:" + alternatives + ")" + AFTER,
                Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
        return new Skill(name, pattern, List.copyOf(implies));
    }

    public boolean foundIn(String text) {
        return pattern.matcher(text).find();
    }

    /** Quotes the term literally, but lets a space match any run of spaces or hyphens. */
    private static String toRegex(String term) {
        String[] words = term.trim().split("\\s+");
        StringBuilder regex = new StringBuilder();
        for (int i = 0; i < words.length; i++) {
            if (i > 0) {
                regex.append("[\\s-]+");
            }
            regex.append(Pattern.quote(words[i]));
        }
        return regex.toString();
    }
}
