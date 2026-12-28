package dev.dipak.feedback;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AuthAndRolesTest extends IntegrationTestBase {

    @Test
    void loginReturnsTokenForValidCredentials() throws Exception {
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"acme-analyst\",\"password\":\"" + PASSWORD + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty());
    }

    @Test
    void wrongPasswordAndUnknownUserBothGet401() throws Exception {
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"acme-analyst\",\"password\":\"nope\"}"))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"ghost\",\"password\":\"nope\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void protectedEndpointsNeedAToken() throws Exception {
        mvc.perform(get("/api/feedback")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/feedback").header("Authorization", "Bearer not-a-real-token"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void onlyManagersCanListOrDecideApprovals() throws Exception {
        String analyst = token("acme-analyst");
        String manager = token("acme-manager");
        mvc.perform(bearer(get("/api/approvals"), analyst)).andExpect(status().isForbidden());
        mvc.perform(bearer(post("/api/approvals/1/approve"), analyst)).andExpect(status().isForbidden());
        mvc.perform(bearer(get("/api/approvals"), manager)).andExpect(status().isOk());
    }
}
