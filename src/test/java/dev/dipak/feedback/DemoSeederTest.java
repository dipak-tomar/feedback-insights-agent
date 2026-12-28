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
        "spring.datasource.url=jdbc:h2:mem:seedtest;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1"})
@ActiveProfiles("seed")
class DemoSeederTest {
    @Autowired BusinessRepository businesses;
    @Autowired AppUserRepository users;
    @Autowired FeedbackRepository feedback;

    @Test
    void seedsTwoBusinessesFourUsersAndSixtyReviews() {
        assertThat(businesses.count()).isEqualTo(2);
        assertThat(users.count()).isEqualTo(4);
        assertThat(feedback.count()).isEqualTo(60);
        assertThat(users.findByUsername("acme-manager")).isPresent();
    }
}
