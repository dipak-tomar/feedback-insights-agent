package dev.dipak.feedback.domain;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "followup_task")
public class FollowUpTask {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "business_id", nullable = false)
    private Long businessId;

    @Column(name = "feedback_id", nullable = false)
    private Long feedbackId;

    @Column(nullable = false, length = 500)
    private String note;

    @Column(name = "created_by", nullable = false, length = 60)
    private String createdBy;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected FollowUpTask() {}

    public FollowUpTask(Long businessId, Long feedbackId, String note, String createdBy) {
        this.businessId = businessId;
        this.feedbackId = feedbackId;
        this.note = note;
        this.createdBy = createdBy;
    }

    public Long getId() { return id; }
    public Long getBusinessId() { return businessId; }
    public Long getFeedbackId() { return feedbackId; }
    public String getNote() { return note; }
    public String getCreatedBy() { return createdBy; }
}
