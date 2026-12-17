package com.aistudymentor.backend;

import com.aistudymentor.backend.controller.RagTutorController;
import com.aistudymentor.backend.dto.RagTutorRequest;
import com.aistudymentor.backend.dto.RagTutorResponse;
import com.aistudymentor.backend.service.RagTutorService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RagTutorControllerTest {

    @Mock
    private RagTutorService ragTutorService;

    private RagTutorController controller;

    private UUID userId;
    private UUID courseId;
    private Authentication authentication;

    @BeforeEach
    void setUp() {
        controller = new RagTutorController(ragTutorService);

        userId = UUID.randomUUID();
        courseId = UUID.randomUUID();

        authentication = new UsernamePasswordAuthenticationToken(
                userId.toString(),
                null,
                List.of(new SimpleGrantedAuthority("ROLE_USER"))
        );
    }

    @Test
    void authenticatedStudentCanAskQuestion() {

        String question = "What is normalization?";

        RagTutorResponse expected = new RagTutorResponse(
                "Normalization reduces data redundancy.",
                List.of(
                        new RagTutorResponse.Source(
                                UUID.randomUUID(),
                                "Database Systems.pdf",
                                12,
                                0.92
                        )
                )
        );

        when(ragTutorService.ask(
                userId,
                courseId,
                question
        )).thenReturn(expected);

        ResponseEntity<RagTutorResponse> response =
                controller.ask(
                        courseId,
                        new RagTutorRequest(question),
                        authentication
                );

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(expected, response.getBody());

        verify(ragTutorService).ask(
                userId,
                courseId,
                question
        );
    }

    @Test
    void trimsQuestionBeforeSendingToService() {

        when(ragTutorService.ask(
                userId,
                courseId,
                "Explain indexing"
        )).thenReturn(
                new RagTutorResponse("Explanation", List.of())
        );

        controller.ask(
                courseId,
                new RagTutorRequest("  Explain indexing  "),
                authentication
        );

        verify(ragTutorService).ask(
                userId,
                courseId,
                "Explain indexing"
        );
    }

    @Test
    void rejectsBlankQuestion() {

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> controller.ask(
                        courseId,
                        new RagTutorRequest("   "),
                        authentication
                )
        );

        assertEquals(400, exception.getStatusCode().value());
        verifyNoInteractions(ragTutorService);
    }

    @Test
    void rejectsNullQuestion() {

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> controller.ask(
                        courseId,
                        new RagTutorRequest(null),
                        authentication
                )
        );

        assertEquals(400, exception.getStatusCode().value());
        verifyNoInteractions(ragTutorService);
    }

    @Test
    void rejectsUnauthenticatedRequest() {

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> controller.ask(
                        courseId,
                        new RagTutorRequest("What is AI?"),
                        null
                )
        );

        assertEquals(401, exception.getStatusCode().value());
        verifyNoInteractions(ragTutorService);
    }

    @Test
    void rejectsInvalidAuthenticatedUserId() {

        Authentication invalidAuthentication =
                new UsernamePasswordAuthenticationToken(
                        "invalid-uuid",
                        null,
                        List.of(new SimpleGrantedAuthority("ROLE_USER"))
                );

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> controller.ask(
                        courseId,
                        new RagTutorRequest("What is AI?"),
                        invalidAuthentication
                )
        );

        assertEquals(401, exception.getStatusCode().value());
        verifyNoInteractions(ragTutorService);
    }
}