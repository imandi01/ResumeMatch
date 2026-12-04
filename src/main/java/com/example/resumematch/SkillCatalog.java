package com.example.resumematch;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * The list of skills the matcher looks for, read from a text file
 * (by default {@code classpath:skills.txt}; set {@code resumematch.skills-file} to use another).
 */
@Component
public class SkillCatalog {

    private final List<Skill> skills;

    public SkillCatalog(@Value("${resumematch.skills-file:classpath:skills.txt}") Resource file) {
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8))) {
            this.skills = parse(reader.lines().toList());
        } catch (IOException e) {
            throw new UncheckedIOException("Could not read skills file " + file, e);
        }
    }

    /**
     * Parses lines of the form {@code Name: alias, alias => Covered, Skills}.
     * Aliases and the {@code =>} part are optional. Blank lines and # comments are skipped.
     *
     * @throws IllegalArgumentException if a {@code =>} names a skill that isn't in the list
     */
    static List<Skill> parse(List<String> lines) {
        List<Skill> result = new ArrayList<>();
        for (String raw : lines) {
            String line = raw.strip();
            if (line.isEmpty() || line.startsWith("#")) {
                continue;
            }
            List<String> implies = List.of();
            int arrow = line.indexOf("=>");
            if (arrow >= 0) {
                implies = splitList(line.substring(arrow + 2));
                line = line.substring(0, arrow).strip();
            }
            int colon = line.indexOf(':');
            String name = (colon < 0 ? line : line.substring(0, colon)).strip();
            List<String> aliases = colon < 0 ? List.of() : splitList(line.substring(colon + 1));
            result.add(Skill.of(name, aliases, implies));
        }

        Set<String> names = result.stream().map(Skill::name).collect(Collectors.toSet());
        for (Skill skill : result) {
            for (String covered : skill.implies()) {
                if (!names.contains(covered)) {
                    throw new IllegalArgumentException(
                            "Skill \"" + skill.name() + "\" covers unknown skill \"" + covered + "\"");
                }
            }
        }
        return List.copyOf(result);
    }

    private static List<String> splitList(String text) {
        return Arrays.stream(text.split(","))
                .map(String::strip)
                .filter(s -> !s.isEmpty())
                .toList();
    }

    public List<Skill> skills() {
        return skills;
    }

    public List<String> names() {
        return skills.stream().map(Skill::name).toList();
    }
}
