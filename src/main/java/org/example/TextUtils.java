package org.example;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class TextUtils {

    public static String readTextFile(String path) throws IOException {
        return Files.readString(Path.of(path));
    }

    public static List<String> chunkText(String text, int chunkSizeChars) {
        List<String> chunks = new ArrayList<>();
        text = text.replaceAll("\\s+", " ").trim();

        for (int i = 0; i < text.length(); i += chunkSizeChars) {
            int end = Math.min(text.length(), i + chunkSizeChars);
            chunks.add(text.substring(i, end).trim());
        }
        return chunks;
    }
}
