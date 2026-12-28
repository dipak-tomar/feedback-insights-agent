package dev.dipak.feedback.domain;

import jakarta.persistence.*;

import java.time.Instant;

/** A consequential tool call proposed by the agent. Nothing runs until a manager approves it. */
@Entity
@Table(name = "pending_action")
public class PendingAction {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "business_id", nullable = false)
    private Long businessId;

    @Column(nullable = false, length = 60)
    private String tool;

    @Column(nullable = false, length = 2000)
    private String arguments;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 12)
    private ActionStatus status = ActionStatus.PENDING;

    @Column(name = "requested_by", nullable = false, length = 60)
    private String requestedBy;

    @Column(name = "decided_by", length = 60)
    private String decidedBy;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "decided_at")
    private Instant decidedAt;

    @Column(length = 500)
    private String result;

    protected PendingAction() {}

    public PendingAction(Long businessId, String tool, String arguments, String requestedBy) {
        this.businessId = businessId;
        this.tool = tool;
        this.arguments = arguments;
        this.requestedBy = requestedBy;
    }

    public void decide(ActionStatus status, String decidedBy, String result) {
        this.status = status;
        this.decidedBy = decidedBy;
        this.decidedAt = Instant.now();
        this.result = result == null ? null : result.substring(0, Math.min(500, result.length()));
    }

    public Long getId() { return id; }
    public Long getBusinessId() { return businessId; }
    public String getTool() { return tool; }
    public String getArguments() { return arguments; }
    public ActionStatus getStatus() { return status; }
    public String getRequestedBy() { return requestedBy; }
    public String getDecidedBy() { return decidedBy; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getDecidedAt() { return decidedAt; }
    public String getResult() { return result; }
}
