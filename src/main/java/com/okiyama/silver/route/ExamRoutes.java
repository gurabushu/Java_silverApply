package com.okiyama.silver.route;

import com.okiyama.silver.config.AppState;
import com.okiyama.silver.model.*;
import com.okiyama.silver.service.ExamSession;
import com.okiyama.silver.service.QuestionPicker;
import com.okiyama.silver.store.HistoryStore;
import io.javalin.Javalin;
import io.javalin.http.Context;

import java.time.Duration;
import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

public class ExamRoutes {
    private final AppState state;
    private final Map<String, Map<Integer, QuestionPicker.Shuffled>> shuffleCache = new HashMap<>();

    public ExamRoutes(AppState state) {
        this.state = state;
    }

    public void register(Javalin app) {
        app.get("/exam/{id}/q/{index}", this::renderQuestion);
        app.post("/exam/{id}/q/{index}", this::submitAnswer);
        app.post("/exam/{id}/finish", this::finishExam);
        app.get("/exam/{id}/finish", this::finishExam);
        app.get("/exam/{id}/result", this::showResult);
    }

    private void renderQuestion(Context ctx) {
        String sessionId = ctx.pathParam("id");
        int index = Integer.parseInt(ctx.pathParam("index"));

        HistoryStore.SessionRow row = state.history.findSession(sessionId)
            .orElseThrow(() -> new RuntimeException("session not found"));

        ExamSession session = toSession(row);
        if (session.isExpired(Instant.now())) {
            ctx.redirect("/exam/" + sessionId + "/finish");
            return;
        }

        List<String> questionIds = state.history.questionOrderFor(sessionId);
        if (index < 0 || index >= questionIds.size()) {
            ctx.status(404).result("no such question index");
            return;
        }
        String qid = questionIds.get(index);
        Question original = state.allQuestions.stream()
            .filter(q -> q.id().equals(qid)).findFirst().orElseThrow();

        QuestionPicker.Shuffled shuffled = shuffleCache
            .computeIfAbsent(sessionId, k -> new HashMap<>())
            .computeIfAbsent(index, k -> state.picker.shuffleChoices(original));

        Duration remaining = session.remaining(Instant.now());

        Map<String, Object> model = new HashMap<>();
        model.put("title", (index + 1) + " 問目");
        model.put("sessionId", sessionId);
        model.put("index", index);
        model.put("totalQuestions", questionIds.size());
        model.put("question", shuffled.displayed());
        model.put("remainingSec", remaining == null ? null : remaining.toSeconds());

        ctx.render("question.html", model);
    }

    private void submitAnswer(Context ctx) {
        String sessionId = ctx.pathParam("id");
        int index = Integer.parseInt(ctx.pathParam("index"));

        HistoryStore.SessionRow row = state.history.findSession(sessionId)
            .orElseThrow(() -> new RuntimeException("session not found"));
        ExamSession session = toSession(row);
        if (session.isExpired(Instant.now())) {
            ctx.redirect("/exam/" + sessionId + "/finish");
            return;
        }

        List<String> questionIds = state.history.questionOrderFor(sessionId);
        String qid = questionIds.get(index);
        Question original = state.allQuestions.stream()
            .filter(q -> q.id().equals(qid)).findFirst().orElseThrow();

        QuestionPicker.Shuffled shuffled = shuffleCache
            .getOrDefault(sessionId, Map.of()).get(index);
        if (shuffled == null) {
            ctx.status(400).result("shuffle state missing; please go back to question");
            return;
        }

        List<String> selectedDisplayed = Optional.ofNullable(ctx.formParams("selected")).orElse(List.of());
        List<Integer> selectedDisplayedInts = selectedDisplayed.stream()
            .map(Integer::parseInt).toList();

        Map<Integer, Integer> origToDisp = shuffled.originalToDisplayed();
        Map<Integer, Integer> dispToOrig = origToDisp.entrySet().stream()
            .collect(Collectors.toMap(Map.Entry::getValue, Map.Entry::getKey));
        List<Integer> selectedOriginal = selectedDisplayedInts.stream()
            .map(dispToOrig::get).sorted().toList();

        boolean correct = state.scoring.isCorrect(original, selectedOriginal);
        state.history.saveAttempt(sessionId,
            new Attempt(qid, selectedOriginal, correct, Instant.now()));

        int next = index + 1;
        if (next >= questionIds.size()) {
            ctx.redirect("/exam/" + sessionId + "/finish");
        } else {
            ctx.redirect("/exam/" + sessionId + "/q/" + next);
        }
    }

    private void finishExam(Context ctx) {
        String sessionId = ctx.pathParam("id");
        HistoryStore.SessionRow row = state.history.findSession(sessionId)
            .orElseThrow(() -> new RuntimeException("session not found"));

        if (row.finishedAt() != null) {
            ctx.redirect("/exam/" + sessionId + "/result");
            return;
        }

        List<Attempt> attempts = state.history.attemptsFor(sessionId);
        int correctCount = (int) attempts.stream().filter(Attempt::isCorrect).count();
        state.history.finishSession(sessionId, Instant.now(), correctCount);

        state.reviewService.applyExamResult(attempts);

        shuffleCache.remove(sessionId);

        ctx.redirect("/exam/" + sessionId + "/result");
    }

    private void showResult(Context ctx) {
        String sessionId = ctx.pathParam("id");
        HistoryStore.SessionRow row = state.history.findSession(sessionId)
            .orElseThrow(() -> new RuntimeException("session not found"));

        List<String> order = state.history.questionOrderFor(sessionId);
        List<Attempt> attempts = state.history.attemptsFor(sessionId);
        Map<String, Attempt> byQid = attempts.stream()
            .collect(Collectors.toMap(Attempt::questionId, a -> a, (a, b) -> b));

        List<Map<String, Object>> rows = new ArrayList<>();
        for (String qid : order) {
            Question q = state.allQuestions.stream()
                .filter(x -> x.id().equals(qid)).findFirst().orElseThrow();
            Attempt a = byQid.get(qid);
            Map<String, Object> r = new HashMap<>();
            r.put("question", q);
            r.put("attempt", a);
            r.put("answered", a != null);
            r.put("correct", a != null && a.isCorrect());
            rows.add(r);
        }

        int total = row.totalQuestions();
        int correct = row.correctCount() == null ? 0 : row.correctCount();
        double percent = total == 0 ? 0.0 : 100.0 * correct / total;
        boolean passed = percent >= row.version().passingPercent();

        Map<String, Object> model = new HashMap<>();
        model.put("title", "結果");
        model.put("sessionId", sessionId);
        model.put("total", total);
        model.put("correct", correct);
        model.put("percent", percent);
        model.put("passed", passed);
        model.put("passingPercent", row.version().passingPercent());
        model.put("rows", rows);

        ctx.render("result.html", model);
    }

    private ExamSession toSession(HistoryStore.SessionRow row) {
        Duration limit = row.timeLimitSec() == null ? null : Duration.ofSeconds(row.timeLimitSec());
        return new ExamSession(row.id(), row.startedAt(), limit);
    }
}
