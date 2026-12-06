package com.okiyama.silver.config;

import com.okiyama.silver.loader.QuestionLoader;
import com.okiyama.silver.model.Question;
import com.okiyama.silver.service.*;
import com.okiyama.silver.store.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class AppState {
    public final AppConfig config;
    public final Database database;
    public final HistoryStore history;
    public final ReviewStore review;
    public final ScoringService scoring;
    public final ReviewService reviewService;
    public final QuestionPicker picker;
    public final List<Question> allQuestions;

    public AppState(AppConfig config) {
        this.config = config;
        this.database = new Database(config.dbFile());
        this.database.initSchema();
        this.history = new HistoryStore(database);
        this.review = new ReviewStore(database);
        this.scoring = new ScoringService();
        this.reviewService = new ReviewService(review);
        this.picker = new QuestionPicker(new Random());
        this.allQuestions = loadAllQuestions();
    }

    private static final List<String> QUESTION_FILES = List.of(
        "/questions/01-basic-syntax.yaml",
        "/questions/02-data-types.yaml",
        "/questions/03-operators.yaml",
        "/questions/04-control-flow.yaml",
        "/questions/05-arrays.yaml",
        "/questions/06-strings.yaml",
        "/questions/07-classes.yaml",
        "/questions/08-inheritance.yaml",
        "/questions/09-polymorphism.yaml",
        "/questions/10-exceptions.yaml",
        "/questions/11-generics-collections.yaml",
        "/questions/12-lambda-stream.yaml",
        "/questions/13-records-sealed.yaml",
        "/questions/14-pattern-matching.yaml",
        "/questions/15-modules.yaml",
        "/questions/16-misc.yaml"
    );

    private static List<Question> loadAllQuestions() {
        QuestionLoader loader = new QuestionLoader();
        List<Question> list = new ArrayList<>();
        for (String path : QUESTION_FILES) {
            if (AppState.class.getResource(path) == null) continue;
            list.addAll(loader.loadFromClasspath(path));
        }
        return list;
    }
}
