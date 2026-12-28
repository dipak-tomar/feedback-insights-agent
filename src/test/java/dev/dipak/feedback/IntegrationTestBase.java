package dev.dipak.feedback;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import dev.dipak.feedback.domain.*;
import dev.dipak.feedback.repo.*;
import dev.dipak.feedback.security.CurrentUser;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.time.Instant;
import java.util.Set;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public abstract class IntegrationTestBase {
    protected static final String PASSWORD = "test-pass-123";

    @Autowired protected MockMvc mvc;
    @Autowired protected ObjectMapper mapper;
    @Autowired protected PasswordEncoder encoder;
    @Autowired protected BusinessRepository businesses;
    @Autowired protected AppUserRepository users;
    @Autowired protected FeedbackRepository feedback;
    @Autowired protected PendingActionRepository pending;
    @Autowired protected FollowUpTaskRepository tasks;
    @Autowired protected ToolCallLogRepository audit;

    protected Business acme;
    protected Business globex;

    /** Every test starts from two empty businesses with an analyst and a manager each. */
    @BeforeEach
    void resetData() {
        tasks.deleteAll();
        audit.deleteAll();
        pending.deleteAll();
        feedback.deleteAll();
        users.deleteAll();
        businesses.deleteAll();
        acme = businesses.save(new Business("Acme"));
        globex = businesses.save(new Business("Globex"));
        for (Business b : new Business[]{acme, globex}) {
            String p = b.getName().toLowerCase();
            users.save(new AppUser(p + "-analyst", encoder.encode(PASSWORD), Role.ANALYST, b.getId()));
            users.save(new AppUser(p + "-manager", encoder.encode(PASSWORD), Role.MANAGER, b.getId()));
        }
    }

    protected Feedback addFeedback(Business business, int rating, String body, String... tags) {
        return feedback.save(new Feedback(business, "guest", rating, body,
                rating >= 4 ? Sentiment.POSITIVE : rating <= 2 ? Sentiment.NEGATIVE : Sentiment.NEUTRAL,
                Instant.now(), Set.of(tags)));
    }

    protected CurrentUser user(String username) {
        AppUser u = users.findByUsername(username).orElseThrow();
        return new CurrentUser(u.getUsername(), u.getRole(), u.getBusinessId());
    }

    protected String token(String username) throws Exception {
        String json = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\",\"password\":\"" + PASSWORD + "\"}"))
                .andReturn().getResponse().getContentAsString();
        JsonNode node = mapper.readTree(json);
        return node.get("token").asText();
    }

    protected MockHttpServletRequestBuilder bearer(MockHttpServletRequestBuilder request, String token) {
        return request.header("Authorization", "Bearer " + token);
    }
}
