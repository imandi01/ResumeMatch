package com.example.resumematch;

import java.util.List;

public class MatchResult {
    private int matchPercent;
    private List<String> skillsInBoth;
    private List<String> skillsMissing;
    private List<String> skillsExtra;

    public MatchResult(int matchPercent,
                       List<String> skillsInBoth,
                       List<String> skillsMissing,
                       List<String> skillsExtra) {
        this.matchPercent = matchPercent;
        this.skillsInBoth = skillsInBoth;
        this.skillsMissing = skillsMissing;
        this.skillsExtra = skillsExtra;
    }

    public int getMatchPercent() {
        return matchPercent;
    }

    public List<String> getSkillsInBoth() {
        return skillsInBoth;
    }

    public List<String> getSkillsMissing() {
        return skillsMissing;
    }

    public List<String> getSkillsExtra() {
        return skillsExtra;
    }
}
