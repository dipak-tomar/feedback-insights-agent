package dev.dipak.feedback.agent;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

/**
 * Calls the Anthropic Messages API with tool use. Covered by tests against a local stub server that
 * returns canned responses; it has not been run against the live API in this repository.
 */
@Component
@ConditionalOnProperty(name = "agent.model", havingValue = "anthropic")
public class AnthropicChatModel implements ChatModel {
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
    private final AgentProperties.Anthropic cfg;
    private final ObjectMapper mapper;

    public AnthropicChatModel(AgentProperties props, ObjectMapper mapper) {
        this.cfg = props.anthropic();
        this.mapper = mapper;
        if (cfg.apiKey() == null || cfg.apiKey().isBlank()) {
            throw new IllegalStateException("agent.model=anthropic needs ANTHROPIC_API_KEY");
        }
    }

    @Override
    public ModelTurn next(String system, List<Message> messages, List<ToolSpec> tools) {
        try {
            HttpRequest request = HttpRequest.newBuilder(URI.create(cfg.baseUrl() + "/v1/messages"))
                    .timeout(Duration.ofSeconds(60))
                    .header("content-type", "application/json")
                    .header("x-api-key", cfg.apiKey())
                    .header("anthropic-version", "2023-06-01")
                    .POST(HttpRequest.BodyPublishers.ofString(buildBody(system, messages, tools).toString()))
                    .build();
            HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() / 100 != 2) {
                throw new IllegalStateException("Anthropic API returned HTTP " + response.statusCode());
            }
            return parse(mapper.readTree(response.body()));
        } catch (IOException e) {
            throw new IllegalStateException("Anthropic call failed: " + e.getMessage(), e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("interrupted", e);
        }
    }

    ObjectNode buildBody(String system, List<Message> messages, List<ToolSpec> tools) {
        ObjectNode body = mapper.createObjectNode();
        body.put("model", cfg.model());
        body.put("max_tokens", cfg.maxTokens());
        body.put("system", system);
        ArrayNode toolsNode = body.putArray("tools");
        for (ToolSpec t : tools) {
            toolsNode.addObject().put("name", t.name()).put("description", t.description()).set("input_schema", t.inputSchema());
        }
        ArrayNode out = body.putArray("messages");
        List<Message> toolResults = new ArrayList<>();
        for (Message m : messages) {
            if (m.role().equals("tool")) {
                toolResults.add(m);
                continue;
            }
            flush(out, toolResults);
            ObjectNode node = out.addObject().put("role", m.role());
            ArrayNode content = node.putArray("content");
            if (m.text() != null && !m.text().isBlank()) content.addObject().put("type", "text").put("text", m.text());
            for (ToolCall c : m.toolCalls()) {
                content.addObject().put("type", "tool_use").put("id", c.id()).put("name", c.name()).set("input", c.input());
            }
        }
        flush(out, toolResults);
        return body;
    }

    /** Anthropic wants every result for an assistant turn together, in the next user message. */
    private void flush(ArrayNode out, List<Message> toolResults) {
        if (toolResults.isEmpty()) return;
        ArrayNode content = out.addObject().put("role", "user").putArray("content");
        for (Message r : toolResults) {
            content.addObject().put("type", "tool_result").put("tool_use_id", r.toolCallId()).put("content", r.text());
        }
        toolResults.clear();
    }

    ModelTurn parse(JsonNode response) {
        StringBuilder text = new StringBuilder();
        List<ToolCall> calls = new ArrayList<>();
        for (JsonNode block : response.path("content")) {
            switch (block.path("type").asText()) {
                case "text" -> text.append(block.path("text").asText());
                case "tool_use" -> calls.add(new ToolCall(block.path("id").asText(), block.path("name").asText(), block.path("input")));
                default -> { }
            }
        }
        return new ModelTurn(text.toString(), calls);
    }
}
