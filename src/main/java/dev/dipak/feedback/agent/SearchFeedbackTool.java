package dev.dipak.feedback.agent;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import dev.dipak.feedback.domain.Feedback;
import dev.dipak.feedback.service.FeedbackService;
import org.springframework.stereotype.Component;

@Component
public class SearchFeedbackTool implements AgentTool {
    private static final ToolSpec SPEC = new ToolSpec("search_feedback",
            "Search this business's customer feedback by text and/or maximum star rating. Returns at most 10 items, newest first.",
            Schemas.parse("""
                    {"type":"object","additionalProperties":false,
                     "properties":{
                       "text":{"type":"string","maxLength":100},
                       "max_rating":{"type":"integer","minimum":1,"maximum":5},
                       "limit":{"type":"integer","minimum":1,"maximum":10}}}
                    """));

    private final FeedbackService feedback;
    private final ObjectMapper mapper;

    public SearchFeedbackTool(FeedbackService feedback, ObjectMapper mapper) {
        this.feedback = feedback;
        this.mapper = mapper;
    }

    @Override public ToolSpec spec() { return SPEC; }

    @Override public boolean requiresApproval() { return false; }

    @Override
    public String execute(ToolContext context, JsonNode input) {
        Integer maxRating = input.hasNonNull("max_rating") ? input.get("max_rating").asInt() : null;
        String text = input.hasNonNull("text") ? input.get("text").asText() : null;
        int limit = input.hasNonNull("limit") ? input.get("limit").asInt() : 5;
        ArrayNode items = mapper.createArrayNode();
        for (Feedback f : feedback.search(context.user(), maxRating, text, 0, limit).getContent()) {
            ObjectNode item = items.addObject();
            item.put("id", f.getId());
            item.put("rating", f.getRating());
            item.put("sentiment", f.getSentiment().name());
            item.put("text", f.getBody());
        }
        return items.toString();
    }
}
