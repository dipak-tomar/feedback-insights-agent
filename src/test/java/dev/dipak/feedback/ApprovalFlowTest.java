package dev.dipak.feedback;

import dev.dipak.feedback.domain.Feedback;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.assertj.core.api.Assertions.assertThat;

/** The default scripted model, driven over HTTP the way a client would. */
class ApprovalFlowTest extends IntegrationTestBase {

    @Test
    void askQueueApproveCreatesTheTask() throws Exception {
        Feedback bad = addFeedback(acme, 1, "Cold food and rude waiter");
        addFeedback(acme, 5, "Lovely");
        String analyst = token("acme-analyst");
        String manager = token("acme-manager");

        mvc.perform(bearer(post("/api/agent/ask"), analyst).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"question\":\"Please follow up with unhappy customers\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stopReason").value("answered"))
                .andExpect(jsonPath("$.toolCalls[0].tool").value("search_feedback"))
                .andExpect(jsonPath("$.toolCalls[1].outcome").value("queued"))
                .andExpect(jsonPath("$.pendingActionIds", hasSize(1)));
        assertThat(tasks.findAll()).isEmpty();

        mvc.perform(bearer(get("/api/approvals?status=PENDING"), manager))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].tool").value("create_followup_task"));
        long id = pending.findAll().get(0).getId();

        // a manager at the other business cannot even see it
        mvc.perform(bearer(post("/api/approvals/" + id + "/approve"), token("globex-manager")))
                .andExpect(status().isNotFound());
        mvc.perform(bearer(post("/api/approvals/" + id + "/approve"), manager))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"));
        assertThat(tasks.findByBusinessId(acme.getId())).hasSize(1);
        assertThat(tasks.findByBusinessId(acme.getId()).get(0).getFeedbackId()).isEqualTo(bad.getId());

        mvc.perform(bearer(post("/api/approvals/" + id + "/approve"), manager)).andExpect(status().isConflict());
    }

    @Test
    void twoManagersApprovingTheSameActionCreateExactlyOneTask() throws Exception {
        Feedback bad = addFeedback(acme, 1, "Rude");
        var action = pending.save(new dev.dipak.feedback.domain.PendingAction(acme.getId(), "create_followup_task",
                "{\"feedback_id\":" + bad.getId() + ",\"note\":\"once\"}", "acme-analyst"));
        String manager = token("acme-manager");
        var pool = java.util.concurrent.Executors.newFixedThreadPool(2);
        var start = new java.util.concurrent.CountDownLatch(1);
        java.util.List<java.util.concurrent.Future<Integer>> results = new java.util.ArrayList<>();
        for (int i = 0; i < 2; i++) {
            results.add(pool.submit(() -> {
                start.await();
                return mvc.perform(bearer(post("/api/approvals/" + action.getId() + "/approve"), manager))
                        .andReturn().getResponse().getStatus();
            }));
        }
        start.countDown();
        java.util.List<Integer> statuses = new java.util.ArrayList<>();
        for (var f : results) statuses.add(f.get(20, java.util.concurrent.TimeUnit.SECONDS));
        pool.shutdown();
        assertThat(statuses).containsExactlyInAnyOrder(200, 409);
        assertThat(tasks.findAll()).hasSize(1);
    }

    @Test
    void rejectingLeavesNoTask() throws Exception {
        addFeedback(acme, 2, "Slow");
        mvc.perform(bearer(post("/api/agent/ask"), token("acme-analyst")).contentType(MediaType.APPLICATION_JSON)
                .content("{\"question\":\"follow up on the worst reviews\"}")).andExpect(status().isOk());
        long id = pending.findAll().get(0).getId();
        mvc.perform(bearer(post("/api/approvals/" + id + "/reject"), token("acme-manager")))
                .andExpect(jsonPath("$.status").value("REJECTED"));
        assertThat(tasks.findAll()).isEmpty();
    }

    @Test
    void sentimentQuestionNeedsNoApproval() throws Exception {
        addFeedback(acme, 5, "a");
        mvc.perform(bearer(post("/api/agent/ask"), token("acme-analyst")).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"question\":\"What is our sentiment breakdown?\"}"))
                .andExpect(jsonPath("$.text").value(org.hamcrest.Matchers.containsString("POSITIVE")))
                .andExpect(jsonPath("$.pendingActionIds", hasSize(0)));
    }

    @Test
    void askRejectsBlankOrOversizedQuestions() throws Exception {
        String t = token("acme-analyst");
        mvc.perform(bearer(post("/api/agent/ask"), t).contentType(MediaType.APPLICATION_JSON).content("{\"question\":\"\"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(bearer(post("/api/agent/ask"), t).contentType(MediaType.APPLICATION_JSON)
                .content("{\"question\":\"" + "x".repeat(501) + "\"}")).andExpect(status().isBadRequest());
    }
}
