package com.example.resumematch;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class JobSectionsTest {

    @Test
    void headingSwitchesToNiceToHaveUntilNextRequiredHeading() {
        JobSections s = JobSections.of("""
                Requirements
                - Java
                Nice to have
                - Docker
                - AWS
                Responsibilities
                - Write SQL
                """);
        assertThat(s.required()).contains("Java", "SQL").doesNotContain("Docker", "AWS");
        assertThat(s.optional()).contains("Docker", "AWS");
    }

    @Test
    void preferredQualificationsIsOptional() {
        JobSections s = JobSections.of("Preferred qualifications:\nKafka");
        assertThat(s.optional()).contains("Kafka");
    }

    @Test
    void inlinePlusOnlyAffectsItsOwnSentence() {
        JobSections s = JobSections.of("Java and SQL. Docker is a plus. Git daily.");
        assertThat(s.optional()).contains("Docker").doesNotContain("Java", "Git");
        assertThat(s.required()).contains("Java", "Git");
    }

    @Test
    void noHeadingsMeansAllRequired() {
        JobSections s = JobSections.of("Java, Spring Boot, SQL");
        assertThat(s.optional()).isEmpty();
    }
}
