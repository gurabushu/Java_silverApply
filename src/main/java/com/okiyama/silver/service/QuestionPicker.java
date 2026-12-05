package com.okiyama.silver.service;

import com.okiyama.silver.model.*;

import java.util.*;
import java.util.stream.Collectors;

public class QuestionPicker {

    private final Random random;

    public QuestionPicker(Random random) {
        this.random = random;
    }

    public record Shuffled(Question displayed, Map<Integer, Integer> originalToDisplayed) {}

    public List<Question> pickMock(List<Question> pool, ExamVersion version, int count) {
        List<Question> filtered = pool.stream()
            .filter(q -> q.versions().contains(version))
            .collect(Collectors.toCollection(ArrayList::new));
        Collections.shuffle(filtered, random);
        return filtered.stream().limit(count).toList();
    }

    public List<Question> pickChapter(List<Question> pool, ExamVersion version,
                                       Set<Chapter> chapters, int count) {
        List<Question> filtered = pool.stream()
            .filter(q -> q.versions().contains(version))
            .filter(q -> chapters.contains(q.chapter()))
            .collect(Collectors.toCollection(ArrayList::new));
        Collections.shuffle(filtered, random);
        return filtered.stream().limit(count).toList();
    }

    public List<Question> pickReview(List<Question> pool, ExamVersion version,
                                      Set<String> markedIds, int count) {
        List<Question> filtered = pool.stream()
            .filter(q -> q.versions().contains(version))
            .filter(q -> markedIds.contains(q.id()))
            .collect(Collectors.toCollection(ArrayList::new));
        Collections.shuffle(filtered, random);
        return filtered.stream().limit(count).toList();
    }

    public Shuffled shuffleChoices(Question q) {
        List<Integer> indices = new ArrayList<>();
        for (int i = 0; i < q.choices().size(); i++) indices.add(i);
        Collections.shuffle(indices, random);

        List<Choice> newChoices = indices.stream()
            .map(i -> q.choices().get(i)).toList();

        Map<Integer, Integer> origToDisp = new HashMap<>();
        for (int displayedIdx = 0; displayedIdx < indices.size(); displayedIdx++) {
            origToDisp.put(indices.get(displayedIdx), displayedIdx);
        }

        List<Integer> newAnswer = q.answer().stream()
            .map(origToDisp::get).toList();

        Question displayed = new Question(
            q.id(), q.chapter(), q.versions(), q.difficulty(), q.type(),
            q.stem(), q.code(), newChoices, newAnswer, q.explanation(), q.sources()
        );
        return new Shuffled(displayed, origToDisp);
    }
}
