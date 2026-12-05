package com.okiyama.silver.model;

import java.util.List;
import java.util.Set;

public record Question(
    String id,
    Chapter chapter,
    Set<ExamVersion> versions,
    String difficulty,
    QuestionType type,
    String stem,
    String code,
    List<Choice> choices,
    List<Integer> answer,
    String explanation,
    List<Source> sources
) {
    public enum QuestionType { SINGLE, MULTIPLE }

    public record Source(String label, String url) {}
}
