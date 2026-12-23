package com.gatepass.rag;

import com.fasterxml.jackson.databind.JsonNode;
import com.gatepass.config.AppProperties;
import com.gatepass.dto.ChatTurn;
import com.gatepass.exception.ApiException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * The ONLY class that talks to Google's Gemini API. The API key is read from the environment, sent in a
 * request header (not in the URL, so it never lands in logs) and never leaves the backend.
 */
@Component
public class GeminiClient {

    /** Smaller vectors = less storage and faster search; 768 is plenty for short documents. */
    static final int DIMENSIONS = 768;

    private static final Logger log = LoggerFactory.getLogger(GeminiClient.class);

    private final AppProperties.Gemini cfg;
    private final RestClient http;

    public GeminiClient(AppProperties props) {
        this.cfg = props.gemini();
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(5_000);
        factory.setReadTimeout(40_000);
        this.http = RestClient.builder()
                .requestFactory(factory)
                .baseUrl(cfg.baseUrl())
                .defaultHeader("x-goog-api-key", cfg.apiKey() == null ? "" : cfg.apiKey())
                .build();
    }

    public boolean isConfigured() {
        return cfg.apiKey() != null && !cfg.apiKey().isBlank();
    }

    /** Embeds a user question. taskType tells the model this is a search query. */
    public float[] embedQuery(String text) {
        requireConfigured();
        Map<String, Object> body = Map.of(
                "model", "models/" + cfg.embedModel(),
                "content", content(text),
                "taskType", "RETRIEVAL_QUERY",
                "outputDimensionality", DIMENSIONS);
        JsonNode res = post("/models/" + cfg.embedModel() + ":embedContent", body);
        return toVector(res.path("embedding").path("values"));
    }

    /** Embeds many documents in one HTTP call (batch endpoint). Result order matches input order. */
    public List<float[]> embedDocuments(List<String> texts) {
        requireConfigured();
        List<Map<String, Object>> requests = new ArrayList<>();
        for (String t : texts) {
            requests.add(Map.of(
                    "model", "models/" + cfg.embedModel(),
                    "content", content(t),
                    "taskType", "RETRIEVAL_DOCUMENT",
                    "outputDimensionality", DIMENSIONS));
        }
        JsonNode res = post("/models/" + cfg.embedModel() + ":batchEmbedContents", Map.of("requests", requests));
        List<float[]> vectors = new ArrayList<>();
        for (JsonNode e : res.path("embeddings")) {
            vectors.add(toVector(e.path("values")));
        }
        return vectors;
    }

    /** Asks the chat model. systemPrompt = the rules; history = earlier turns; userMessage = context + question. */
    public String generate(String systemPrompt, List<ChatTurn> history, String userMessage) {
        requireConfigured();
        List<Map<String, Object>> contents = new ArrayList<>();
        for (ChatTurn turn : history) {
            contents.add(Map.of("role", "assistant".equals(turn.role()) ? "model" : "user",
                    "parts", List.of(Map.of("text", turn.text()))));
        }
        contents.add(Map.of("role", "user", "parts", List.of(Map.of("text", userMessage))));

        Map<String, Object> body = Map.of(
                "systemInstruction", Map.of("parts", List.of(Map.of("text", systemPrompt))),
                "contents", contents,
                "generationConfig", Map.of("temperature", 0.2));
        JsonNode res = post("/models/" + cfg.chatModel() + ":generateContent", body);

        StringBuilder sb = new StringBuilder();
        for (JsonNode part : res.path("candidates").path(0).path("content").path("parts")) {
            sb.append(part.path("text").asText(""));
        }
        String answer = sb.toString().trim();
        return answer.isEmpty() ? "I couldn't put an answer together for that. Try rephrasing your question." : answer;
    }

    private JsonNode post(String path, Object body) {
        try {
            JsonNode res = http.post().uri(path).contentType(MediaType.APPLICATION_JSON).body(body)
                    .retrieve().body(JsonNode.class);
            if (res == null) {
                throw ApiException.upstream("The AI service returned an empty response.");
            }
            return res;
        } catch (RestClientException e) {
            // Log the cause for developers; the user only ever sees a generic message.
            log.warn("Gemini request to {} failed: {}", path, e.getMessage());
            throw ApiException.upstream("The AI service is unavailable right now. Please try again shortly.");
        }
    }

    private void requireConfigured() {
        if (!isConfigured()) {
            throw ApiException.upstream("The chatbot is not configured yet (GEMINI_API_KEY is missing on the server).");
        }
    }

    private static Map<String, Object> content(String text) {
        return Map.of("parts", List.of(Map.of("text", text)));
    }

    private static float[] toVector(JsonNode values) {
        if (!values.isArray() || values.isEmpty()) {
            throw ApiException.upstream("The AI service returned an invalid embedding.");
        }
        float[] v = new float[values.size()];
        for (int i = 0; i < v.length; i++) {
            v[i] = (float) values.get(i).asDouble();
        }
        return v;
    }
}
