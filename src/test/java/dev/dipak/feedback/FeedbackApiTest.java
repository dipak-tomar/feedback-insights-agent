package dev.dipak.feedback;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class FeedbackApiTest extends IntegrationTestBase {

    @Test
    void createValidatesInputAndClassifiesSentiment() throws Exception {
        String token = token("acme-analyst");
        mvc.perform(bearer(post("/api/feedback"), token).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"author\":\"sam\",\"rating\":1,\"body\":\"Rude staff, want a refund\",\"tags\":[\"service\"]}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.sentiment").value("NEGATIVE"))
                .andExpect(jsonPath("$.tags[0]").value("service"));
        mvc.perform(bearer(post("/api/feedback"), token).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"author\":\"sam\",\"rating\":9,\"body\":\"x\"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(bearer(post("/api/feedback"), token).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"author\":\"\",\"rating\":3,\"body\":\"\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void threeStarReviewsUseWordsToPickSentiment() throws Exception {
        String token = token("acme-analyst");
        mvc.perform(bearer(post("/api/feedback"), token).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"author\":\"a\",\"rating\":3,\"body\":\"Friendly staff and fast service\"}"))
                .andExpect(jsonPath("$.sentiment").value("POSITIVE"));
        mvc.perform(bearer(post("/api/feedback"), token).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"author\":\"a\",\"rating\":3,\"body\":\"Average. Nothing to report.\"}"))
                .andExpect(jsonPath("$.sentiment").value("NEUTRAL"));
    }

    @Test
    void searchFiltersByRatingAndTextAndPages() throws Exception {
        addFeedback(acme, 1, "Cold soup");
        addFeedback(acme, 2, "Slow waiter");
        addFeedback(acme, 5, "Great soup");
        String token = token("acme-analyst");
        mvc.perform(bearer(get("/api/feedback?maxRating=2"), token))
                .andExpect(jsonPath("$.items", hasSize(2)))
                .andExpect(jsonPath("$.total").value(2));
        mvc.perform(bearer(get("/api/feedback?text=SOUP"), token))
                .andExpect(jsonPath("$.items", hasSize(2)));
        mvc.perform(bearer(get("/api/feedback?size=1&page=1"), token))
                .andExpect(jsonPath("$.items", hasSize(1)))
                .andExpect(jsonPath("$.total").value(3));
    }

    @Test
    void usersOnlySeeTheirOwnBusinessFeedback() throws Exception {
        addFeedback(acme, 1, "Acme secret complaint");
        addFeedback(globex, 1, "Globex complaint");
        mvc.perform(bearer(get("/api/feedback"), token("globex-analyst")))
                .andExpect(jsonPath("$.items", hasSize(1)))
                .andExpect(jsonPath("$.items[0].body").value("Globex complaint"));
        mvc.perform(bearer(get("/api/feedback/recent"), token("globex-analyst")))
                .andExpect(jsonPath("$", hasSize(1)));
        mvc.perform(bearer(get("/api/feedback/sentiment"), token("globex-analyst")))
                .andExpect(jsonPath("$.NEGATIVE").value(1));
    }

    @Test
    void sentimentBreakdownCountsEveryBucket() throws Exception {
        addFeedback(acme, 5, "a");
        addFeedback(acme, 4, "b");
        addFeedback(acme, 3, "c");
        mvc.perform(bearer(get("/api/feedback/sentiment"), token("acme-analyst")))
                .andExpect(jsonPath("$.POSITIVE").value(2))
                .andExpect(jsonPath("$.NEUTRAL").value(1))
                .andExpect(jsonPath("$.NEGATIVE").value(0));
    }
}
