package com.okiyama.silver.service;

import com.okiyama.silver.model.Attempt;
import com.okiyama.silver.store.Database;
import com.okiyama.silver.store.ReviewStore;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ReviewServiceTest {

    @TempDir Path tmp;
    ReviewStore store;
    ReviewService service;

    @BeforeEach
    void setup() {
        Database db = new Database(tmp.resolve("rev.db"));
        db.initSchema();
        store = new ReviewStore(db);
        service = new ReviewService(store);
    }

    @Test
    void marksAllWrongAttempts() {
        Instant now = Instant.parse("2026-12-05T10:00:00Z");
        List<Attempt> attempts = List.of(
            new Attempt("q1", List.of(0), false, now),
            new Attempt("q2", List.of(1), true, now),
            new Attempt("q3", List.of(), false, now)
        );
        service.applyExamResult(attempts);

        assertTrue(store.findByQuestionId("q1").isPresent());
        assertTrue(store.findByQuestionId("q2").isEmpty());
        assertTrue(store.findByQuestionId("q3").isPresent());
    }

    @Test
    void incrementsExistingMarkWrongCount() {
        Instant t1 = Instant.parse("2026-12-05T10:00:00Z");
        Instant t2 = Instant.parse("2026-12-10T10:00:00Z");
        service.applyExamResult(List.of(new Attempt("q1", List.of(0), false, t1)));
        service.applyExamResult(List.of(new Attempt("q1", List.of(0), false, t2)));

        ReviewStore.Mark m = store.findByQuestionId("q1").orElseThrow();
        assertEquals(2, m.wrongCount());
    }
}
