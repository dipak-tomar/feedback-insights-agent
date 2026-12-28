package dev.dipak.feedback.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import dev.dipak.feedback.agent.AgentTool;
import dev.dipak.feedback.agent.ToolContext;
import dev.dipak.feedback.domain.ActionStatus;
import dev.dipak.feedback.domain.PendingAction;
import dev.dipak.feedback.repo.PendingActionRepository;
import dev.dipak.feedback.security.CurrentUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Managers decide on actions the agent proposed. Approval is the only path that runs a state-changing tool. */
@Service
public class ApprovalService {
    private final PendingActionRepository actions;
    private final Map<String, AgentTool> tools = new HashMap<>();
    private final ObjectMapper mapper;

    public ApprovalService(PendingActionRepository actions, List<AgentTool> toolList, ObjectMapper mapper) {
        this.actions = actions;
        toolList.forEach(t -> tools.put(t.name(), t));
        this.mapper = mapper;
    }

    @Transactional(readOnly = true)
    public List<PendingAction> list(CurrentUser user, ActionStatus status) {
        return status == null
                ? actions.findByBusinessIdOrderByIdDesc(user.businessId())
                : actions.findByBusinessIdAndStatusOrderByIdDesc(user.businessId(), status);
    }

    @Transactional
    public PendingAction approve(CurrentUser manager, long id) {
        PendingAction action = load(manager, id);
        AgentTool tool = tools.get(action.getTool());
        try {
            JsonNode input = mapper.readTree(action.getArguments());
            action.decide(ActionStatus.APPROVED, manager.username(), tool.execute(new ToolContext(manager), input));
        } catch (Exception e) {
            // Includes a model-proposed id that belongs to another business: the tool refuses it here.
            action.decide(ActionStatus.FAILED, manager.username(), "execution refused: " + e.getMessage());
        }
        return actions.save(action);
    }

    @Transactional
    public PendingAction reject(CurrentUser manager, long id) {
        PendingAction action = load(manager, id);
        action.decide(ActionStatus.REJECTED, manager.username(), null);
        return actions.save(action);
    }

    private PendingAction load(CurrentUser manager, long id) {
        PendingAction action = actions.lockByIdAndBusinessId(id, manager.businessId())
                .orElseThrow(() -> new NotFoundException("action " + id + " not found"));
        if (action.getStatus() != ActionStatus.PENDING) {
            throw new IllegalStateException("action " + id + " was already " + action.getStatus());
        }
        return action;
    }
}
