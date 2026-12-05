package com.okiyama.silver.service;

import com.okiyama.silver.model.*;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class QuestionPickerTest {

    private Question q(String id, Chapter chapter, Set<ExamVersion> versions) {
        return new Question(id, chapter, versions, "easy",
            Question.QuestionType.SINGLE, "stem", null,
            List.of(new Choice("a"), new Choice("b")),
            List.of(0), "ex",
            List.of(new Question.Source("JLS", "https://docs.oracle.com/x")));
    }

    @Test
    void mockPicksAcrossAllChaptersFilteredByVersion() {
        List<Question> pool = List.of(
            q("a", Chapter.BASIC_SYNTAX, Set.of(ExamVersion.SE_21)),
            q("b", Chapter.OPERATORS, Set.of(ExamVersion.SE_21, ExamVersion.SE_17)),
            q("c", Chapter.OPERATORS, Set.of(ExamVersion.SE_17))
        );
        List<Question> picked = new QuestionPicker(new Random(1))
            .pickMock(pool, ExamVersion.SE_21, 10);
        assertEquals(2, picked.size());
        assertFalse(picked.stream().anyMatch(x -> x.id().equals("c")));
    }

    @Test
    void chapterPicksOnlyMatchingChapters() {
        List<Question> pool = List.of(
            q("a", Chapter.BASIC_SYNTAX, Set.of(ExamVersion.SE_21)),
            q("b", Chapter.OPERATORS, Set.of(ExamVersion.SE_21)),
            q("c", Chapter.BASIC_SYNTAX, Set.of(ExamVersion.SE_21))
        );
        List<Question> picked = new QuestionPicker(new Random(1))
            .pickChapter(pool, ExamVersion.SE_21,
                Set.of(Chapter.BASIC_SYNTAX), 10);
        assertEquals(2, picked.size());
        assertTrue(picked.stream().allMatch(x -> x.chapter() == Chapter.BASIC_SYNTAX));
    }

    @Test
    void chapterRespectsRequestedCount() {
        List<Question> pool = List.of(
            q("a", Chapter.BASIC_SYNTAX, Set.of(ExamVersion.SE_21)),
            q("b", Chapter.BASIC_SYNTAX, Set.of(ExamVersion.SE_21)),
            q("c", Chapter.BASIC_SYNTAX, Set.of(ExamVersion.SE_21))
        );
        List<Question> picked = new QuestionPicker(new Random(1))
            .pickChapter(pool, ExamVersion.SE_21,
                Set.of(Chapter.BASIC_SYNTAX), 2);
        assertEquals(2, picked.size());
    }

    @Test
    void reviewPicksOnlyFromMarkedIds() {
        List<Question> pool = List.of(
            q("a", Chapter.BASIC_SYNTAX, Set.of(ExamVersion.SE_21)),
            q("b", Chapter.OPERATORS, Set.of(ExamVersion.SE_21))
        );
        List<Question> picked = new QuestionPicker(new Random(1))
            .pickReview(pool, ExamVersion.SE_21, Set.of("a"), 10);
        assertEquals(1, picked.size());
        assertEquals("a", picked.get(0).id());
    }

    @Test
    void shuffledChoicesProduceReindex() {
        Question original = q("a", Chapter.BASIC_SYNTAX, Set.of(ExamVersion.SE_21));
        QuestionPicker.Shuffled sh = new QuestionPicker(new Random(1)).shuffleChoices(original);
        assertEquals(original.choices().size(), sh.displayed().choices().size());
        for (int origIdx : original.answer()) {
            int displayedIdx = sh.originalToDisplayed().get(origIdx);
            assertEquals(original.choices().get(origIdx).text(),
                         sh.displayed().choices().get(displayedIdx).text());
        }
    }
}
