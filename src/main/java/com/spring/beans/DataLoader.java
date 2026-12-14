package com.spring.beans;

import jakarta.annotation.PostConstruct;
import org.springframework.ai.document.Document;
import org.springframework.ai.reader.TextReader;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

@Configuration
@ConditionalOnProperty(name = "data.loader.enabled", havingValue = "true", matchIfMissing = false)
public class DataLoader {

    @Autowired
    private VectorStore vectorStore;

    @PostConstruct
    public void init(){
        TokenTextSplitter splitter = new TokenTextSplitter(100,100,5,1000,true);
        ClassPathResource resource = new ClassPathResource("spring-notes.txt");
        TextReader reader = new TextReader(resource);
        List<Document> chunks = splitter.split(reader.get());
        // Stable id from the chunk text: loading again overwrites (upsert) instead of adding copies
        List<Document> documents = chunks.stream()
                .map(chunk -> new Document(
                        UUID.nameUUIDFromBytes(chunk.getText().getBytes(StandardCharsets.UTF_8)).toString(),
                        chunk.getText(),
                        chunk.getMetadata()))
                .toList();
        vectorStore.add(documents);

    }
}
