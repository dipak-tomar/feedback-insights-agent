package dev.dipak.feedback.agent;

import java.util.List;

/** The only thing the agent loop needs from a model provider. */
public interface ChatModel {
    ModelTurn next(String system, List<Message> messages, List<ToolSpec> tools);
}
