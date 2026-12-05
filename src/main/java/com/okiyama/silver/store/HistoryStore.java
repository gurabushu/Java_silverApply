package com.okiyama.silver.store;

import com.okiyama.silver.model.*;

import java.sql.*;
import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

public class HistoryStore {
    private final Database db;

    public HistoryStore(Database db) {
        this.db = db;
    }

    public record SessionRow(
        String id,
        ExamVersion version,
        ExamMode mode,
        List<Chapter> chapters,
        Integer timeLimitSec,
        Instant startedAt,
        Instant finishedAt,
        int totalQuestions,
        Integer correctCount
    ) {}

    public String createSession(ExamVersion version, ExamMode mode,
                                 List<Chapter> chapters, Integer timeLimitSec,
                                 int totalQuestions, Instant startedAt) {
        String id = UUID.randomUUID().toString();
        String chapCsv = chapters.stream().map(Chapter::slug).collect(Collectors.joining(","));
        try (Connection c = db.connect();
             PreparedStatement ps = c.prepareStatement(
                "INSERT INTO exam_sessions(id, version, mode, chapters, time_limit_sec, started_at, total_questions) VALUES (?, ?, ?, ?, ?, ?, ?)")) {
            ps.setString(1, id);
            ps.setString(2, version.name());
            ps.setString(3, mode.name());
            ps.setString(4, chapCsv);
            if (timeLimitSec == null) ps.setNull(5, Types.INTEGER); else ps.setInt(5, timeLimitSec);
            ps.setString(6, startedAt.toString());
            ps.setInt(7, totalQuestions);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("createSession failed", e);
        }
        return id;
    }

    public void saveSessionQuestions(String sessionId, List<String> questionIds) {
        try (Connection c = db.connect();
             PreparedStatement ps = c.prepareStatement(
                "INSERT INTO session_questions(session_id, position, question_id) VALUES (?, ?, ?)")) {
            for (int i = 0; i < questionIds.size(); i++) {
                ps.setString(1, sessionId);
                ps.setInt(2, i);
                ps.setString(3, questionIds.get(i));
                ps.addBatch();
            }
            ps.executeBatch();
        } catch (SQLException e) {
            throw new IllegalStateException("saveSessionQuestions failed", e);
        }
    }

    public List<String> questionOrderFor(String sessionId) {
        try (Connection c = db.connect();
             PreparedStatement ps = c.prepareStatement(
                "SELECT question_id FROM session_questions WHERE session_id = ? ORDER BY position")) {
            ps.setString(1, sessionId);
            try (ResultSet rs = ps.executeQuery()) {
                List<String> ids = new ArrayList<>();
                while (rs.next()) ids.add(rs.getString(1));
                return ids;
            }
        } catch (SQLException e) {
            throw new IllegalStateException("questionOrderFor failed", e);
        }
    }

    public void saveAttempt(String sessionId, Attempt attempt) {
        String selectedCsv = attempt.selected().stream()
            .map(String::valueOf).collect(Collectors.joining(","));
        try (Connection c = db.connect();
             PreparedStatement ps = c.prepareStatement(
                "INSERT INTO attempts(session_id, question_id, selected, is_correct, answered_at) VALUES (?, ?, ?, ?, ?)")) {
            ps.setString(1, sessionId);
            ps.setString(2, attempt.questionId());
            ps.setString(3, selectedCsv);
            ps.setInt(4, attempt.isCorrect() ? 1 : 0);
            ps.setString(5, attempt.answeredAt().toString());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("saveAttempt failed", e);
        }
    }

    public void finishSession(String sessionId, Instant finishedAt, int correctCount) {
        try (Connection c = db.connect();
             PreparedStatement ps = c.prepareStatement(
                "UPDATE exam_sessions SET finished_at = ?, correct_count = ? WHERE id = ?")) {
            ps.setString(1, finishedAt.toString());
            ps.setInt(2, correctCount);
            ps.setString(3, sessionId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("finishSession failed", e);
        }
    }

    public Optional<SessionRow> findSession(String id) {
        try (Connection c = db.connect();
             PreparedStatement ps = c.prepareStatement("SELECT * FROM exam_sessions WHERE id = ?")) {
            ps.setString(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return Optional.empty();
                return Optional.of(toSessionRow(rs));
            }
        } catch (SQLException e) {
            throw new IllegalStateException("findSession failed", e);
        }
    }

    public List<SessionRow> recentFinishedSessions(int limit) {
        try (Connection c = db.connect();
             PreparedStatement ps = c.prepareStatement(
                "SELECT * FROM exam_sessions WHERE finished_at IS NOT NULL ORDER BY finished_at DESC LIMIT ?")) {
            ps.setInt(1, limit);
            try (ResultSet rs = ps.executeQuery()) {
                List<SessionRow> rows = new ArrayList<>();
                while (rs.next()) rows.add(toSessionRow(rs));
                return rows;
            }
        } catch (SQLException e) {
            throw new IllegalStateException("recentFinishedSessions failed", e);
        }
    }

    public List<Attempt> attemptsFor(String sessionId) {
        try (Connection c = db.connect();
             PreparedStatement ps = c.prepareStatement(
                "SELECT question_id, selected, is_correct, answered_at FROM attempts WHERE session_id = ? ORDER BY id")) {
            ps.setString(1, sessionId);
            try (ResultSet rs = ps.executeQuery()) {
                List<Attempt> list = new ArrayList<>();
                while (rs.next()) {
                    String qid = rs.getString(1);
                    String selected = rs.getString(2);
                    List<Integer> sel = selected.isEmpty() ? List.of()
                        : Arrays.stream(selected.split(",")).map(Integer::parseInt).toList();
                    boolean correct = rs.getInt(3) == 1;
                    Instant at = Instant.parse(rs.getString(4));
                    list.add(new Attempt(qid, sel, correct, at));
                }
                return list;
            }
        } catch (SQLException e) {
            throw new IllegalStateException("attemptsFor failed", e);
        }
    }

    public record ChapterStats(String chapterSlug, String chapterDisplayName,
                                int total, int correct, double percent) {}

    public List<ChapterStats> chapterStats(List<com.okiyama.silver.model.Question> allQuestions) {
        Map<String, String> qidToSlug = new HashMap<>();
        Map<String, String> slugToName = new HashMap<>();
        for (com.okiyama.silver.model.Question q : allQuestions) {
            qidToSlug.put(q.id(), q.chapter().slug());
            slugToName.put(q.chapter().slug(), q.chapter().displayName());
        }

        Map<String, int[]> counts = new HashMap<>();
        String sql = "SELECT question_id, is_correct FROM attempts";
        try (Connection c = db.connect();
             Statement s = c.createStatement();
             ResultSet rs = s.executeQuery(sql)) {
            while (rs.next()) {
                String qid = rs.getString(1);
                String slug = qidToSlug.get(qid);
                if (slug == null) continue;
                counts.computeIfAbsent(slug, k -> new int[]{0, 0});
                counts.get(slug)[0]++;
                if (rs.getInt(2) == 1) counts.get(slug)[1]++;
            }
        } catch (SQLException e) {
            throw new IllegalStateException("chapterStats failed", e);
        }

        List<ChapterStats> list = new ArrayList<>();
        for (Map.Entry<String, int[]> e : counts.entrySet()) {
            int t = e.getValue()[0];
            int ck = e.getValue()[1];
            double p = t == 0 ? 0.0 : 100.0 * ck / t;
            list.add(new ChapterStats(e.getKey(), slugToName.getOrDefault(e.getKey(), e.getKey()), t, ck, p));
        }
        list.sort((a, b) -> Double.compare(a.percent, b.percent));
        return list;
    }

    public int totalAttempts() {
        try (Connection c = db.connect();
             Statement s = c.createStatement();
             ResultSet rs = s.executeQuery("SELECT COUNT(*) FROM attempts")) {
            return rs.next() ? rs.getInt(1) : 0;
        } catch (SQLException e) {
            throw new IllegalStateException("totalAttempts failed", e);
        }
    }

    public int totalCorrect() {
        try (Connection c = db.connect();
             Statement s = c.createStatement();
             ResultSet rs = s.executeQuery("SELECT COUNT(*) FROM attempts WHERE is_correct = 1")) {
            return rs.next() ? rs.getInt(1) : 0;
        } catch (SQLException e) {
            throw new IllegalStateException("totalCorrect failed", e);
        }
    }

    private SessionRow toSessionRow(ResultSet rs) throws SQLException {
        String chapCsv = rs.getString("chapters");
        List<Chapter> chapters = (chapCsv == null || chapCsv.isEmpty()) ? List.of()
            : Arrays.stream(chapCsv.split(",")).map(Chapter::fromSlug).toList();
        Integer timeLimit = rs.getObject("time_limit_sec") == null ? null : rs.getInt("time_limit_sec");
        String finishedStr = rs.getString("finished_at");
        Integer correctCount = rs.getObject("correct_count") == null ? null : rs.getInt("correct_count");
        return new SessionRow(
            rs.getString("id"),
            ExamVersion.valueOf(rs.getString("version")),
            ExamMode.valueOf(rs.getString("mode")),
            chapters,
            timeLimit,
            Instant.parse(rs.getString("started_at")),
            finishedStr == null ? null : Instant.parse(finishedStr),
            rs.getInt("total_questions"),
            correctCount
        );
    }
}
