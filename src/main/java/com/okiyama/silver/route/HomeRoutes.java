package com.okiyama.silver.route;

import com.okiyama.silver.config.AppState;
import com.okiyama.silver.model.*;
import io.javalin.Javalin;
import io.javalin.http.Context;

import java.time.Duration;
import java.time.Instant;
import java.util.*;

public class HomeRoutes {
    private final AppState state;

    public HomeRoutes(AppState state) {
        this.state = state;
    }

    public void register(Javalin app) {
        app.get("/start", this::renderForm);
        app.post("/exam/start", this::startExam);
    }

    private void renderForm(Context ctx) {
        Map<String, Object> model = new HashMap<>();
        model.put("title", "練習を始める");
        model.put("chapters", Chapter.values());
        model.put("versions", ExamVersion.values());
        String error = ctx.queryParam("error");
        if ("no_match".equals(error)) {
            model.put("errorMessage",
                "選択した条件に該当する問題がありません。章を選び直すか、別の方式を試してください。");
        } else if ("no_review".equals(error)) {
            model.put("errorMessage",
                "復習マーク対象の問題がまだありません。まず章別練習か模試を一度解いてみてください。");
        }
        ctx.render("home.html", model);
    }

    private void startExam(Context ctx) {
        ExamVersion version = ExamVersion.valueOf(ctx.formParam("version"));
        ExamMode mode = ExamMode.valueOf(ctx.formParam("mode"));
        boolean timeLimited = "on".equals(ctx.formParam("time_limit"));
        int count = Integer.parseInt(Objects.requireNonNullElse(ctx.formParam("count"), "10"));

        Set<Chapter> chapters = Optional.ofNullable(ctx.formParams("chapters")).orElse(List.of())
            .stream().map(Chapter::valueOf).collect(java.util.stream.Collectors.toSet());

        List<Question> picked;
        Duration limit;
        switch (mode) {
            case MOCK -> {
                picked = state.picker.pickMock(state.allQuestions, version,
                    version.officialQuestionCount());
                limit = timeLimited ? version.officialTimeLimit() : null;
            }
            case CHAPTER -> {
                picked = state.picker.pickChapter(state.allQuestions, version, chapters, count);
                limit = timeLimited
                    ? Duration.ofSeconds(version.officialTimeLimit().toSeconds() * picked.size()
                        / version.officialQuestionCount())
                    : null;
            }
            case REVIEW -> {
                Set<String> markedIds = state.review.listAll().stream()
                    .map(m -> m.questionId()).collect(java.util.stream.Collectors.toSet());
                picked = state.picker.pickReview(state.allQuestions, version, markedIds, count);
                limit = null;
            }
            default -> throw new IllegalStateException("Unknown mode");
        }

        if (picked.isEmpty()) {
            String err = mode == ExamMode.REVIEW ? "no_review" : "no_match";
            ctx.redirect("/start?error=" + err);
            return;
        }

        Integer limitSec = limit == null ? null : (int) limit.toSeconds();
        String sessionId = state.history.createSession(version, mode,
            new ArrayList<>(chapters), limitSec, picked.size(), Instant.now());
        state.history.saveSessionQuestions(sessionId,
            picked.stream().map(Question::id).toList());

        ctx.redirect("/exam/" + sessionId + "/q/0");
    }
}
