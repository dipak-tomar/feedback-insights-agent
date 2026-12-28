package dev.dipak.feedback.agent;

import java.util.List;

/** What the model produced in one step: text, tool calls, or both. */
public record ModelTurn(String text, List<ToolCall> toolCalls) {
    public boolean wantsTools() { return toolCalls != null && !toolCalls.isEmpty(); }
}
