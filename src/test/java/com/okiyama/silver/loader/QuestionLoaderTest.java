package com.okiyama.silver.loader;

import com.okiyama.silver.model.Chapter;
import com.okiyama.silver.model.ExamVersion;
import com.okiyama.silver.model.Question;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class QuestionLoaderTest {

    @Test
    void loadsValidYaml() {
        List<Question> questions = new QuestionLoader()
            .loadFromClasspath("/questions/valid.yaml");

        assertEquals(2, questions.size());

        Question first = questions.get(0);
        assertEquals("test-001", first.id());
        assertEquals(Chapter.BASIC_SYNTAX, first.chapter());
        assertTrue(first.versions().contains(ExamVersion.SE_21));
        assertTrue(first.versions().contains(ExamVersion.SE_17));
        assertEquals(Question.QuestionType.SINGLE, first.type());
        assertEquals(List.of(1), first.answer());
        assertEquals(4, first.choices().size());
        assertEquals(2, first.sources().size());

        Question second = questions.get(1);
        assertEquals(Question.QuestionType.MULTIPLE, second.type());
        assertEquals(List.of(0, 2), second.answer());
    }

    @Test
    void rejectsDuplicateIds() {
        QuestionLoader loader = new QuestionLoader();
        IllegalStateException ex = assertThrows(IllegalStateException.class, () ->
            loader.loadFromClasspath("/questions/bad-duplicate-id.yaml"));
        assertTrue(ex.getMessage().contains("dup-001"));
    }

    @Test
    void rejectsAnswerIndexOutOfRange() {
        QuestionLoader loader = new QuestionLoader();
        IllegalStateException ex = assertThrows(IllegalStateException.class, () ->
            loader.loadFromClasspath("/questions/bad-answer-index.yaml"));
        assertTrue(ex.getMessage().contains("bad-idx-001"));
    }

    @Test
    void rejectsNonOracleUrls() {
        QuestionLoader loader = new QuestionLoader();
        IllegalStateException ex = assertThrows(IllegalStateException.class, () ->
            loader.loadFromClasspath("/questions/bad-non-oracle-url.yaml"));
        assertTrue(ex.getMessage().toLowerCase().contains("docs.oracle.com"));
    }

    @Test
    void rejectsEmptySources() {
        QuestionLoader loader = new QuestionLoader();
        IllegalStateException ex = assertThrows(IllegalStateException.class, () ->
            loader.loadFromClasspath("/questions/bad-missing-sources.yaml"));
        assertTrue(ex.getMessage().toLowerCase().contains("source"));
    }

    @Test
    void rejectsSingleTypeWithMultipleAnswers() {
        QuestionLoader loader = new QuestionLoader();
        IllegalStateException ex = assertThrows(IllegalStateException.class, () ->
            loader.loadFromClasspath("/questions/bad-single-multi-answer.yaml"));
        assertTrue(ex.getMessage().contains("bad-s-001"));
        assertTrue(ex.getMessage().toLowerCase().contains("single"));
    }

    @Test
    void rejectsMultipleTypeWithSingleAnswer() {
        QuestionLoader loader = new QuestionLoader();
        IllegalStateException ex = assertThrows(IllegalStateException.class, () ->
            loader.loadFromClasspath("/questions/bad-multiple-single-answer.yaml"));
        assertTrue(ex.getMessage().contains("bad-m-001"));
        assertTrue(ex.getMessage().toLowerCase().contains("multiple"));
    }
}
