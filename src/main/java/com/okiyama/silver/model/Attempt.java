package com.okiyama.silver.model;

import java.time.Instant;
import java.util.List;

public record Attempt(
    String questionId,
    List<Integer> selected,
    boolean isCorrect,
    Instant answeredAt
) {}
