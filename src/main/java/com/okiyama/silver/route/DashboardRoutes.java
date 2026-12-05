package com.okiyama.silver.route;

import com.okiyama.silver.config.AppState;
import com.okiyama.silver.model.ExamVersion;
import com.okiyama.silver.store.HistoryStore;
import io.javalin.Javalin;
import io.javalin.http.Context;

import java.util.*;

public class DashboardRoutes {
    private final AppState state;

    public DashboardRoutes(AppState state) {
        this.state = state;
    }

    public void register(Javalin app) {
        app.get("/", this::renderDashboard);
    }

    private void renderDashboard(Context ctx) {
        int totalAttempts = state.history.totalAttempts();
        int totalCorrect = state.history.totalCorrect();
        double overallPercent = totalAttempts == 0 ? 0.0
            : 100.0 * totalCorrect / totalAttempts;

        List<HistoryStore.ChapterStats> allChapterStats = state.history.chapterStats(state.allQuestions);
        List<HistoryStore.ChapterStats> weakChapters = allChapterStats.stream()
            .limit(3).toList();

        List<HistoryStore.SessionRow> recent = state.history.recentFinishedSessions(3);
        int reviewCount = state.review.count();

        Map<String, Object> model = new HashMap<>();
        model.put("title", "ダッシュボード");
        model.put("questionCount", state.allQuestions.size());
        model.put("reviewCount", reviewCount);
        model.put("totalAttempts", totalAttempts);
        model.put("overallPercent", overallPercent);
        model.put("weakChapters", weakChapters);
        model.put("recentSessions", recent);
        model.put("passingPercent", ExamVersion.SE_21.passingPercent());

        ctx.render("dashboard.html", model);
    }
}
