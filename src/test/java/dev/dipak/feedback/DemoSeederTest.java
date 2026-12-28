package dev.dipak.feedback;

import dev.dipak.feedback.repo.AppUserRepository;
import dev.dipak.feedback.repo.BusinessRepository;
import dev.dipak.feedback.repo.FeedbackRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

/** The demo seeder runs on every local start, so it gets its own test with seeding switched on. */
@SpringBootTest(properties = {"app.seed.enabled=true",
        "app.seed.password=test-seed-password",
        "spring.datasource.url=jdbc:h2:mem:seedtest;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1"})
@ActiveProfiles({"test", "seed"})
class DemoSeederTest {
    @Autowired BusinessRepository businesses;
    @Autowired AppUserRepository users;
    @Autowired FeedbackRepository feedback;

    @Autowired org.springframework.security.crypto.password.PasswordEncoder encoder;

    @Test
    void usersGetTheConfiguredPasswordNotAHardcodedOne() {
        var user = users.findByUsername("acme-analyst").orElseThrow();
        assertThat(encoder.matches("test-seed-password", user.getPasswordHash())).isTrue();
        assertThat(encoder.matches("demo-pass", user.getPasswordHash())).isFalse();
    }

    @Test
    void seedsTwoBusinessesFourUsersAndSixtyReviews() {
        assertThat(businesses.count()).isEqualTo(2);
        assertThat(users.count()).isEqualTo(4);
        assertThat(feedback.count()).isEqualTo(60);
        assertThat(users.findByUsername("acme-manager")).isPresent();
    }
}
