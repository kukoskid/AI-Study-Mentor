package com.aistudymentor.backend.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class EmbeddingBatchTest {
    private final RestClient.Builder builder = RestClient.builder();
    private final MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
    private final ObjectMapper mapper = new ObjectMapper();
    private final OpenAiEmbeddingService embeddings =
            new OpenAiEmbeddingService(builder, mapper, "http://model.test", "bge-m3");

    @Test
    void rejectsMissingOrMalformedVectors() {
        server.expect(requestTo("http://model.test/api/embed"))
                .andRespond(withSuccess("{\"embeddings\":[]}", MediaType.APPLICATION_JSON));
        server.expect(requestTo("http://model.test/api/embed"))
                .andRespond(withSuccess("{\"embeddings\":[[1,2]]}", MediaType.APPLICATION_JSON));
        for (int i = 0; i < 2; i++) {
            var failure = assertThrows(ResponseStatusException.class, () -> embeddings.embed("test"));
            assertEquals(502, failure.getStatusCode().value());
        }
        server.verify();
    }

    @Test
    void preservesInputOrderInOneRequest() throws Exception {
        var first = new float[1024];
        var second = new float[1024];
        first[1] = 1;
        second[9] = 1;
        String body = mapper.writeValueAsString(Map.of("embeddings", List.of(first, second)));
        server.expect(requestTo("http://model.test/api/embed"))
                .andRespond(withSuccess(body, MediaType.APPLICATION_JSON));
        var result = embeddings.embedBatch(List.of("first", "second"));
        assertArrayEquals(first, result.getFirst());
        assertArrayEquals(second, result.getLast());
        server.verify();
    }
}
