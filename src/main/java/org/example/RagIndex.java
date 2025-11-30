package org.example;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

public class RagIndex {

    private final List<Chunk> chunks = new ArrayList<>();
    private final LmStudioClient client;
    private final String embeddingModel;

    public RagIndex(LmStudioClient client, String embeddingModel) {
        this.client = client;
        this.embeddingModel = embeddingModel;
    }

    public void buildFromTextFile(String path) throws IOException {
        System.out.println("Loading text from: " + path);
        String fullText = TextUtils.readTextFile(path);
        List<String> texts = TextUtils.chunkText(fullText, 800);

        System.out.println("Text length: " + fullText.length());
        System.out.println("Chunks: " + texts.size());

        for (int i = 0; i < texts.size(); i++) {
            System.out.println("Embedding chunk " + (i+1) + " / " + texts.size());
            double[] emb = client.embed(embeddingModel, texts.get(i));
            chunks.add(new Chunk(texts.get(i), emb));
        }
        System.out.println("RAG index built.");
    }

    public String retrieveContext(String question, int topK) throws IOException {
        double[] qEmb = client.embed(embeddingModel, question);

        return chunks.stream()
                .map(c -> new Score(c, LmStudioClient.cosineSimilarity(qEmb, c.embedding)))
                .sorted(Comparator.comparingDouble(s -> -s.score))
                .limit(topK)
                .map(s -> s.chunk.text)
                .collect(Collectors.joining("\n\n---\n\n"));
    }

    private static class Score {
        Chunk chunk;
        double score;
        Score(Chunk c, double s) { chunk = c; score = s; }
    }
}
