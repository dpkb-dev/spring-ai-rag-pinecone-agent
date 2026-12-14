package com.spring.beans;

import com.spring.repository.NoteChunks;
import jakarta.annotation.PostConstruct;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConditionalOnProperty(name = "data.loader.enabled", havingValue = "true", matchIfMissing = false)
public class DataLoader {

    @Autowired
    private VectorStore vectorStore;

    @Autowired
    private NoteChunks noteChunks;

    @PostConstruct
    public void init(){
        // Chunks carry a stable id from their text (see NoteChunks): loading again overwrites (upsert) instead of adding copies
        vectorStore.add(noteChunks.all());

    }
}
