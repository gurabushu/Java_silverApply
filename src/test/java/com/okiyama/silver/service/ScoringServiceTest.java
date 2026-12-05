package com.okiyama.silver.service;

import com.okiyama.silver.model.*;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class ScoringServiceTest {

    private final ScoringService scoring = new ScoringService();

    private Question single(String id, List<Integer> answer) {
        return new Question(id, Chapter.BASIC_SYNTAX, Set.of(ExamVersion.SE_21),
            "easy", Question.QuestionType.SINGLE,
            "stem", null,
            List.of(new Choice("a"), new Choice("b"), new Choice("c")),
            answer, "ex", List.of(new Question.Source("JLS", "https://docs.oracle.com/x")));
    }

    private Question multi(String id, List<Integer> answer) {
        return new Question(id, Chapter.BASIC_SYNTAX, Set.of(ExamVersion.SE_21),
            "easy", Question.QuestionType.MULTIPLE,
            "stem", null,
            List.of(new Choice("a"), new Choice("b"), new Choice("c"), new Choice("d")),
            answer, "ex", List.of(new Question.Source("JLS", "https://docs.oracle.com/x")));
    }

    @Test
    void singleCorrect() {
        assertTrue(scoring.isCorrect(single("q1", List.of(1)), List.of(1)));
    }

    @Test
    void singleWrong() {
        assertFalse(scoring.isCorrect(single("q1", List.of(1)), List.of(0)));
    }

    @Test
    void multipleAllCorrect() {
        assertTrue(scoring.isCorrect(multi("q1", List.of(0, 2)), List.of(0, 2)));
    }

    @Test
    void multipleOrderIgnored() {
        assertTrue(scoring.isCorrect(multi("q1", List.of(0, 2)), List.of(2, 0)));
    }

    @Test
    void multiplePartialIsWrong() {
        assertFalse(scoring.isCorrect(multi("q1", List.of(0, 2)), List.of(0)));
    }

    @Test
    void multipleExtraIsWrong() {
        assertFalse(scoring.isCorrect(multi("q1", List.of(0, 2)), List.of(0, 1, 2)));
    }

    @Test
    void unansweredIsWrong() {
        assertFalse(scoring.isCorrect(single("q1", List.of(1)), List.of()));
    }

    @Test
    void scoresBatch() {
        List<Question> qs = List.of(
            single("q1", List.of(0)),
            single("q2", List.of(1)),
            multi("q3", List.of(0, 1))
        );
        List<List<Integer>> selections = List.of(
            List.of(0),
            List.of(2),
            List.of(0, 1)
        );
        ScoringService.ScoreResult result = scoring.score(qs, selections, 68);
        assertEquals(2, result.correct());
        assertEquals(3, result.total());
        assertEquals(66.666, result.percent(), 0.01);
        assertFalse(result.passed());
    }

    @Test
    void passedAtOrAboveThreshold() {
        List<Question> qs = List.of(single("q1", List.of(0)));
        ScoringService.ScoreResult result = scoring.score(qs, List.of(List.of(0)), 68);
        assertEquals(100.0, result.percent(), 0.01);
        assertTrue(result.passed());
    }
}
