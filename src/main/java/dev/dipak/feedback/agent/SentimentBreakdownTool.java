package dev.dipak.feedback.agent;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import dev.dipak.feedback.service.FeedbackService;
import org.springframework.stereotype.Component;

@Component
public class SentimentBreakdownTool implements AgentTool {
    private static final ToolSpec SPEC = new ToolSpec("sentiment_breakdown",
            "Count this business's feedback by sentiment (POSITIVE, NEUTRAL, NEGATIVE).",
            Schemas.parse("{\"type\":\"object\",\"additionalProperties\":false,\"properties\":{}}"));

    private final FeedbackService feedback;
    private final ObjectMapper mapper;

    public SentimentBreakdownTool(FeedbackService feedback, ObjectMapper mapper) {
        this.feedback = feedback;
        this.mapper = mapper;
    }

    @Override public ToolSpec spec() { return SPEC; }

    @Override public boolean requiresApproval() { return false; }

    @Override
    public String execute(ToolContext context, JsonNode input) {
        return mapper.valueToTree(feedback.sentimentBreakdown(context.user())).toString();
    }
}
