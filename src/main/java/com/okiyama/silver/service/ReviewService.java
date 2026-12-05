package com.okiyama.silver.service;

import com.okiyama.silver.model.Attempt;
import com.okiyama.silver.store.ReviewStore;

import java.util.List;

public class ReviewService {
    private final ReviewStore store;

    public ReviewService(ReviewStore store) {
        this.store = store;
    }

    public void applyExamResult(List<Attempt> attempts) {
        for (Attempt a : attempts) {
            if (!a.isCorrect()) {
                store.upsert(a.questionId(), a.answeredAt());
            }
        }
    }
}
