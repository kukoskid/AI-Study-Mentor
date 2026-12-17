package com.aistudymentor.backend.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.aistudymentor.backend.dto.quiz.QuizQuestionResponse;
import com.sun.net.httpserver.HttpServer;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

class OpenAiTopicQuizResponseTest {

    @Test
    void rejectsGeneratedQuestionWithWrongTopic() throws Exception {
        HttpServer server = HttpServer.create(
                new InetSocketAddress("127.0.0.1", 0),
                0
        );

        server.createContext("/api/chat", exchange -> {
            String questionJson = """
                    {
                      "questions": [
                        {
                          "question": "Што е полиморфизам?",
                          "options": [
                            "Механизам за повеќе форми",
                            "Тип на променлива",
                            "Java пакет",
                            "Име на метод"
                          ],
                          "correctAnswerIndex": 0,
                          "explanation": "Полиморфизмот овозможува повеќе форми.",
                          "topicName": "Полиморфизам"
                        }
                      ]
                    }
                    """;

            String response = new ObjectMapper()
                    .createObjectNode()
                    .set(
                            "message",
                            new ObjectMapper()
                                    .createObjectNode()
                                    .put("content", questionJson)
                    )
                    .toString();

            byte[] bytes = response.getBytes(StandardCharsets.UTF_8);

            exchange.getResponseHeaders().set(
                    "Content-Type",
                    "application/json"
            );

            exchange.sendResponseHeaders(200, bytes.length);

            try (var output = exchange.getResponseBody()) {
                output.write(bytes);
            }
        });

        server.start();

        try {
            OpenAiQuizService service = new OpenAiQuizService(
                    new ObjectMapper(),
                    "http://127.0.0.1:" + server.getAddress().getPort(),
                    "test-model"
            );

            ResponseStatusException exception = assertThrows(
                    ResponseStatusException.class,
                    () -> service.generateTopicQuiz(
                            "Java",
                            "Наследување овозможува една класа да наследи друга.",
                            "Наследување"
                    )
            );

            assertEquals(
                    HttpStatus.BAD_GATEWAY,
                    exception.getStatusCode()
            );
        } finally {
            server.stop(0);
        }
    }

    @Test
    void acceptsGeneratedQuestionsWithCorrectTopic() throws Exception {
        HttpServer server = HttpServer.create(
                new InetSocketAddress("127.0.0.1", 0),
                0
        );

        server.createContext("/api/chat", exchange -> {
            String questionJson = """
                    {
                      "questions": [
                        {
                          "question": "Што овозможува наследувањето во Java?",
                          "options": [
                            "Наследување на својства и методи",
                            "Бришење на класи",
                            "Создавање бази на податоци",
                            "Промена на JVM"
                          ],
                          "correctAnswerIndex": 0,
                          "explanation": "Подкласата наследува својства и методи.",
                          "topicName": "Наследување"
                        }
                      ]
                    }
                    """;

            ObjectMapper mapper = new ObjectMapper();

            String response = mapper.createObjectNode()
                    .set(
                            "message",
                            mapper.createObjectNode()
                                    .put("content", questionJson)
                    )
                    .toString();

            byte[] bytes = response.getBytes(StandardCharsets.UTF_8);

            exchange.getResponseHeaders().set(
                    "Content-Type",
                    "application/json"
            );

            exchange.sendResponseHeaders(200, bytes.length);

            try (var output = exchange.getResponseBody()) {
                output.write(bytes);
            }
        });

        server.start();

        try {
            OpenAiQuizService service = new OpenAiQuizService(
                    new ObjectMapper(),
                    "http://127.0.0.1:" + server.getAddress().getPort(),
                    "test-model"
            );

            var questions = service.generateTopicQuiz(
                    "Java",
                    "Наследување овозможува една класа да наследи друга.",
                    "Наследување"
            );

            assertFalse(questions.isEmpty());

            for (QuizQuestionResponse question : questions) {
                assertEquals("Наследување", question.topicName());
                assertEquals(4, question.options().size());
                assertTrue(
                        question.correctAnswerIndex() >= 0
                        && question.correctAnswerIndex() <= 3
                );
            }
        } finally {
            server.stop(0);
        }
    }

}
