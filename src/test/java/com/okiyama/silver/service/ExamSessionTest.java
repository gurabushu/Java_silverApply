package com.okiyama.silver.service;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

class ExamSessionTest {

    private static final Instant START = Instant.parse("2026-12-05T10:00:00Z");

    @Test
    void noLimitNeverExpires() {
        ExamSession s = new ExamSession("s1", START, null);
        assertFalse(s.isExpired(START.plus(Duration.ofDays(1))));
        assertNull(s.remaining(START.plus(Duration.ofMinutes(10))));
    }

    @Test
    void notExpiredWithinWindow() {
        ExamSession s = new ExamSession("s1", START, Duration.ofMinutes(90));
        assertFalse(s.isExpired(START.plus(Duration.ofMinutes(89))));
    }

    @Test
    void expiredAtOrAfterLimit() {
        ExamSession s = new ExamSession("s1", START, Duration.ofMinutes(90));
        assertTrue(s.isExpired(START.plus(Duration.ofMinutes(90)).plusSeconds(1)));
    }

    @Test
    void remainingCountsDown() {
        ExamSession s = new ExamSession("s1", START, Duration.ofMinutes(90));
        assertEquals(Duration.ofMinutes(60), s.remaining(START.plus(Duration.ofMinutes(30))));
    }

    @Test
    void remainingIsZeroWhenExpired() {
        ExamSession s = new ExamSession("s1", START, Duration.ofMinutes(90));
        assertEquals(Duration.ZERO, s.remaining(START.plus(Duration.ofMinutes(100))));
    }
}
