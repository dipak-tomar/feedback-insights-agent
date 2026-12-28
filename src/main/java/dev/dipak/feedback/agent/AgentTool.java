package dev.dipak.feedback.agent;

import com.fasterxml.jackson.databind.JsonNode;

public interface AgentTool {
    ToolSpec spec();

    /** Tools that change state are never run by the agent loop; they are queued for a manager. */
    boolean requiresApproval();

    /** Runs the tool. Input has already passed schema validation. */
    String execute(ToolContext context, JsonNode input);

    default String name() { return spec().name(); }
}
