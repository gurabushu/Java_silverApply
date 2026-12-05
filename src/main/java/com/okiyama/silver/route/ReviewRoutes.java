package com.okiyama.silver.route;

import com.okiyama.silver.config.AppState;
import com.okiyama.silver.model.Question;
import com.okiyama.silver.store.ReviewStore;
import io.javalin.Javalin;
import io.javalin.http.Context;

import java.util.*;
import java.util.stream.Collectors;

public class ReviewRoutes {
    private final AppState state;

    public ReviewRoutes(AppState state) {
        this.state = state;
    }

    public void register(Javalin app) {
        app.get("/review", this::renderList);
        app.post("/review/{qid}/unmark", this::unmark);
    }

    private void renderList(Context ctx) {
        List<ReviewStore.Mark> marks = state.review.listAll();
        Map<String, Question> qById = state.allQuestions.stream()
            .collect(Collectors.toMap(Question::id, q -> q));

        List<Map<String, Object>> rows = new ArrayList<>();
        for (ReviewStore.Mark m : marks) {
            Question q = qById.get(m.questionId());
            Map<String, Object> r = new HashMap<>();
            r.put("mark", m);
            r.put("question", q);
            r.put("exists", q != null);
            rows.add(r);
        }

        Map<String, Object> model = new HashMap<>();
        model.put("title", "復習一覧");
        model.put("rows", rows);
        ctx.render("review.html", model);
    }

    private void unmark(Context ctx) {
        state.review.unmark(ctx.pathParam("qid"));
        ctx.redirect("/review");
    }
}
