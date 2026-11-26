package com.example.airagassistant.service;

import jakarta.annotation.PostConstruct;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.ai.reader.TextReader;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class RagService {

    private final ChatClient chatClient;
    private final VectorStore vectorStore;

    @Value("classpath:/docs/company-info.txt")
    private Resource docsResource;

    public RagService(ChatClient.Builder chatClientBuilder, VectorStore vectorStore) {
        this.chatClient = chatClientBuilder.build();
        this.vectorStore = vectorStore;
    }

    @PostConstruct
    public void init() {
        TextReader reader = new TextReader(docsResource);
        List<Document> docs = reader.get();
        vectorStore.add(docs);
        System.out.println("Loaded " + docs.size() + " documents into VectorStore");
    }

    public String ask(String question) {
        List<Document> similar = vectorStore.similaritySearch(
                SearchRequest.builder().query(question).topK(5).build());

        String context = similar.stream()
                .map(Document::getText)
                .collect(Collectors.joining("\n---\n"));

        return chatClient.prompt()
                .system("You are a helpful assistant. Answer ONLY based on the context below. If the answer is not in the context, say 'I don't know based on the documents I have.'\n\nContext:\n"
                        + context)
                .user(question)
                .call()
                .content();
    }

    public Flux<String> askStream(String question) {
        List<Document> similar = vectorStore.similaritySearch(
                SearchRequest.builder().query(question).topK(5).build());

        String context = similar.stream()
                .map(Document::getText)
                .collect(Collectors.joining("\n---\n"));

        return chatClient.prompt()
                .system("You are a helpful assistant. Answer ONLY based on the context below. If the answer is not in the context, say 'I don't know based on the documents I have.'\n\nContext:\n"
                        + context)
                .user(question)
                .stream()
                .content();
    }
}