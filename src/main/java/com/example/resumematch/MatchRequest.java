package com.example.resumematch;

/** The two pieces of text sent from the browser. */
public record MatchRequest(String resumeText, String jobText) {
}
