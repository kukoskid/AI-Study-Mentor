package com.aistudymentor.backend;

import com.aistudymentor.backend.dto.coach.StudyCoachResponse;
import com.aistudymentor.backend.service.StudyCoachAiService;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.Test;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;


import java.util.List;

import com.aistudymentor.backend.dto.coach.TopicMasteryResponse;
import com.aistudymentor.backend.dto.coach.StudyPlanResponse;
import com.sun.net.httpserver.HttpServer;

import java.math.BigDecimal;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;


import static org.junit.jupiter.api.Assertions.*;

class StudyCoachAiServiceTest {

    @Test
    void returnsEmptyRecommendationsWhenNoQuizResultsExist() {

        StudyCoachAiService service = new StudyCoachAiService(
                new ObjectMapper(),
                "http://localhost:11434",
                "qwen2.5:7b"
        );

        StudyCoachResponse response = service.analyze(List.of());

        assertNotNull(response);
        assertEquals(
                "Сè уште нема резултати од квизови за овој предмет.",
                response.summary()
        );
        assertTrue(response.recommendations().isEmpty());
    }

    @Test
    void parsesValidOllamaResponse() throws Exception {

        HttpServer server = HttpServer.create(
                new InetSocketAddress("127.0.0.1", 0), 0
        );

        server.createContext("/api/chat", exchange -> {
            String json = """
                    {
                      "message": {
                        "content": "{\\\"summary\\\":\\\"Потребно е повторување.\\\",\\\"recommendations\\\":[{\\\"topicName\\\":\\\"Наследување\\\",\\\"priority\\\":\\\"HIGH\\\",\\\"reason\\\":\\\"Совладаноста е ниска.\\\",\\\"suggestedAction\\\":\\\"Повтори ја темата и реши квиз.\\\"}]}"
                      }
                    }
                    """;

            byte[] body = json.getBytes(StandardCharsets.UTF_8);

            exchange.getResponseHeaders().set(
                    "Content-Type", "application/json"
            );
            exchange.sendResponseHeaders(200, body.length);

            try (var output = exchange.getResponseBody()) {
                output.write(body);
            }
        });

        server.start();

        try {
            StudyCoachAiService service = new StudyCoachAiService(
                    new ObjectMapper(),
                    "http://127.0.0.1:" + server.getAddress().getPort(),
                    "qwen2.5:7b"
            );

            StudyCoachResponse response = service.analyze(
                    List.of(new TopicMasteryResponse(
                            "Наследување",
                            new BigDecimal("40.00"),
                            5
                    ))
            );

            assertEquals("Потребно е повторување.", response.summary());
            assertEquals(1, response.recommendations().size());
            assertEquals(
                    "Наследување",
                    response.recommendations().get(0).topicName()
            );
            assertEquals(
                    "HIGH",
                    response.recommendations().get(0).priority()
            );

        } finally {
            server.stop(0);
        }
    }


    @Test
    void rejectsRecommendationsForUnknownTopics() throws Exception {

        HttpServer server = HttpServer.create(
                new InetSocketAddress("127.0.0.1", 0), 0
        );

        server.createContext("/api/chat", exchange -> {

            String content = """
                    {
                      "summary": "Потребно е повторување.",
                      "recommendations": [
                        {
                          "topicName": "Бази на податоци",
                          "priority": "HIGH",
                          "reason": "Потребно е повеќе вежбање.",
                          "suggestedAction": "Повтори ја темата."
                        }
                      ]
                    }
                    """;

            String json = new ObjectMapper()
                    .writeValueAsString(
                            java.util.Map.of(
                                    "message",
                                    java.util.Map.of("content", content)
                            )
                    );

            byte[] body = json.getBytes(StandardCharsets.UTF_8);

            exchange.getResponseHeaders().set(
                    "Content-Type", "application/json"
            );

            exchange.sendResponseHeaders(200, body.length);

            try (var output = exchange.getResponseBody()) {
                output.write(body);
            }
        });

        server.start();

        try {
            StudyCoachAiService service = new StudyCoachAiService(
                    new ObjectMapper(),
                    "http://127.0.0.1:" + server.getAddress().getPort(),
                    "qwen2.5:7b"
            );

            ResponseStatusException exception = assertThrows(
                    ResponseStatusException.class,
                    () -> service.analyze(
                            List.of(new TopicMasteryResponse(
                                    "Наследување",
                                    new BigDecimal("40.00"),
                                    5
                            ))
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
    void returnsEmptyStudyPlanWhenNoQuizResultsExist() {
        StudyCoachAiService service = new StudyCoachAiService(
                new ObjectMapper(),
                "http://127.0.0.1:11434",
                "qwen2.5:7b"
        );

        StudyPlanResponse result =
                service.generateStudyPlan(List.of());

        assertNotNull(result);
        assertEquals("План за учење", result.title());
        assertTrue(result.tasks().isEmpty());
        assertFalse(result.goal().isBlank());
    }


    @Test
    void generatesValidStudyPlan() throws Exception {
        HttpServer server = HttpServer.create(
                new InetSocketAddress("127.0.0.1", 0), 0
        );

        server.createContext("/api/chat", exchange -> {
            String content = """
                    {
                      "title": "План за наследување",
                      "goal": "Подобрување на знаењето за наследување.",
                      "tasks": [
                        {
                          "day": 1,
                          "topicName": "Наследување",
                          "activity": "Повтори ја теоријата.",
                          "durationMinutes": 30,
                          "expectedOutcome": "Разбирање на основните концепти."
                        },
                        {
                          "day": 2,
                          "topicName": "Наследување",
                          "activity": "Реши практични задачи.",
                          "durationMinutes": 45,
                          "expectedOutcome": "Подобро практично знаење."
                        }
                      ]
                    }
                    """;

            String json = new ObjectMapper()
                    .writeValueAsString(
                            java.util.Map.of(
                                    "message",
                                    java.util.Map.of("content", content)
                            )
                    );

            byte[] body = json.getBytes(StandardCharsets.UTF_8);

            exchange.getResponseHeaders().set(
                    "Content-Type", "application/json"
            );

            exchange.sendResponseHeaders(200, body.length);

            try (var output = exchange.getResponseBody()) {
                output.write(body);
            }
        });

        server.start();

        try {
            StudyCoachAiService service = new StudyCoachAiService(
                    new ObjectMapper(),
                    "http://127.0.0.1:" + server.getAddress().getPort(),
                    "qwen2.5:7b"
            );

            StudyPlanResponse result = service.generateStudyPlan(
                    List.of(
                            new TopicMasteryResponse(
                                    "Наследување",
                                    new BigDecimal("40.00"),
                                    5
                            )
                    )
            );

            assertEquals("План за наследување", result.title());
            assertEquals(2, result.tasks().size());

            assertEquals(1, result.tasks().get(0).day());
            assertEquals(
                    "Наследување",
                    result.tasks().get(0).topicName()
            );
            assertEquals(
                    30,
                    result.tasks().get(0).durationMinutes()
            );

            assertEquals(2, result.tasks().get(1).day());
            assertEquals(
                    45,
                    result.tasks().get(1).durationMinutes()
            );

        } finally {
            server.stop(0);
        }
    }


    @Test
    void rejectsStudyPlanWithUnknownTopic() throws Exception {
        HttpServer server = HttpServer.create(
                new InetSocketAddress("127.0.0.1", 0), 0
        );

        server.createContext("/api/chat", exchange -> {
            String content = """
                    {
                      "title": "План за учење",
                      "goal": "Подобрување на знаењето.",
                      "tasks": [
                        {
                          "day": 1,
                          "topicName": "Бази на податоци",
                          "activity": "Повтори ја теоријата.",
                          "durationMinutes": 30,
                          "expectedOutcome": "Подобро разбирање на темата."
                        }
                      ]
                    }
                    """;

            String json = new ObjectMapper()
                    .writeValueAsString(
                            java.util.Map.of(
                                    "message",
                                    java.util.Map.of("content", content)
                            )
                    );

            byte[] body = json.getBytes(StandardCharsets.UTF_8);

            exchange.getResponseHeaders().set(
                    "Content-Type", "application/json"
            );

            exchange.sendResponseHeaders(200, body.length);

            try (var output = exchange.getResponseBody()) {
                output.write(body);
            }
        });

        server.start();

        try {
            StudyCoachAiService service = new StudyCoachAiService(
                    new ObjectMapper(),
                    "http://127.0.0.1:" + server.getAddress().getPort(),
                    "qwen2.5:7b"
            );

            ResponseStatusException exception = assertThrows(
                    ResponseStatusException.class,
                    () -> service.generateStudyPlan(
                            List.of(
                                    new TopicMasteryResponse(
                                            "Наследување",
                                            new BigDecimal("40.00"),
                                            5
                                    )
                            )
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
    void rejectsStudyPlanWithInvalidDuration() throws Exception {
        HttpServer server = HttpServer.create(
                new InetSocketAddress("127.0.0.1", 0), 0
        );

        server.createContext("/api/chat", exchange -> {
            String content = """
                    {
                      "title": "План за наследување",
                      "goal": "Подобрување на знаењето.",
                      "tasks": [
                        {
                          "day": 1,
                          "topicName": "Наследување",
                          "activity": "Повтори ја теоријата.",
                          "durationMinutes": 300,
                          "expectedOutcome": "Подобро разбирање на темата."
                        }
                      ]
                    }
                    """;

            String json = new ObjectMapper()
                    .writeValueAsString(
                            java.util.Map.of(
                                    "message",
                                    java.util.Map.of("content", content)
                            )
                    );

            byte[] body = json.getBytes(StandardCharsets.UTF_8);

            exchange.getResponseHeaders().set(
                    "Content-Type", "application/json"
            );

            exchange.sendResponseHeaders(200, body.length);

            try (var output = exchange.getResponseBody()) {
                output.write(body);
            }
        });

        server.start();

        try {
            StudyCoachAiService service = new StudyCoachAiService(
                    new ObjectMapper(),
                    "http://127.0.0.1:" + server.getAddress().getPort(),
                    "qwen2.5:7b"
            );

            ResponseStatusException exception = assertThrows(
                    ResponseStatusException.class,
                    () -> service.generateStudyPlan(
                            List.of(
                                    new TopicMasteryResponse(
                                            "Наследување",
                                            new BigDecimal("40.00"),
                                            5
                                    )
                            )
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

}
