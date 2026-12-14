package com.spring.repository;

import org.springframework.ai.document.Document;
import org.springframework.ai.reader.TextReader;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Repository;

import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The notes split into chunks, each with a stable id derived from its text.
 * DataLoader writes these chunks to Pinecone; the BM25 index reads the same chunks,
 * so a Pinecone hit and a BM25 hit for the same chunk share one id.
 */
@Repository
public class NoteChunks {

    private final Map<String, Document> byId = new LinkedHashMap<>();

    public NoteChunks() {
        TokenTextSplitter splitter = new TokenTextSplitter(100, 100, 5, 1000, true);
        List<Document> chunks = splitter.split(new TextReader(new ClassPathResource("spring-notes.txt")).get());
        for (Document chunk : chunks) {
            String id = UUID.nameUUIDFromBytes(chunk.getText().getBytes(StandardCharsets.UTF_8)).toString();
            byId.put(id, new Document(id, chunk.getText(), chunk.getMetadata()));
        }
    }

    public List<Document> all() {
        return List.copyOf(byId.values());
    }

    public Document get(String id) {
        return byId.get(id);
    }
}
