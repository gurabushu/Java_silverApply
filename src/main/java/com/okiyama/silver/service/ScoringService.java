package com.okiyama.silver.service;

import com.okiyama.silver.model.Question;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class ScoringService {

    public record ScoreResult(int correct, int total, double percent, boolean passed) {}

    public boolean isCorrect(Question q, List<Integer> selected) {
        if (selected == null || selected.isEmpty()) return false;
        Set<Integer> answerSet = new HashSet<>(q.answer());
        Set<Integer> selectedSet = new HashSet<>(selected);
        return answerSet.equals(selectedSet);
    }

    public ScoreResult score(List<Question> questions, List<List<Integer>> selections, int passingPercent) {
        if (questions.size() != selections.size()) {
            throw new IllegalArgumentException("questions and selections must have same size");
        }
        int correct = 0;
        for (int i = 0; i < questions.size(); i++) {
            if (isCorrect(questions.get(i), selections.get(i))) correct++;
        }
        double percent = questions.isEmpty() ? 0.0 : 100.0 * correct / questions.size();
        boolean passed = percent >= passingPercent;
        return new ScoreResult(correct, questions.size(), percent, passed);
    }
}
