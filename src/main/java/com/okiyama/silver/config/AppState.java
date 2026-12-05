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

    private static List<Question> loadAllQuestions() {
        QuestionLoader loader = new QuestionLoader();
        List<Question> list = new ArrayList<>();
        list.addAll(loader.loadFromClasspath("/questions/01-basic-syntax.yaml"));
        list.addAll(loader.loadFromClasspath("/questions/03-operators.yaml"));
        return list;
    }
}
