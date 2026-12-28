package dev.dipak.feedback.service;

import dev.dipak.feedback.domain.Sentiment;
import org.springframework.stereotype.Component;

import java.util.Locale;
import java.util.Set;

/**
 * Small lexicon classifier. It is deliberately simple and deterministic: the rating decides the
 * clear cases and the word lists only break ties for a 3-star review.
 */
@Component
public class SentimentClassifier {
    private static final Set<String> POSITIVE = Set.of("great", "love", "excellent", "friendly", "fast", "clean",
            "helpful", "amazing", "perfect", "recommend", "delicious", "smooth");
    private static final Set<String> NEGATIVE = Set.of("rude", "slow", "dirty", "broken", "terrible", "awful",
            "refund", "waited", "cold", "worst", "late", "disappointed");

    public Sentiment classify(int rating, String body) {
        if (rating >= 4) return Sentiment.POSITIVE;
        if (rating <= 2) return Sentiment.NEGATIVE;
        int score = 0;
        for (String word : body.toLowerCase(Locale.ROOT).split("[^a-z]+")) {
            if (POSITIVE.contains(word)) score++;
            if (NEGATIVE.contains(word)) score--;
        }
        return score > 0 ? Sentiment.POSITIVE : score < 0 ? Sentiment.NEGATIVE : Sentiment.NEUTRAL;
    }
}
