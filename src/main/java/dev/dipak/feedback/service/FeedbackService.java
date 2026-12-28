package dev.dipak.feedback.service;

import dev.dipak.feedback.domain.Business;
import dev.dipak.feedback.domain.Feedback;
import dev.dipak.feedback.domain.Sentiment;
import dev.dipak.feedback.repo.BusinessRepository;
import dev.dipak.feedback.repo.FeedbackRepository;
import dev.dipak.feedback.security.CurrentUser;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Service
@Transactional(readOnly = true)
public class FeedbackService {
    public static final int MAX_PAGE_SIZE = 50;

    private final FeedbackRepository feedback;
    private final BusinessRepository businesses;
    private final SentimentClassifier classifier;

    public FeedbackService(FeedbackRepository feedback, BusinessRepository businesses, SentimentClassifier classifier) {
        this.feedback = feedback;
        this.businesses = businesses;
        this.classifier = classifier;
    }

    @Transactional
    public Feedback create(CurrentUser user, String author, int rating, String body, Set<String> tags) {
        Business business = businesses.getReferenceById(user.businessId());
        return feedback.save(new Feedback(business, author, rating, body, classifier.classify(rating, body),
                Instant.now(), tags));
    }

    public Page<Feedback> search(CurrentUser user, Integer maxRating, String text, int page, int size) {
        // Null parameters in a JPQL "is null or ..." filter fail on PostgreSQL (untyped parameter), so the
        // filters are always bound: no rating filter means "<= 5", no text means the pattern "%".
        int rating = maxRating == null ? 5 : Math.min(Math.max(maxRating, 1), 5);
        String needle = text == null ? "" : text.trim().toLowerCase(Locale.ROOT)
                .replace("!", "!!").replace("%", "!%").replace("_", "!_");
        Page<Feedback> result = feedback.search(user.businessId(), rating, "%" + needle + "%",
                PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), MAX_PAGE_SIZE)));
        // One more statement initialises the tags of every row on the page (no per-row selects).
        if (result.hasContent()) feedback.findWithTags(result.map(Feedback::getId).getContent());
        return result;
    }

    /** Latest feedback with tags in two queries (ids, then one join fetch) however many rows come back. */
    public List<Feedback> recentWithTags(CurrentUser user, int limit) {
        List<Long> ids = feedback.recentIds(user.businessId(), PageRequest.of(0, Math.min(Math.max(limit, 1), MAX_PAGE_SIZE)));
        return ids.isEmpty() ? List.of() : feedback.findWithTags(ids);
    }

    public Map<Sentiment, Long> sentimentBreakdown(CurrentUser user) {
        Map<Sentiment, Long> result = new EnumMap<>(Sentiment.class);
        for (Sentiment s : Sentiment.values()) result.put(s, 0L);
        feedback.countBySentiment(user.businessId()).forEach(row -> result.put(row.getSentiment(), row.getTotal()));
        return result;
    }
}
