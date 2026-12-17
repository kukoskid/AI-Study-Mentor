
package com.aistudymentor.backend.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

import static org.springframework.http.HttpStatus.BAD_GATEWAY;

@Service
public class OpenAiEmbeddingService {

    public static final int DIMENSIONS = 1024;

    private final RestClient restClient;
    private final ObjectMapper objectMapper;
    private final String model;

    public OpenAiEmbeddingService(
            RestClient.Builder restClientBuilder,
            ObjectMapper objectMapper,
            @Value("${ollama.base-url:http://localhost:11434}")
            String baseUrl,
            @Value("${ollama.embedding-model:nomic-embed-text}")
            String model
    ) {
        this.restClient = restClientBuilder
                .baseUrl(baseUrl)
                .build();

        this.objectMapper = objectMapper;
        this.model = model;
    }

    public float[] embed(String text) {

        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException(
                    "Text for embedding cannot be empty"
            );
        }

        try {
            String response = restClient.post()
                    .uri("/api/embed")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of(
                            "model", model,
                            "input", text
                    ))
                    .retrieve()
                    .body(String.class);

            JsonNode root = objectMapper.readTree(response);

            JsonNode embeddingNode = root
                    .path("embeddings")
                    .path(0);

            if (!embeddingNode.isArray()
                    || embeddingNode.size() != DIMENSIONS) {
                throw new ResponseStatusException(
                        BAD_GATEWAY,
                        "Invalid embedding response from Ollama"
                );
            }

            float[] vector = new float[DIMENSIONS];

            for (int i = 0; i < DIMENSIONS; i++) {

                JsonNode value = embeddingNode.get(i);

                if (!value.isNumber()) {
                    throw new ResponseStatusException(
                            BAD_GATEWAY,
                            "Embedding contains a non-numeric value"
                    );
                }

                float number = value.floatValue();

                if (!Float.isFinite(number)) {
                    throw new ResponseStatusException(
                            BAD_GATEWAY,
                            "Embedding contains an invalid number"
                    );
                }

                vector[i] = number;
            }

            return vector;

        } catch (ResponseStatusException e) {
            throw e;

        } catch (RestClientException e) {
            throw new ResponseStatusException(
                    BAD_GATEWAY,
                    "Ollama embedding request failed",
                    e
            );

        } catch (Exception e) {
            throw new ResponseStatusException(
                    BAD_GATEWAY,
                    "Could not parse Ollama embedding response",
                    e
            );
        }
    }
}
