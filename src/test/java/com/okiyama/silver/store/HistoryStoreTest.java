package com.okiyama.silver.store;

import com.okiyama.silver.model.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class HistoryStoreTest {

    @TempDir Path tmp;
    HistoryStore store;
    Database db;

    @BeforeEach
    void setup() {
        db = new Database(tmp.resolve("test.db"));
        db.initSchema();
        store = new HistoryStore(db);
    }

    @Test
    void createsAndRetrievesSession() {
        String id = store.createSession(ExamVersion.SE_21, ExamMode.MOCK,
            List.of(), 5400, 50, Instant.parse("2026-12-05T10:00:00Z"));
        assertNotNull(id);

        HistoryStore.SessionRow row = store.findSession(id).orElseThrow();
        assertEquals(ExamVersion.SE_21, row.version());
        assertEquals(ExamMode.MOCK, row.mode());
        assertEquals(50, row.totalQuestions());
        assertNull(row.finishedAt());
    }

    @Test
    void savesAttemptAndFlagsSessionDone() {
        String id = store.createSession(ExamVersion.SE_21, ExamMode.CHAPTER,
            List.of(Chapter.BASIC_SYNTAX), null, 2, Instant.parse("2026-12-05T10:00:00Z"));
        store.saveSessionQuestions(id, List.of("q1", "q2"));

        store.saveAttempt(id, new Attempt("q1", List.of(0), true, Instant.now()));
        store.saveAttempt(id, new Attempt("q2", List.of(1), false, Instant.now()));
        store.finishSession(id, Instant.parse("2026-12-05T10:30:00Z"), 1);

        HistoryStore.SessionRow row = store.findSession(id).orElseThrow();
        assertEquals(1, row.correctCount());
        assertNotNull(row.finishedAt());

        List<Attempt> attempts = store.attemptsFor(id);
        assertEquals(2, attempts.size());
    }

    @Test
    void returnsRecentFinishedSessions() {
        for (int i = 0; i < 3; i++) {
            String id = store.createSession(ExamVersion.SE_21, ExamMode.MOCK,
                List.of(), null, 50, Instant.parse("2026-12-05T10:00:00Z").plusSeconds(i));
            store.finishSession(id, Instant.parse("2026-12-05T11:00:00Z").plusSeconds(i), 40);
        }
        List<HistoryStore.SessionRow> recent = store.recentFinishedSessions(10);
        assertEquals(3, recent.size());
    }
}
