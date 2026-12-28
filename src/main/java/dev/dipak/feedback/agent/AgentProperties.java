package dev.dipak.feedback.agent;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

@ConfigurationProperties(prefix = "agent")
public record AgentProperties(
        @DefaultValue("scripted") String model,
        @DefaultValue("6") int maxSteps,
        @DefaultValue("4000") int maxToolResultChars,
        Anthropic anthropic) {

    public record Anthropic(
            @DefaultValue("https://api.anthropic.com") String baseUrl,
            @DefaultValue("claude-sonnet-5-6") String model,
            String apiKey,
            @DefaultValue("1024") int maxTokens) {}
}
