package dev.dipak.feedback.config;

import dev.dipak.feedback.domain.*;
import dev.dipak.feedback.repo.AppUserRepository;
import dev.dipak.feedback.repo.BusinessRepository;
import dev.dipak.feedback.repo.FeedbackRepository;
import dev.dipak.feedback.service.SentimentClassifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/** Demo data for local runs: two businesses, three users, 30 invented reviews each. Not used in tests. */
@Component
@ConditionalOnProperty(name = "app.seed.enabled", havingValue = "true")
public class DemoDataSeeder implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(DemoDataSeeder.class);
    private static final List<String> POSITIVE = List.of("Great food and friendly staff, will recommend.",
            "Fast service and a clean room, perfect stay.", "Excellent coffee, helpful team.");
    private static final List<String> NEUTRAL = List.of("It was fine, nothing special.", "Average visit, prices are ok.");
    private static final List<String> NEGATIVE = List.of("Rude waiter and we waited an hour, want a refund.",
            "Room was dirty and the shower broken. Terrible.", "Cold food, slow service, disappointed.");
    private static final List<String> TAGS = List.of("service", "price", "cleanliness", "food", "wait-time");

    private final BusinessRepository businesses;
    private final AppUserRepository users;
    private final FeedbackRepository feedback;
    private final PasswordEncoder encoder;
    private final SentimentClassifier classifier;
    private final String password;

    public DemoDataSeeder(BusinessRepository businesses, AppUserRepository users, FeedbackRepository feedback,
                          PasswordEncoder encoder, SentimentClassifier classifier,
                          @Value("${app.seed.password:}") String configuredPassword) {
        this.businesses = businesses;
        this.users = users;
        this.feedback = feedback;
        this.encoder = encoder;
        this.classifier = classifier;
        this.password = configuredPassword == null || configuredPassword.isBlank() ? randomPassword() : configuredPassword;
    }

    private static String randomPassword() {
        byte[] bytes = new byte[9];
        new SecureRandom().nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    @Override
    public void run(ApplicationArguments args) {
        if (businesses.count() > 0) return;
        log.info("Demo users: acme-analyst, acme-manager, globex-analyst, globex-manager. Password for all: {}", password);
        seed("Acme Diner", "acme", 42);
        seed("Globex Hotel", "globex", 7);
    }

    private void seed(String name, String prefix, long seed) {
        Business business = businesses.save(new Business(name));
        users.save(new AppUser(prefix + "-analyst", encoder.encode(password), Role.ANALYST, business.getId()));
        users.save(new AppUser(prefix + "-manager", encoder.encode(password), Role.MANAGER, business.getId()));
        Random random = new Random(seed);
        Instant now = Instant.now();
        for (int i = 0; i < 30; i++) {
            int rating = 1 + random.nextInt(5);
            List<String> pool = rating >= 4 ? POSITIVE : rating <= 2 ? NEGATIVE : NEUTRAL;
            String body = pool.get(random.nextInt(pool.size()));
            Set<String> tags = new LinkedHashSet<>(List.of(TAGS.get(random.nextInt(TAGS.size())), TAGS.get(random.nextInt(TAGS.size()))));
            feedback.save(new Feedback(business, "guest-" + (i + 1), rating, body, classifier.classify(rating, body),
                    now.minus(i, ChronoUnit.HOURS), tags));
        }
    }
}
