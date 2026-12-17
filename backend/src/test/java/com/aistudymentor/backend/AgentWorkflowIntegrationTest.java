package com.aistudymentor.backend;

import com.aistudymentor.backend.dto.RagTutorResponse;
import com.aistudymentor.backend.repository.CourseRepository;
import com.aistudymentor.backend.service.AgentOrchestratorService;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.UUID;

import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class AgentWorkflowIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AgentOrchestratorService orchestratorService;

    @MockitoBean
    private CourseRepository courseRepository;

    @Test
    void studentCanRequestTutorExplanationForRecommendedTopic()
            throws Exception {

        UUID userId = UUID.randomUUID();
        UUID courseId = UUID.randomUUID();

        when(courseRepository.existsByIdAndUserId(courseId, userId))
                .thenReturn(true);

        when(orchestratorService.explainRecommendedTopic(
                userId,
                courseId,
                "Наследување"
        )).thenReturn(new RagTutorResponse(
                "Наследувањето овозможува повторна употреба на код.",
                List.of()
        ));

        mockMvc.perform(
                post("/api/courses/{courseId}/agent/tasks", courseId)
                        .with(authentication(
                                new org.springframework.security.authentication
                                        .UsernamePasswordAuthenticationToken(
                                                userId,
                                                null,
                                                java.util.List.of(
                                                        new org.springframework.security.core.authority
                                                                .SimpleGrantedAuthority("ROLE_USER")
                                                )
                                        )
                        ))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "taskType": "TUTOR_QUESTION",
                                  "topicName": "Наследување"
                                }
                                """)
        )
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.agentName").value("TUTOR"))
        .andExpect(jsonPath("$.taskType").value("TUTOR_QUESTION"))
        .andExpect(jsonPath("$.tutorResponse.answer")
                .value("Наследувањето овозможува повторна употреба на код."));

        verify(orchestratorService).explainRecommendedTopic(
                userId,
                courseId,
                "Наследување"
        );

        verify(orchestratorService, never()).generateTopicAssessment(
                any(),
                any(),
                any()
        );
    }

    @Test
    void studentCanGenerateAssessmentForRecommendedTopic()
            throws Exception {

        UUID userId = UUID.randomUUID();
        UUID courseId = UUID.randomUUID();
        String topicName = "Наследување";

        when(courseRepository.existsByIdAndUserId(courseId, userId))
                .thenReturn(true);

        mockMvc.perform(
                post("/api/courses/{courseId}/agent/tasks", courseId)
                        .with(authentication(
                                new org.springframework.security.authentication
                                        .UsernamePasswordAuthenticationToken(
                                                userId,
                                                null,
                                                List.of(
                                                        new org.springframework.security.core.authority
                                                                .SimpleGrantedAuthority("ROLE_USER")
                                                )
                                        )
                        ))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "taskType": "GENERATE_QUIZ",
                                  "topicName": "Наследување"
                                }
                                """)
        )
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.agentName").value("ASSESSMENT"))
        .andExpect(jsonPath("$.taskType").value("GENERATE_QUIZ"));

        verify(orchestratorService).generateTopicAssessment(
                userId,
                courseId,
                topicName
        );

        verify(orchestratorService, never()).explainRecommendedTopic(
                any(),
                any(),
                any()
        );
    }


    @Test
    void studentCannotGenerateAssessmentForAnotherUsersCourse()
            throws Exception {

        UUID userId = UUID.randomUUID();
        UUID courseId = UUID.randomUUID();

        when(courseRepository.existsByIdAndUserId(courseId, userId))
                .thenReturn(false);

        mockMvc.perform(
                post("/api/courses/{courseId}/agent/tasks", courseId)
                        .with(authentication(
                                new org.springframework.security.authentication
                                        .UsernamePasswordAuthenticationToken(
                                                userId,
                                                null,
                                                List.of(
                                                        new org.springframework.security.core.authority
                                                                .SimpleGrantedAuthority("ROLE_USER")
                                                )
                                        )
                        ))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "taskType": "GENERATE_QUIZ",
                                  "topicName": "Наследување"
                                }
                                """)
        )
        .andExpect(status().isNotFound());

        verify(courseRepository).existsByIdAndUserId(
                courseId,
                userId
        );

        verifyNoInteractions(orchestratorService);
    }

}
