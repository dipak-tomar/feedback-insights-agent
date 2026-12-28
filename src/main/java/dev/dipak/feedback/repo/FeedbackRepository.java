package dev.dipak.feedback.repo;

import dev.dipak.feedback.domain.Feedback;
import dev.dipak.feedback.domain.Sentiment;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface FeedbackRepository extends JpaRepository<Feedback, Long> {

    /** Every read is scoped by business id, so callers cannot reach another tenant's rows. */
    Optional<Feedback> findByIdAndBusinessId(Long id, Long businessId);

    @Query("""
            select f from Feedback f
            where f.business.id = :businessId
              and f.rating <= :maxRating
              and lower(f.body) like :pattern escape '!'
            order by f.createdAt desc, f.id desc
            """)
    Page<Feedback> search(@Param("businessId") Long businessId, @Param("maxRating") int maxRating,
                          @Param("pattern") String pattern, Pageable pageable);

    /** Naive listing. Reading {@code getTags()} on each row costs one extra query per row (N+1). */
    List<Feedback> findByBusinessIdOrderByCreatedAtDescIdDesc(Long businessId, Pageable pageable);

    /** Step 1 of the two-query pattern: page the ids only, so the limit is applied in SQL. */
    @Query("select f.id from Feedback f where f.business.id = :businessId order by f.createdAt desc, f.id desc")
    List<Long> recentIds(@Param("businessId") Long businessId, Pageable pageable);

    /** Step 2: load those rows with their tags in a single join fetch. */
    @Query("select distinct f from Feedback f left join fetch f.tags where f.id in :ids order by f.createdAt desc, f.id desc")
    List<Feedback> findWithTags(@Param("ids") Collection<Long> ids);

    @Query("select f.sentiment as sentiment, count(f) as total from Feedback f where f.business.id = :businessId group by f.sentiment")
    List<SentimentCount> countBySentiment(@Param("businessId") Long businessId);

    interface SentimentCount {
        Sentiment getSentiment();
        long getTotal();
    }
}
