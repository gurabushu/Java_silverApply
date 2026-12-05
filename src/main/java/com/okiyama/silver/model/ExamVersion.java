package com.okiyama.silver.model;

import java.time.Duration;

public enum ExamVersion {
    SE_21("1Z0-830", Duration.ofMinutes(120), 50, 68),
    SE_17("1Z0-829", Duration.ofMinutes(90), 50, 68);

    private final String examCode;
    private final Duration officialTimeLimit;
    private final int officialQuestionCount;
    private final int passingPercent;

    ExamVersion(String examCode, Duration officialTimeLimit,
                int officialQuestionCount, int passingPercent) {
        this.examCode = examCode;
        this.officialTimeLimit = officialTimeLimit;
        this.officialQuestionCount = officialQuestionCount;
        this.passingPercent = passingPercent;
    }

    public String examCode() { return examCode; }
    public Duration officialTimeLimit() { return officialTimeLimit; }
    public int officialQuestionCount() { return officialQuestionCount; }
    public int passingPercent() { return passingPercent; }
}
