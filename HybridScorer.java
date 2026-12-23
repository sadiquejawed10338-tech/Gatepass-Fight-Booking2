package com.gatepass.rag;

import java.time.LocalDate;
import java.time.format.TextStyle;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Ranks a document against a question using TWO signals:
 *   1. semantic similarity: cosine between the embedding vectors (understands meaning)
 *   2. keyword overlap: city names, airport codes, dates, PNRs and flight numbers (understands exact facts)
 * Embeddings alone are weak at exact things like "25 Dec" or "SK-341"; keywords alone miss paraphrases.
 * Combining both ("hybrid retrieval") makes answers about schedules far more reliable.
 * This class has no framework dependencies so it is easy to unit-test.
 */
public final class HybridScorer {

    static final double SEMANTIC_WEIGHT = 0.55;
    static final double KEYWORD_WEIGHT = 0.45;

    private static final Pattern NON_ALNUM = Pattern.compile("[^a-z0-9]+");
    private static final Pattern ORDINAL = Pattern.compile("(?<=\\d)(st|nd|rd|th)\\b");

    private static final Set<String> STOP_WORDS = Set.of(
            "a", "an", "the", "is", "are", "am", "was", "to", "from", "of", "on", "in", "at", "for", "my", "me", "do",
            "does", "did", "what", "when", "which", "who", "how", "any", "there", "and", "or", "it", "be", "can", "you",
            "your", "please", "tell", "show", "give", "list", "about", "with", "find", "get", "want", "need", "would",
            "will", "flight", "flights", "ticket", "tickets", "today", "tomorrow", "tonight", "day", "after", "have",
            "has", "this", "that", "next", "all");

    /** Different spellings people use for the same word. Both the question and the documents are normalised. */
    private static final Map<String, String> ALIASES = Map.ofEntries(
            Map.entry("january", "jan"), Map.entry("february", "feb"), Map.entry("march", "mar"),
            Map.entry("april", "apr"), Map.entry("june", "jun"), Map.entry("july", "jul"),
            Map.entry("august", "aug"), Map.entry("september", "sep"), Map.entry("sept", "sep"),
            Map.entry("october", "oct"), Map.entry("november", "nov"), Map.entry("december", "dec"),
            Map.entry("bangalore", "bengaluru"), Map.entry("bombay", "mumbai"), Map.entry("madras", "chennai"),
            Map.entry("calcutta", "kolkata"), Map.entry("hyd", "hyderabad"));

    private HybridScorer() {}

    /** Lower-cases, splits into words, normalises aliases and numbers, and drops filler words. */
    public static Set<String> tokens(String text) {
        String s = ORDINAL.matcher(text.toLowerCase(Locale.ROOT)).replaceAll("");
        Set<String> out = new HashSet<>();
        for (String raw : NON_ALNUM.split(s)) {
            if (raw.isEmpty()) {
                continue;
            }
            String t = ALIASES.getOrDefault(raw, raw);
            boolean numeric = t.chars().allMatch(Character::isDigit);
            if (numeric && t.length() <= 9) {
                t = String.valueOf(Long.parseLong(t)); // "05" and "5" are the same day
            }
            if ((t.length() >= 2 || numeric) && !STOP_WORDS.contains(t)) {
                out.add(t);
            }
        }
        return out;
    }

    /** Like tokens(), but also turns "today", "tomorrow" and "day after tomorrow" into real date words. */
    public static Set<String> queryTokens(String question, LocalDate today) {
        String q = question.toLowerCase(Locale.ROOT);
        Set<String> extra = new HashSet<>();
        if (q.contains("day after tomorrow")) {
            addDate(extra, today.plusDays(2));
            q = q.replace("day after tomorrow", " ");
        }
        if (q.contains("tomorrow")) {
            addDate(extra, today.plusDays(1));
        }
        if (q.contains("today") || q.contains("tonight")) {
            addDate(extra, today);
        }
        Set<String> result = tokens(q);
        result.addAll(extra);
        return result;
    }

    /** Fraction of the question's keywords that appear in the document (0..1). */
    public static double keywordScore(Set<String> queryTokens, Set<String> docTokens) {
        if (queryTokens.isEmpty()) {
            return 0.0;
        }
        int hits = 0;
        for (String t : queryTokens) {
            if (docTokens.contains(t)) {
                hits++;
            }
        }
        return (double) hits / queryTokens.size();
    }

    /**
     * Final score in [0,1]. If the question could not be embedded (API down) we fall back to keywords only,
     * so the chatbot still works. A document whose vector is not computed yet gets a neutral semantic score.
     */
    public static double score(float[] queryVector, Set<String> queryTokens, float[] docVector, Set<String> docTokens) {
        double keyword = keywordScore(queryTokens, docTokens);
        if (queryVector == null) {
            return keyword;
        }
        double semantic = docVector == null ? 0.5 : Math.max(0.0, VectorUtils.cosine(queryVector, docVector));
        return SEMANTIC_WEIGHT * semantic + KEYWORD_WEIGHT * keyword;
    }

    private static void addDate(Set<String> into, LocalDate d) {
        into.add(String.valueOf(d.getDayOfMonth()));
        into.add(d.getMonth().getDisplayName(TextStyle.SHORT, Locale.ENGLISH).toLowerCase(Locale.ROOT));
        into.add(d.getDayOfWeek().getDisplayName(TextStyle.FULL, Locale.ENGLISH).toLowerCase(Locale.ROOT));
    }
}
