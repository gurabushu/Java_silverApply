package com.okiyama.silver.route;

import com.okiyama.silver.config.AppState;
import com.okiyama.silver.store.HistoryStore;
import io.javalin.Javalin;
import io.javalin.http.Context;

import java.util.*;

public class StatsRoutes {
    private final AppState state;

    public StatsRoutes(AppState state) {
        this.state = state;
    }

    public void register(Javalin app) {
        app.get("/stats", this::render);
    }

    private void render(Context ctx) {
        int total = state.history.totalAttempts();
        int correct = state.history.totalCorrect();
        double percent = total == 0 ? 0.0 : 100.0 * correct / total;
        List<HistoryStore.ChapterStats> byChapter = state.history.chapterStats(state.allQuestions);
        List<HistoryStore.SessionRow> recent = state.history.recentFinishedSessions(10);

        Map<String, Object> model = new HashMap<>();
        model.put("title", "統計");
        model.put("total", total);
        model.put("correct", correct);
        model.put("percent", percent);
        model.put("byChapter", byChapter);
        model.put("recent", recent);
        ctx.render("stats.html", model);
    }
}
