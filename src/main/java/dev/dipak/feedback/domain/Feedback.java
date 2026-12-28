package dev.dipak.feedback.domain;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.LinkedHashSet;
import java.util.Set;

@Entity
@Table(name = "feedback")
public class Feedback {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "business_id")
    private Business business;

    @Column(nullable = false, length = 80)
    private String author;

    @Column(nullable = false)
    private int rating;

    @Column(nullable = false, length = 2000)
    private String body;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private Sentiment sentiment;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    // Lazy on purpose: listing code must fetch tags explicitly (see FeedbackRepository and NPlusOneTest).
    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(name = "feedback_tag", joinColumns = @JoinColumn(name = "feedback_id"))
    @Column(name = "tag", length = 40)
    private Set<String> tags = new LinkedHashSet<>();

    protected Feedback() {}

    public Feedback(Business business, String author, int rating, String body, Sentiment sentiment,
                    Instant createdAt, Set<String> tags) {
        this.business = business;
        this.author = author;
        this.rating = rating;
        this.body = body;
        this.sentiment = sentiment;
        this.createdAt = createdAt;
        this.tags = new LinkedHashSet<>(tags);
    }

    public Long getId() { return id; }
    public Business getBusiness() { return business; }
    public String getAuthor() { return author; }
    public int getRating() { return rating; }
    public String getBody() { return body; }
    public Sentiment getSentiment() { return sentiment; }
    public Instant getCreatedAt() { return createdAt; }
    public Set<String> getTags() { return tags; }
}
