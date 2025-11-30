package org.example;

public class Chunk {
    public final String text;
    public final double[] embedding;

    public Chunk(String text, double[] embedding) {
        this.text = text;
        this.embedding = embedding;
    }
}
