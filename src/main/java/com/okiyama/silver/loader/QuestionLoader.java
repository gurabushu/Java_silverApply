package com.okiyama.silver.loader;

import com.okiyama.silver.model.*;
import org.yaml.snakeyaml.Yaml;

import java.io.InputStream;
import java.util.*;
import java.util.stream.Collectors;

public class QuestionLoader {

    private static final String ALLOWED_DOMAIN = "docs.oracle.com";

    public List<Question> loadFromClasspath(String path) {
        try (InputStream is = QuestionLoader.class.getResourceAsStream(path)) {
            if (is == null) {
                throw new IllegalStateException("Resource not found: " + path);
            }
            Yaml yaml = new Yaml();
            List<Map<String, Object>> raw = yaml.load(is);
            List<Question> questions = raw.stream()
                .map(this::toQuestion)
                .toList();
            validateNoDuplicateIds(questions);
            return questions;
        } catch (java.io.IOException e) {
            throw new IllegalStateException("Failed to read " + path, e);
        }
    }

    @SuppressWarnings("unchecked")
    private Question toQuestion(Map<String, Object> m) {
        String id = (String) m.get("id");
        if (id == null || id.isBlank()) {
            throw new IllegalStateException("Question is missing id: " + m);
        }

        Chapter chapter;
        try {
            chapter = Chapter.fromSlug((String) m.get("chapter"));
        } catch (IllegalArgumentException e) {
            throw new IllegalStateException(id + ": " + e.getMessage(), e);
        }

        List<String> versionNames = (List<String>) m.get("versions");
        if (versionNames == null || versionNames.isEmpty()) {
            throw new IllegalStateException(id + ": versions must not be empty");
        }
        Set<ExamVersion> versions = versionNames.stream()
            .map(ExamVersion::valueOf)
            .collect(Collectors.toUnmodifiableSet());

        Question.QuestionType type = Question.QuestionType.valueOf(
            ((String) m.get("type")).toUpperCase(Locale.ROOT));

        List<Map<String, Object>> rawChoices = (List<Map<String, Object>>) m.get("choices");
        List<Choice> choices = rawChoices.stream()
            .map(c -> new Choice((String) c.get("text")))
            .toList();

        List<Integer> answer = (List<Integer>) m.get("answer");
        validateAnswer(id, type, answer, choices.size());

        List<Map<String, Object>> rawSources = (List<Map<String, Object>>) m.get("sources");
        if (rawSources == null || rawSources.isEmpty()) {
            throw new IllegalStateException(id + ": sources must not be empty");
        }
        List<Question.Source> sources = rawSources.stream()
            .map(s -> {
                String label = (String) s.get("label");
                String url = (String) s.get("url");
                validateOracleUrl(id, url);
                return new Question.Source(label, url);
            })
            .toList();

        String difficulty = (String) m.getOrDefault("difficulty", "medium");
        validateDifficulty(id, difficulty);
        String stem = (String) m.get("stem");
        String code = (String) m.get("code");
        String explanation = (String) m.get("explanation");

        return new Question(id, chapter, versions, difficulty, type,
                            stem, code, List.copyOf(choices), List.copyOf(answer),
                            explanation, List.copyOf(sources));
    }

    private void validateAnswer(String id, Question.QuestionType type,
                                 List<Integer> answer, int choiceCount) {
        if (answer == null || answer.isEmpty()) {
            throw new IllegalStateException(id + ": answer must not be empty");
        }
        if (type == Question.QuestionType.SINGLE && answer.size() != 1) {
            throw new IllegalStateException(id + ": single-type answer must have exactly 1 index");
        }
        if (type == Question.QuestionType.MULTIPLE && answer.size() < 2) {
            throw new IllegalStateException(id + ": multiple-type answer must have >= 2 indices");
        }
        for (Integer idx : answer) {
            if (idx == null || idx < 0 || idx >= choiceCount) {
                throw new IllegalStateException(
                    id + ": answer index " + idx + " out of range [0, " + choiceCount + ")");
            }
        }
    }

    private void validateOracleUrl(String id, String url) {
        if (url == null || url.isBlank()) {
            throw new IllegalStateException(id + ": source url must not be blank");
        }
        if (!url.startsWith("https://" + ALLOWED_DOMAIN + "/")) {
            throw new IllegalStateException(
                id + ": source url must be https under " + ALLOWED_DOMAIN + ", got: " + url);
        }
    }

    private static final Set<String> ALLOWED_DIFFICULTIES = Set.of("easy", "medium", "hard");

    private void validateDifficulty(String id, String difficulty) {
        if (!ALLOWED_DIFFICULTIES.contains(difficulty)) {
            throw new IllegalStateException(
                id + ": difficulty must be one of " + ALLOWED_DIFFICULTIES + ", got: " + difficulty);
        }
    }

    private void validateNoDuplicateIds(List<Question> questions) {
        Map<String, Long> counts = questions.stream()
            .collect(Collectors.groupingBy(Question::id, Collectors.counting()));
        for (Map.Entry<String, Long> e : counts.entrySet()) {
            if (e.getValue() > 1) {
                throw new IllegalStateException("Duplicate id: " + e.getKey());
            }
        }
    }
}
