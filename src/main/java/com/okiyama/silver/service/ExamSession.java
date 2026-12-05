package com.okiyama.silver.service;

import java.time.Duration;
import java.time.Instant;

public record ExamSession(String id, Instant startedAt, Duration timeLimit) {

    public boolean isExpired(Instant now) {
        if (timeLimit == null) return false;
        return now.isAfter(startedAt.plus(timeLimit));
    }

    public Duration remaining(Instant now) {
        if (timeLimit == null) return null;
        Duration left = Duration.between(now, startedAt.plus(timeLimit));
        return left.isNegative() ? Duration.ZERO : left;
    }
}
