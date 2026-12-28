package dev.dipak.feedback.agent;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Runs the real HTTP client against a local stub that returns canned Messages API responses. */
class AnthropicChatModelTest {
    private static final ObjectMapper M = new ObjectMapper();
    private HttpServer server;
    private final AtomicReference<String> body = new AtomicReference<>();
    private final AtomicReference<String> apiKey = new AtomicReference<>();
    private final AtomicReference<String> version = new AtomicReference<>();
    private volatile int status = 200;
    private volatile String reply = "{}";

    @BeforeEach
    void start() throws Exception {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/v1/messages", exchange -> {
            body.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            apiKey.set(exchange.getRequestHeaders().getFirst("x-api-key"));
            version.set(exchange.getRequestHeaders().getFirst("anthropic-version"));
            byte[] out = reply.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("content-type", "application/json");
            exchange.sendResponseHeaders(status, out.length);
            exchange.getResponseBody().write(out);
            exchange.close();
        });
        server.start();
    }

    @AfterEach
    void stop() { server.stop(0); }

    private AnthropicChatModel model() {
        var cfg = new AgentProperties.Anthropic("http://127.0.0.1:" + server.getAddress().getPort(), "test-model", "sk-test", 256);
        return new AnthropicChatModel(new AgentProperties("anthropic", 6, 4000, cfg), M);
    }

    private static JsonNode j(String json) throws Exception { return M.readTree(json); }

    @Test
    void sendsToolsAndHeadersAndParsesToolUse() throws Exception {
        reply = """
                {"content":[{"type":"text","text":"Let me look."},
                            {"type":"tool_use","id":"tu_1","name":"search_feedback","input":{"max_rating":2}}],
                 "stop_reason":"tool_use"}""";
        ToolSpec spec = new ToolSpec("search_feedback", "search", j("{\"type\":\"object\",\"properties\":{}}"));
        ModelTurn turn = model().next("be careful", List.of(Message.user("any problems?")), List.of(spec));

        assertThat(turn.text()).isEqualTo("Let me look.");
        assertThat(turn.toolCalls()).hasSize(1);
        assertThat(turn.toolCalls().get(0).name()).isEqualTo("search_feedback");
        assertThat(turn.toolCalls().get(0).input().get("max_rating").asInt()).isEqualTo(2);

        assertThat(apiKey.get()).isEqualTo("sk-test");
        assertThat(version.get()).isEqualTo("2023-06-01");
        JsonNode sent = j(body.get());
        assertThat(sent.get("model").asText()).isEqualTo("test-model");
        assertThat(sent.get("system").asText()).isEqualTo("be careful");
        assertThat(sent.get("tools").get(0).get("name").asText()).isEqualTo("search_feedback");
        assertThat(sent.get("tools").get(0).has("input_schema")).isTrue();
        assertThat(sent.get("messages").get(0).get("content").get(0).get("text").asText()).isEqualTo("any problems?");
    }

    @Test
    void groupsToolResultsIntoOneUserMessageAfterTheAssistantTurn() throws Exception {
        reply = "{\"content\":[{\"type\":\"text\",\"text\":\"done\"}]}";
        List<ToolCall> calls = List.of(new ToolCall("a", "t1", j("{}")), new ToolCall("b", "t2", j("{}")));
        model().next("s", List.of(Message.user("q"), Message.assistant(null, calls),
                Message.toolResult("a", "r1"), Message.toolResult("b", "r2")), List.of());
        JsonNode messages = j(body.get()).get("messages");
        assertThat(messages).hasSize(3);
        assertThat(messages.get(1).get("role").asText()).isEqualTo("assistant");
        assertThat(messages.get(1).get("content").get(0).get("type").asText()).isEqualTo("tool_use");
        JsonNode results = messages.get(2);
        assertThat(results.get("role").asText()).isEqualTo("user");
        assertThat(results.get("content")).hasSize(2);
        assertThat(results.get("content").get(1).get("tool_use_id").asText()).isEqualTo("b");
    }

    @Test
    void httpErrorsBecomeExceptionsTheAgentLoopHandles() {
        status = 529;
        reply = "{\"error\":{\"type\":\"overloaded_error\"}}";
        assertThatThrownBy(() -> model().next("s", List.of(Message.user("q")), List.of()))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("529");
    }

    @Test
    void refusesToStartWithoutAnApiKey() {
        var cfg = new AgentProperties.Anthropic("http://x", "m", "", 10);
        assertThatThrownBy(() -> new AnthropicChatModel(new AgentProperties("anthropic", 6, 4000, cfg), M))
                .hasMessageContaining("ANTHROPIC_API_KEY");
    }
}
