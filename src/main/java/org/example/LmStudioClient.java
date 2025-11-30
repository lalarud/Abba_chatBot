package org.example;

import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

public class LmStudioClient {

    private static final String CHAT_URL = "http://localhost:1234/v1/chat/completions";
    private static final String EMBEDDINGS_URL = "http://localhost:1234/v1/embeddings";
    private static final MediaType JSON = MediaType.get("application/json; charset=utf-8");

    private final OkHttpClient client = new OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(120, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .build();

    private final ObjectMapper mapper = new ObjectMapper();

    // ----------------------------------------------------
    // CHAT
    // ----------------------------------------------------
    public String chat(String model, String userMessage) throws IOException {
        // simple chat without extra system prompt
        return chatWithSystemPrompt(model, null, userMessage);
    }

    public String chatWithSystemPrompt(String model, String systemPrompt, String userMessage) throws IOException {

        // Escape backslashes and newlines so JSON stays valid
        String safeUser = userMessage
                .replace("\\", "\\\\")
                .replace("\"", "'")
                .replace("\r", "\\n")
                .replace("\n", "\\n");

        String safeSystem = systemPrompt == null ? "" : systemPrompt
                .replace("\\", "\\\\")
                .replace("\"", "'")
                .replace("\r", "\\n")
                .replace("\n", "\\n");

        String messagesJson;
        if (systemPrompt == null || systemPrompt.isBlank()) {
            messagesJson = """
                [
                  {"role": "user", "content": "%s"}
                ]
                """.formatted(safeUser);
        } else {
            messagesJson = """
                [
                  {"role": "system", "content": "%s"},
                  {"role": "user", "content": "%s"}
                ]
                """.formatted(safeSystem, safeUser);
        }

        String requestBody = """
            {
              "model": "%s",
              "messages": %s,
              "max_tokens": 512
            }
            """.formatted(model, messagesJson);

        RequestBody body = RequestBody.create(requestBody, JSON);

        Request request = new Request.Builder()
                .url(CHAT_URL)
                .post(body)
                .build();

        try (Response response = client.newCall(request).execute()) {
            String respBody = response.body() != null ? response.body().string() : "";

            if (!response.isSuccessful()) {
                throw new IOException("Chat API error: " + response + " Body: " + respBody);
            }

            JsonNode root = mapper.readTree(respBody);
            JsonNode choices = root.get("choices");
            if (choices == null || !choices.isArray() || choices.isEmpty()) {
                throw new IOException("Unexpected chat JSON: " + respBody);
            }
            return choices.get(0).get("message").get("content").asText();
        }
    }



    // ----------------------------------------------------
    // EMBEDDINGS
    // ----------------------------------------------------
    public double[] embed(String embeddingModel, String text) throws IOException {
        String safeText = text.replace("\"", "'");

        String requestBody = """
                {
                  "model": "%s",
                  "input": "%s"
                }
                """.formatted(embeddingModel, safeText);

        RequestBody body = RequestBody.create(requestBody, JSON);

        Request request = new Request.Builder()
                .url(EMBEDDINGS_URL)
                .post(body)
                .build();

        try (Response response = client.newCall(request).execute()) {
            if (!response.isSuccessful()) {
                throw new IOException("Embeddings API error: " + response);
            }

            String respBody = response.body().string();
            JsonNode root = mapper.readTree(respBody);
            JsonNode data = root.get("data");
            if (data == null || !data.isArray() || data.isEmpty()) {
                throw new IOException("Unexpected embeddings JSON: " + respBody);
            }

            JsonNode embeddingNode = data.get(0).get("embedding");
            List<Double> values = new ArrayList<>();
            for (JsonNode v : embeddingNode) {
                values.add(v.asDouble());
            }

            double[] arr = new double[values.size()];
            for (int i = 0; i < values.size(); i++) {
                arr[i] = values.get(i);
            }
            return arr;
        }
    }

    // ----------------------------------------------------
    // COSINE SIMILARITY
    // ----------------------------------------------------
    public static double cosineSimilarity(double[] a, double[] b) {
        if (a.length != b.length) {
            throw new IllegalArgumentException("Embedding dimension mismatch");
        }

        double dot = 0, na = 0, nb = 0;
        for (int i = 0; i < a.length; i++) {
            dot += a[i] * b[i];
            na += a[i] * a[i];
            nb += b[i] * b[i];
        }
        if (na == 0 || nb == 0) return 0;
        return dot / (Math.sqrt(na) * Math.sqrt(nb));
    }
}
