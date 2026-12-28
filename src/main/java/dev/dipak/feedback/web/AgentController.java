package dev.dipak.feedback.web;

import dev.dipak.feedback.agent.AgentAnswer;
import dev.dipak.feedback.agent.AgentService;
import dev.dipak.feedback.security.CurrentUser;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/agent")
public class AgentController {
    public record AskRequest(@NotBlank @Size(max = 500) String question) {}

    private final AgentService agent;

    public AgentController(AgentService agent) {
        this.agent = agent;
    }

    @PostMapping("/ask")
    AgentAnswer ask(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody AskRequest request) {
        return agent.ask(CurrentUser.from(jwt), request.question());
    }
}
