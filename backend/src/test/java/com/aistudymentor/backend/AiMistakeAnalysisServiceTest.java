package com.aistudymentor.backend;

import com.aistudymentor.backend.dto.quiz.AiMistakeAnalysisResponse;
import com.aistudymentor.backend.dto.quiz.QuizMistakeResponse;
import com.aistudymentor.backend.service.AiMistakeAnalysisService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class AiMistakeAnalysisServiceTest {

    @Test
    void perfectQuizReturnsEmptyAnalysisWithoutOllama() {
        AiMistakeAnalysisService service =
                new AiMistakeAnalysisService(
                        new ObjectMapper(),
                        "http://127.0.0.1:1",
                        "qwen2.5:7b"
                );

        UUID attemptId = UUID.randomUUID();

        QuizMistakeResponse mistakes =
                new QuizMistakeResponse(
                        attemptId,
                        5,
                        5,
                        0,
                        List.of()
                );

        AiMistakeAnalysisResponse result =
                service.analyze(mistakes);

        assertEquals(attemptId, result.attemptId());
        assertEquals(
                "Нема погрешни одговори. Одлично го совлада материјалот!",
                result.summary()
        );
        assertTrue(result.weakConcepts().isEmpty());
        assertTrue(result.recommendations().isEmpty());
    }

    @Test
    void validOllamaResponseProducesWeakConcepts() throws Exception {
        com.sun.net.httpserver.HttpServer server =
                com.sun.net.httpserver.HttpServer.create(
                        new java.net.InetSocketAddress("127.0.0.1", 0),
                        0
                );

        server.createContext("/api/chat", exchange -> {
            String aiJson = """
                    {
                      "summary": "Повтори го наследувањето во Java.",
                      "weakConcepts": [
                        {
                          "concept": "Наследување",
                          "reason": "Студентот го помешал наследувањето со композицијата.",
                          "priority": "HIGH"
                        }
                      ],
                      "recommendations": [
                        "Повтори ги extends и преоптоварувањето на методи."
                      ]
                    }
                    """;

            String response = new ObjectMapper()
                    .writeValueAsString(
                            java.util.Map.of(
                                    "message",
                                    java.util.Map.of(
                                            "content", aiJson
                                    )
                            )
                    );

            byte[] bytes = response.getBytes(
                    java.nio.charset.StandardCharsets.UTF_8
            );

            exchange.getResponseHeaders().set(
                    "Content-Type", "application/json"
            );
            exchange.sendResponseHeaders(200, bytes.length);

            try (var output = exchange.getResponseBody()) {
                output.write(bytes);
            }
        });

        server.start();

        try {
            AiMistakeAnalysisService service =
                    new AiMistakeAnalysisService(
                            new ObjectMapper(),
                            "http://127.0.0.1:"
                                    + server.getAddress().getPort(),
                            "qwen2.5:7b"
                    );

            UUID attemptId = UUID.randomUUID();

            QuizMistakeResponse mistakes =
                    new QuizMistakeResponse(
                            attemptId,
                            1,
                            0,
                            1,
                            List.of(
                                    new QuizMistakeResponse.Mistake(
                                            UUID.randomUUID(),
                                            "What is inheritance?",
                                            "Object composition",
                                            "Extending another class",
                                            "Наследување allows a class to extend another."
                                    )
                            )
                    );

            AiMistakeAnalysisResponse result =
                    service.analyze(mistakes);

            assertEquals(attemptId, result.attemptId());
            assertEquals(
                    "Повтори го наследувањето во Java.",
                    result.summary()
            );
            assertEquals(1, result.weakConcepts().size());
            assertEquals(
                    "Наследување",
                    result.weakConcepts().get(0).concept()
            );
            assertEquals(
                    "HIGH",
                    result.weakConcepts().get(0).priority()
            );
            assertEquals(
                    "Повтори ги extends и преоптоварувањето на методи.",
                    result.recommendations().get(0)
            );
        } finally {
            server.stop(0);
        }
    }


    @Test
    void invalidAiResponsesReturnBadGateway() throws Exception {
        String[] invalidResponses = {
                "not valid JSON",
                """
                {
                  "summary": "Review inheritance.",
                  "weakConcepts": [
                    {
                      "concept": "Наследување",
                      "reason": "Incorrect understanding.",
                      "priority": "CRITICAL"
                    }
                  ],
                  "recommendations": ["Review inheritance."]
                }
                """
        };

        for (String invalidAiResponse : invalidResponses) {
            com.sun.net.httpserver.HttpServer server =
                    com.sun.net.httpserver.HttpServer.create(
                            new java.net.InetSocketAddress("127.0.0.1", 0),
                            0
                    );

            server.createContext("/api/chat", exchange -> {
                String response = new ObjectMapper()
                        .writeValueAsString(
                                java.util.Map.of(
                                        "message",
                                        java.util.Map.of(
                                                "content", invalidAiResponse
                                        )
                                )
                        );

                byte[] bytes = response.getBytes(
                        java.nio.charset.StandardCharsets.UTF_8
                );

                exchange.getResponseHeaders().set(
                        "Content-Type", "application/json"
                );
                exchange.sendResponseHeaders(200, bytes.length);

                try (var output = exchange.getResponseBody()) {
                    output.write(bytes);
                }
            });

            server.start();

            try {
                AiMistakeAnalysisService service =
                        new AiMistakeAnalysisService(
                                new ObjectMapper(),
                                "http://127.0.0.1:"
                                        + server.getAddress().getPort(),
                                "qwen2.5:7b"
                        );

                QuizMistakeResponse mistakes =
                        new QuizMistakeResponse(
                                UUID.randomUUID(),
                                1,
                                0,
                                1,
                                List.of(
                                        new QuizMistakeResponse.Mistake(
                                                UUID.randomUUID(),
                                                "What is inheritance?",
                                                "Composition",
                                                "Extending a class",
                                                "Наследување extends a class."
                                        )
                                )
                        );

                var exception = assertThrows(
                        org.springframework.web.server.ResponseStatusException.class,
                        () -> service.analyze(mistakes)
                );

                assertEquals(
                        502,
                        exception.getStatusCode().value()
                );
            } finally {
                server.stop(0);
            }
        }
    }


    @Test
    void unavailableOllamaReturnsBadGateway() throws Exception {
        // Reserve a local port, then close it so no server listens.
        int unusedPort;

        try (java.net.ServerSocket socket =
                     new java.net.ServerSocket(0)) {
            unusedPort = socket.getLocalPort();
        }

        AiMistakeAnalysisService service =
                new AiMistakeAnalysisService(
                        new ObjectMapper(),
                        "http://127.0.0.1:" + unusedPort,
                        "qwen2.5:7b"
                );

        QuizMistakeResponse mistakes =
                new QuizMistakeResponse(
                        UUID.randomUUID(),
                        1,
                        0,
                        1,
                        List.of(
                                new QuizMistakeResponse.Mistake(
                                        UUID.randomUUID(),
                                        "What is polymorphism?",
                                        "Database storage",
                                        "Different forms of behavior",
                                        "Polymorphism allows different implementations."
                                )
                        )
                );

        var exception = assertThrows(
                org.springframework.web.server.ResponseStatusException.class,
                () -> service.analyze(mistakes)
        );

        assertEquals(
                502,
                exception.getStatusCode().value()
        );
    }


    @Test
    void invalidLanguageIsRetriedSuccessfully() throws Exception {
        java.util.concurrent.atomic.AtomicInteger calls =
                new java.util.concurrent.atomic.AtomicInteger();

        com.sun.net.httpserver.HttpServer server =
                com.sun.net.httpserver.HttpServer.create(
                        new java.net.InetSocketAddress("127.0.0.1", 0),
                        0
                );

        server.createContext("/api/chat", exchange -> {
            int call = calls.incrementAndGet();

            String aiJson = call == 1
                    ? """
                      {
                        "summary": "请使用中文回答",
                        "weakConcepts": [],
                        "recommendations": []
                      }
                      """
                    : """
                      {
                        "summary": "Повтори ги основите на Java.",
                        "weakConcepts": [
                          {
                            "concept": "Наследување",
                            "reason": "Потребно е подобро разбирање.",
                            "priority": "HIGH"
                          }
                        ],
                        "recommendations": [
                          "Вежбај примери со наследување."
                        ]
                      }
                      """;

            String response = new ObjectMapper()
                    .writeValueAsString(java.util.Map.of(
                            "message",
                            java.util.Map.of("content", aiJson)
                    ));

            byte[] bytes = response.getBytes(
                    java.nio.charset.StandardCharsets.UTF_8
            );

            exchange.getResponseHeaders().set(
                    "Content-Type", "application/json"
            );
            exchange.sendResponseHeaders(200, bytes.length);

            try (var output = exchange.getResponseBody()) {
                output.write(bytes);
            }
        });

        server.start();

        try {
            AiMistakeAnalysisService service =
                    new AiMistakeAnalysisService(
                            new ObjectMapper(),
                            "http://127.0.0.1:"
                                    + server.getAddress().getPort(),
                            "qwen2.5:7b"
                    );

            QuizMistakeResponse mistakes =
                    new QuizMistakeResponse(
                            UUID.randomUUID(),
                            1,
                            0,
                            1,
                            List.of(new QuizMistakeResponse.Mistake(
                                    UUID.randomUUID(),
                                    "Што е наследување?",
                                    "Композиција",
                                    "Проширување на класа",
                                    "Наследувањето овозможува проширување."
                            ))
                    );

            AiMistakeAnalysisResponse result =
                    service.analyze(mistakes);

            assertEquals(2, calls.get());
            assertEquals(
                    "Повтори ги основите на Java.",
                    result.summary()
            );
            assertEquals(
                    "Наследување",
                    result.weakConcepts().get(0).concept()
            );
        } finally {
            server.stop(0);
        }
    }


}
