package dev.dipak.feedback.agent;

import com.fasterxml.jackson.databind.JsonNode;
import dev.dipak.feedback.domain.FollowUpTask;
import dev.dipak.feedback.repo.FeedbackRepository;
import dev.dipak.feedback.repo.FollowUpTaskRepository;
import org.springframework.stereotype.Component;

/**
 * The one tool that changes state. The agent can only propose it; {@code execute} runs when a manager approves,
 * and it re-checks that the feedback belongs to the approver's business, whatever the model asked for.
 */
@Component
public class CreateFollowUpTaskTool implements AgentTool {
    public static final String NAME = "create_followup_task";

    private static final ToolSpec SPEC = new ToolSpec(NAME,
            "Propose a follow-up task for one feedback item. It is queued for a manager to approve and is not created immediately.",
            Schemas.parse("""
                    {"type":"object","additionalProperties":false,"required":["feedback_id","note"],
                     "properties":{
                       "feedback_id":{"type":"integer","minimum":1},
                       "note":{"type":"string","maxLength":500}}}
                    """));

    private final FeedbackRepository feedback;
    private final FollowUpTaskRepository tasks;

    public CreateFollowUpTaskTool(FeedbackRepository feedback, FollowUpTaskRepository tasks) {
        this.feedback = feedback;
        this.tasks = tasks;
    }

    @Override public ToolSpec spec() { return SPEC; }

    @Override public boolean requiresApproval() { return true; }

    @Override
    public String execute(ToolContext context, JsonNode input) {
        long feedbackId = input.get("feedback_id").asLong();
        feedback.findByIdAndBusinessId(feedbackId, context.user().businessId())
                .orElseThrow(() -> new IllegalArgumentException("feedback " + feedbackId + " not found in this business"));
        FollowUpTask task = tasks.save(new FollowUpTask(context.user().businessId(), feedbackId,
                input.get("note").asText(), context.user().username()));
        return "created follow-up task " + task.getId() + " for feedback " + feedbackId;
    }
}
