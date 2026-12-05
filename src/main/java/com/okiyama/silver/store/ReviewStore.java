package com.okiyama.silver.store;

import java.sql.*;
import java.time.Instant;
import java.util.*;

public class ReviewStore {
    private final Database db;

    public ReviewStore(Database db) {
        this.db = db;
    }

    public record Mark(String questionId, int wrongCount,
                        Instant lastWrongAt, Instant firstMarkedAt) {}

    public void upsert(String questionId, Instant now) {
        String sql =
            "INSERT INTO review_marks(question_id, wrong_count, last_wrong_at, first_marked_at) " +
            "VALUES (?, 1, ?, ?) " +
            "ON CONFLICT(question_id) DO UPDATE SET " +
            "  wrong_count = wrong_count + 1, " +
            "  last_wrong_at = excluded.last_wrong_at";
        try (Connection c = db.connect();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, questionId);
            ps.setString(2, now.toString());
            ps.setString(3, now.toString());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("upsert failed", e);
        }
    }

    public void unmark(String questionId) {
        try (Connection c = db.connect();
             PreparedStatement ps = c.prepareStatement("DELETE FROM review_marks WHERE question_id = ?")) {
            ps.setString(1, questionId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("unmark failed", e);
        }
    }

    public Optional<Mark> findByQuestionId(String questionId) {
        try (Connection c = db.connect();
             PreparedStatement ps = c.prepareStatement(
                "SELECT question_id, wrong_count, last_wrong_at, first_marked_at FROM review_marks WHERE question_id = ?")) {
            ps.setString(1, questionId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return Optional.empty();
                return Optional.of(rowToMark(rs));
            }
        } catch (SQLException e) {
            throw new IllegalStateException("findByQuestionId failed", e);
        }
    }

    public List<Mark> listAll() {
        try (Connection c = db.connect();
             Statement s = c.createStatement();
             ResultSet rs = s.executeQuery(
                "SELECT question_id, wrong_count, last_wrong_at, first_marked_at FROM review_marks ORDER BY last_wrong_at DESC")) {
            List<Mark> list = new ArrayList<>();
            while (rs.next()) list.add(rowToMark(rs));
            return list;
        } catch (SQLException e) {
            throw new IllegalStateException("listAll failed", e);
        }
    }

    public int count() {
        try (Connection c = db.connect();
             Statement s = c.createStatement();
             ResultSet rs = s.executeQuery("SELECT COUNT(*) FROM review_marks")) {
            return rs.next() ? rs.getInt(1) : 0;
        } catch (SQLException e) {
            throw new IllegalStateException("count failed", e);
        }
    }

    private Mark rowToMark(ResultSet rs) throws SQLException {
        return new Mark(
            rs.getString(1),
            rs.getInt(2),
            Instant.parse(rs.getString(3)),
            Instant.parse(rs.getString(4))
        );
    }
}
