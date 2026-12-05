package com.okiyama.silver.store;

import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ReviewStoreTest {

    @TempDir Path tmp;
    ReviewStore store;

    @BeforeEach
    void setup() {
        Database db = new Database(tmp.resolve("rev.db"));
        db.initSchema();
        store = new ReviewStore(db);
    }

    @Test
    void firstUpsertInserts() {
        Instant t = Instant.parse("2026-12-05T10:00:00Z");
        store.upsert("q1", t);
        ReviewStore.Mark m = store.findByQuestionId("q1").orElseThrow();
        assertEquals(1, m.wrongCount());
        assertEquals(t, m.lastWrongAt());
        assertEquals(t, m.firstMarkedAt());
    }

    @Test
    void repeatedUpsertIncrementsWrongCount() {
        Instant t1 = Instant.parse("2026-12-05T10:00:00Z");
        Instant t2 = Instant.parse("2026-12-10T10:00:00Z");
        store.upsert("q1", t1);
        store.upsert("q1", t2);

        ReviewStore.Mark m = store.findByQuestionId("q1").orElseThrow();
        assertEquals(2, m.wrongCount());
        assertEquals(t2, m.lastWrongAt());
        assertEquals(t1, m.firstMarkedAt());
    }

    @Test
    void listReturnsAll() {
        Instant t = Instant.parse("2026-12-05T10:00:00Z");
        store.upsert("q1", t);
        store.upsert("q2", t);
        List<ReviewStore.Mark> list = store.listAll();
        assertEquals(2, list.size());
    }

    @Test
    void unmarkDeletes() {
        store.upsert("q1", Instant.now());
        store.unmark("q1");
        assertTrue(store.findByQuestionId("q1").isEmpty());
    }

    @Test
    void countsCorrectly() {
        store.upsert("q1", Instant.now());
        store.upsert("q2", Instant.now());
        store.upsert("q1", Instant.now());
        assertEquals(2, store.count());
    }
}
