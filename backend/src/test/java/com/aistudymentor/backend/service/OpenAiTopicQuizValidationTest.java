package com.aistudymentor.backend.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.*;

class OpenAiTopicQuizValidationTest {

    private OpenAiQuizService quizService;

    @BeforeEach
    void setUp() {
        quizService = new OpenAiQuizService(
                new ObjectMapper(),
                "http://localhost:11434",
                "qwen2.5:7b"
        );
    }

    @Test
    void rejectsNullTopic() {
        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> quizService.generateTopicQuiz(
                        "Java",
                        "Наследување во Java",
                        null
                )
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
    }

    @Test
    void rejectsBlankTopic() {
        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> quizService.generateTopicQuiz(
                        "Java",
                        "Наследување во Java",
                        "   "
                )
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
    }

    @Test
    void rejectsEmptyMaterial() {
        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> quizService.generateTopicQuiz(
                        "Java",
                        "   ",
                        "Наследување"
                )
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
    }

    @Test
    void rejectsTopicNotMentionedInMaterial() {
        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> quizService.generateTopicQuiz(
                        "Java",
                        "Материјал за полиморфизам во Java.",
                        "Наследување"
                )
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
    }
}
