package dev.dipak.feedback.agent;

import com.fasterxml.jackson.databind.JsonNode;

public record ToolCall(String id, String name, JsonNode input) {}
