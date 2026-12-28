package dev.dipak.feedback.agent;

import java.util.List;

public record AgentAnswer(String text, String stopReason, int steps, List<CallSummary> toolCalls, List<Long> pendingActionIds) {
    public record CallSummary(String tool, String outcome) {}
}
