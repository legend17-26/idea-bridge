package com.ideabridge;

import com.ideabridge.repository.EvaluationRepository;
import com.ideabridge.repository.IdeaRepository;
import com.ideabridge.repository.ModerationLogRepository;
import com.ideabridge.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@SpringBootTest
@ActiveProfiles("test")
class IdeaBridgeApplicationTests {

    @MockitoBean
    private UserRepository userRepository;

    @MockitoBean
    private IdeaRepository ideaRepository;

    @MockitoBean
    private EvaluationRepository evaluationRepository;

    @MockitoBean
    private ModerationLogRepository moderationLogRepository;

    @Test
    void contextLoads() {
    }
}
