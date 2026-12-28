package dev.dipak.feedback.agent;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A deterministic stand-in for a model, used by default so the service runs and tests pass offline.
 * It follows a fixed plan chosen by keywords in the question. It is NOT an LLM; switch to
 * {@code agent.model=anthropic} for a real one.
 */
@Component
@ConditionalOnProperty(name = "agent.model", havingValue = "scripted", matchIfMissing = true)
public class ScriptedChatModel implements ChatModel {
    private static final Pattern RESULT = Pattern.compile("<tool_result[^>]*>(.*)</tool_result>", Pattern.DOTALL);
    private final ObjectMapper mapper;

    public ScriptedChatModel(ObjectMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public ModelTurn next(String system, List<Message> messages, List<ToolSpec> tools) {
        String question = messages.get(0).text().toLowerCase(Locale.ROOT);
        int toolTurns = (int) messages.stream().filter(m -> m.role().equals("tool")).count();
        String lastResult = toolTurns == 0 ? "" : messages.get(messages.size() - 1).text();

        if (question.contains("sentiment") || question.contains("breakdown")) {
            return toolTurns == 0 ? call("sentiment_breakdown", "{}")
                    : done("Sentiment breakdown: " + payload(lastResult));
        }
        if (question.contains("follow up") || question.contains("follow-up")) {
            return switch (toolTurns) {
                case 0 -> call("search_feedback", "{\"max_rating\":2,\"limit\":3}");
                case 1 -> {
                    JsonNode first = firstItem(lastResult);
                    if (first == null) yield done("No low-rated feedback found, so there is nothing to follow up.");
                    yield call(CreateFollowUpTaskTool.NAME, mapper.createObjectNode()
                            .put("feedback_id", first.get("id").asLong())
                            .put("note", "Follow up with the customer about a " + first.get("rating").asInt() + "-star review.")
                            .toString());
                }
                default -> done("I proposed a follow-up task. It is waiting for a manager to approve it: " + payload(lastResult));
            };
        }
        if (toolTurns == 0) {
            return call("search_feedback", mapper.createObjectNode().put("limit", 5).toString());
        }
        JsonNode items = parse(payload(lastResult));
        return done("Found " + (items != null && items.isArray() ? items.size() : 0) + " recent feedback items.");
    }

    private ModelTurn call(String tool, String json) {
        try {
            return new ModelTurn(null, List.of(new ToolCall("call_" + tool, tool, mapper.readTree(json))));
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private static ModelTurn done(String text) { return new ModelTurn(text, List.of()); }

    private static String payload(String wrapped) {
        Matcher m = RESULT.matcher(wrapped);
        return m.find() ? m.group(1) : wrapped;
    }

    private JsonNode parse(String json) {
        try {
            return mapper.readTree(json);
        } catch (Exception e) {
            return null;
        }
    }

    private JsonNode firstItem(String wrapped) {
        JsonNode items = parse(payload(wrapped));
        return items != null && items.isArray() && !items.isEmpty() ? items.get(0) : null;
    }
}
