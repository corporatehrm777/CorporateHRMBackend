package com.hrm.api.assistant.service;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Pure keyword retrieval (no I/O): ranks articles by how many distinct question terms appear in the
 * title (weighted higher) and in the content. Terms shorter than {@link #MIN_TERM_LENGTH} are ignored.
 */
public final class KnowledgeRetriever {

    static final int MIN_TERM_LENGTH = 3;
    private static final int TITLE_WEIGHT = 2;

    private KnowledgeRetriever() {}

    public record Document(UUID id, String title, String content) {}

    public record Match(Document document, int score) {}

    public static List<Match> rank(String question, List<Document> documents, int limit) {
        Set<String> terms = terms(question);
        if (terms.isEmpty()) {
            return List.of();
        }
        return documents.stream()
            .map(d -> new Match(d, score(terms, terms(d.title()), terms(d.content()))))
            .filter(m -> m.score() > 0)
            .sorted(Comparator.comparingInt(Match::score).reversed().thenComparing(m -> m.document().title()))
            .limit(limit)
            .toList();
    }

    static Set<String> terms(String text) {
        if (text == null || text.isBlank()) {
            return Set.of();
        }
        return Arrays.stream(text.toLowerCase(Locale.ROOT).split("[^\\p{L}\\p{N}]+"))
            .filter(t -> t.length() >= MIN_TERM_LENGTH)
            .collect(Collectors.toSet());
    }

    private static int score(Set<String> query, Set<String> title, Set<String> content) {
        int score = 0;
        for (String term : query) {
            if (title.contains(term)) {
                score += TITLE_WEIGHT;
            }
            if (content.contains(term)) {
                score++;
            }
        }
        return score;
    }
}
