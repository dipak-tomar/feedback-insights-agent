package dev.dipak.feedback;

import dev.dipak.feedback.domain.Feedback;
import dev.dipak.feedback.service.FeedbackService;
import jakarta.persistence.EntityManagerFactory;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** Counts the SQL statements Hibernate really prepares, so the N+1 claim is measured, not assumed. */
class NPlusOneTest extends IntegrationTestBase {
    @Autowired EntityManagerFactory emf;
    @Autowired TransactionTemplate tx;
    @Autowired FeedbackService service;

    private Statistics stats() {
        return emf.unwrap(SessionFactory.class).getStatistics();
    }

    private void seed(int rows) {
        for (int i = 0; i < rows; i++) addFeedback(acme, 1 + i % 5, "review " + i, "tag-a-" + i, "tag-b");
    }

    @Test
    void naiveListingRunsOneQueryPerRow() {
        seed(10);
        stats().clear();
        tx.executeWithoutResult(status -> {
            List<Feedback> rows = feedback.findByBusinessIdOrderByCreatedAtDescIdDesc(acme.getId(), PageRequest.of(0, 10));
            rows.forEach(f -> f.getTags().size()); // touching the lazy collection triggers one select per row
        });
        assertThat(stats().getPrepareStatementCount()).isEqualTo(11L); // 1 listing + 10 tag selects
    }

    @Test
    void tagLoadingIsConstantWhateverTheRowCount() {
        seed(40);
        var analyst = user("acme-analyst"); // looked up before counting starts
        stats().clear();
        List<Feedback> rows = tx.execute(status -> service.recentWithTags(analyst, 40)
                .stream().peek(f -> f.getTags().size()).toList());
        assertThat(rows).hasSize(40);
        assertThat(rows.get(0).getTags()).hasSize(2);
        // 2 statements: the id page, then a single join fetch. Not 41.
        assertThat(stats().getPrepareStatementCount()).isEqualTo(2L);
    }
}
