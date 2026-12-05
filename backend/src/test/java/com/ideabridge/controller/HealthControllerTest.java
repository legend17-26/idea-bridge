package com.ideabridge.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ideabridge.config.CorsConfig;
import com.ideabridge.config.SecurityConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(HealthController.class)
@Import({SecurityConfig.class, CorsConfig.class})
class HealthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void healthEndpointReturnsUpAndApplicationName() throws Exception {
        mockMvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.application").value("IdeaBridge"));
    }

    @Test
    void healthEndpointAllowsLocalFrontendOrigin() throws Exception {
        mockMvc.perform(get("/api/health").header("Origin", "http://localhost:5173"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:5173"));
    }

    @Test
    void healthEndpointAllowsCodespacesFrontendOrigin() throws Exception {
        String codespacesOrigin = "https://ideabridge-5173.app.github.dev";
        mockMvc.perform(get("/api/health").header("Origin", codespacesOrigin))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", codespacesOrigin));
    }

    @Test
    void nonGetRequestsToHealthRemainProtected() throws Exception {
        mockMvc.perform(post("/api/health"))
                .andExpect(status().is4xxClientError());
    }

    @Test
    void otherEndpointsRemainProtectedBySpringSecurity() throws Exception {
        mockMvc.perform(get("/api/protected-check"))
                .andExpect(status().is4xxClientError());
    }
}
