package com.example.resumematch;

import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;

import static org.assertj.core.api.Assertions.assertThat;

class SkillMatcherTest {

    private final SkillMatcher matcher = new SkillMatcher(new SkillCatalog(new ClassPathResource("skills.txt")));

    @Test
    void javaDoesNotMatchJavaScript() {
        MatchResult r = matcher.match("I write JavaScript every day.", "We need Java developers.");
        assertThat(r.skillsMissing()).contains("Java");
        assertThat(r.skillsInBoth()).doesNotContain("Java");
        assertThat(r.skillsExtra()).containsExactly("JavaScript");
    }

    @Test
    void gitDoesNotMatchInsideOtherWords() {
        MatchResult r = matcher.match("Digital marketing intern", "Experience with Git required");
        assertThat(r.skillsMissing()).containsExactly("Git");
        assertThat(r.skillsInBoth()).isEmpty();
    }

    @Test
    void aliasesCountAsTheSameSkill() {
        MatchResult r = matcher.match(
                "Built services in NodeJS and deployed on k8s with Postgres.",
                "Node.js, Kubernetes, PostgreSQL");
        assertThat(r.skillsInBoth()).containsExactly("Node.js", "PostgreSQL", "Kubernetes");
        assertThat(r.matchPercent()).isEqualTo(100);
    }

    @Test
    void symbolsInSkillNamesMatch() {
        MatchResult r = matcher.match("C++, C# and .NET", "Looking for C++ and C# devs.");
        assertThat(r.skillsInBoth()).containsExactly("C++", "C#");
        assertThat(r.skillsExtra()).containsExactly(".NET");
    }

    @Test
    void jsInsideNodeJsIsNotJavaScript() {
        MatchResult r = matcher.match("Node.js developer", "Strong JavaScript skills");
        // "js" inside "Node.js" isn't read as JavaScript; Node.js covers it instead.
        assertThat(r.coveredBy()).containsEntry("JavaScript", "Node.js");
    }

    @Test
    void hyphensAndSpacesAreInterchangeable() {
        MatchResult r = matcher.match("machine-learning projects", "Machine Learning");
        assertThat(r.skillsInBoth()).containsExactly("Machine Learning");
    }

    @Test
    void everydayWordsAreNotSkills() {
        MatchResult r = matcher.match(
                "Spring 2025 semester. I go to the gym; the rest of my time I express ideas.",
                "Python");
        assertThat(r.skillsExtra()).isEmpty();
    }

    @Test
    void percentIsShareOfJobSkillsCovered() {
        MatchResult r = matcher.match("Java, SQL, Docker", "Java, SQL, Docker, Kubernetes");
        assertThat(r.matchPercent()).isEqualTo(75);
    }

    @Test
    void jobWithNoKnownSkillsScoresZero() {
        assertThat(matcher.match("Java", "Friendly team, free snacks").matchPercent()).isZero();
    }

    @Test
    void relatedSkillsCount() {
        MatchResult r = matcher.match("Built APIs with Django on PostgreSQL", "Python and SQL required");
        assertThat(r.skillsInBoth()).containsExactly("Python", "SQL");
        assertThat(r.coveredBy()).containsEntry("SQL", "PostgreSQL").containsEntry("Python", "Django");
        assertThat(r.matchPercent()).isEqualTo(100);
    }

    @Test
    void relatedSkillsFollowChains() {
        MatchResult r = matcher.match("Express.js services", "JavaScript");
        assertThat(r.coveredBy()).containsEntry("JavaScript", "Express.js");
    }

    @Test
    void relatedSkillsDontCountAsExtras() {
        MatchResult r = matcher.match("PostgreSQL", "Java");
        assertThat(r.skillsExtra()).containsExactly("PostgreSQL");
    }

    @Test
    void niceToHaveSkillsWeighHalf() {
        MatchResult r = matcher.match("Java", """
                Requirements: Java
                Nice to have: Docker
                """);
        assertThat(r.niceToHave()).containsExactly("Docker");
        assertThat(r.required()).isEqualTo(new MatchResult.Tally(1, 1));
        assertThat(r.optional()).isEqualTo(new MatchResult.Tally(0, 1));
        // 1 required of 1, plus 0 of a half-weight optional: 1 / 1.5
        assertThat(r.matchPercent()).isEqualTo(67);
    }

    @Test
    void skillRequiredAnywhereIsRequired() {
        MatchResult r = matcher.match("", """
                Must have: Docker
                Preferred: Docker, AWS
                """);
        assertThat(r.niceToHave()).containsExactly("AWS");
    }
}
