package dev.dipak.feedback.agent;

import java.util.List;

/**
 * One conversation turn. {@code role} is "user", "assistant" or "tool". An assistant turn may carry tool calls;
 * a tool turn answers one earlier call through {@code toolCallId}.
 */
public record Message(String role, String text, List<ToolCall> toolCalls, String toolCallId) {
    public static Message user(String text) { return new Message("user", text, List.of(), null); }

    public static Message assistant(String text, List<ToolCall> calls) { return new Message("assistant", text, calls, null); }

    public static Message toolResult(String toolCallId, String text) { return new Message("tool", text, List.of(), toolCallId); }
}
