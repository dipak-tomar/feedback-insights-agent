package dev.dipak.feedback.domain;

import jakarta.persistence.*;

import java.time.Instant;

/** Audit record of every tool call the agent attempted, including rejected ones. */
@Entity
@Table(name = "tool_call_log")
public class ToolCallLog {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "business_id", nullable = false)
    private Long businessId;

    @Column(nullable = false, length = 60)
    private String username;

    @Column(nullable = false, length = 60)
    private String tool;

    @Column(nullable = false, length = 2000)
    private String arguments;

    @Column(nullable = false, length = 20)
    private String outcome;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected ToolCallLog() {}

    public ToolCallLog(Long businessId, String username, String tool, String arguments, String outcome) {
        this.businessId = businessId;
        this.username = username;
        this.tool = tool;
        this.arguments = arguments.length() > 2000 ? arguments.substring(0, 2000) : arguments;
        this.outcome = outcome;
    }

    public Long getId() { return id; }
    public Long getBusinessId() { return businessId; }
    public String getUsername() { return username; }
    public String getTool() { return tool; }
    public String getArguments() { return arguments; }
    public String getOutcome() { return outcome; }
}
