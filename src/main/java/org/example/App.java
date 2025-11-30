package org.example;

import java.util.Scanner;

public class App {

    private static final String CHAT_MODEL_ID = "qwen2.5-1.5b-instruct-mlx";
    private static final String EMBEDDING_MODEL_ID = "text-embedding-nomic-embed-text-v1.5";
    private static final String KNOWLEDGE_FILE = "data/ARINT_RAG_with_weeks.txt";

    public static void main(String[] args) {

        LmStudioClient client = new LmStudioClient();
        RagIndex index = new RagIndex(client, EMBEDDING_MODEL_ID);

        try {
            index.buildFromTextFile(KNOWLEDGE_FILE);
        } catch (Exception e) {
            System.out.println("Failed to build RAG index: " + e.getMessage());
            e.printStackTrace();
            return;
        }

        Scanner scanner = new Scanner(System.in);
        System.out.println("Abba (RAG) — Your Lecture Study Chatbot");
        System.out.println("Type 'exit' to quit.\n");

        while (true) {
            System.out.print("You: ");
            String userInput = scanner.nextLine();

            if (userInput == null) continue;
            if (userInput.trim().equalsIgnoreCase("exit")) break;

            try {
                String context = index.retrieveContext(userInput, 3);

                String systemPrompt = """
                        You are Abba, my study assistant. 
                        Answer using ONLY the lecture context below.
                        If context is insufficient, say you're not sure.

                        CONTEXT:
                        %s
                        """.formatted(context);

                String reply = client.chatWithSystemPrompt(CHAT_MODEL_ID, systemPrompt, userInput);

                System.out.println("Abba: " + reply.trim() + "\n");

            } catch (Exception e) {
                System.out.println("Abba: [error: " + e.getMessage() + "]");
                e.printStackTrace();
            }
        }

        scanner.close();
    }
}
