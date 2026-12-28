package dev.dipak.feedback.web;

import dev.dipak.feedback.domain.ActionStatus;
import dev.dipak.feedback.domain.PendingAction;
import dev.dipak.feedback.security.CurrentUser;
import dev.dipak.feedback.service.ApprovalService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/approvals")
public class ApprovalController {
    public record ActionView(Long id, String tool, String arguments, ActionStatus status, String requestedBy,
                             String decidedBy, String result) {
        static ActionView of(PendingAction a) {
            return new ActionView(a.getId(), a.getTool(), a.getArguments(), a.getStatus(), a.getRequestedBy(),
                    a.getDecidedBy(), a.getResult());
        }
    }

    private final ApprovalService approvals;

    public ApprovalController(ApprovalService approvals) {
        this.approvals = approvals;
    }

    @GetMapping
    @PreAuthorize("hasRole('MANAGER')")
    List<ActionView> list(@AuthenticationPrincipal Jwt jwt, @RequestParam(required = false) ActionStatus status) {
        return approvals.list(CurrentUser.from(jwt), status).stream().map(ActionView::of).toList();
    }

    @PostMapping("/{id}/approve")
    @PreAuthorize("hasRole('MANAGER')")
    ActionView approve(@AuthenticationPrincipal Jwt jwt, @PathVariable long id) {
        return ActionView.of(approvals.approve(CurrentUser.from(jwt), id));
    }

    @PostMapping("/{id}/reject")
    @PreAuthorize("hasRole('MANAGER')")
    ActionView reject(@AuthenticationPrincipal Jwt jwt, @PathVariable long id) {
        return ActionView.of(approvals.reject(CurrentUser.from(jwt), id));
    }
}
