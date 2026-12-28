package dev.dipak.feedback.agent;

import dev.dipak.feedback.security.CurrentUser;

/** Handed to every tool. The business scope is fixed here by the server; the model cannot change it. */
public record ToolContext(CurrentUser user) {}
