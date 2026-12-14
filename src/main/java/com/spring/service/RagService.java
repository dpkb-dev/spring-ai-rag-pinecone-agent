package com.spring.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class RagService {

    private ChatClient chatClient;

    private VectorStore vectorStore;

    private static final Logger log = LoggerFactory.getLogger(RagService.class);

    public RagService(ChatClient.Builder chatClientBuilder,VectorStore vectorStore) {
        this.chatClient = chatClientBuilder.build();
        this.vectorStore = vectorStore;
    }

    public String ask(String question){
        List<Document> documents = vectorStore.similaritySearch(SearchRequest.builder().topK(3).query(question).build());

        //documents.stream().map(Document::getFormattedContent).forEach(System.out::println);

        /*documents.forEach(d -> System.out.printf("score=%.3f  %s%n",
                d.getScore(),
                d.getText().substring(0, Math.min(40, d.getText().length())).replaceAll("\\s+", " ")));*/

        log.info("Found {} documents for question: {}", documents.size(), question);
        documents.forEach(d -> log.info("score={} text={}",
                String.format("%.3f", d.getScore()),
                d.getText().substring(0, Math.min(40, d.getText().length())).replaceAll("\\s+", " ")));

        if(documents.isEmpty()){
            return "Sorry, I don't have enough information to answer that question.";
        }
        String context = documents.stream()
                .limit(3)
                .map(Document::getFormattedContent)
                .collect(Collectors.joining("\n\n"));
        return chatClient.prompt()
                .system("""
                        You are a helpful assistant that provides answers based on the following context:
                        if the context is not relevant, please say "I don't know". Here is the context:
                        """ )
                .user("""
                        Question: 
                        %s
                        
                        Context:
                        %s
                        """.formatted(question,context))
                            .call()
                            .content();
    }
}


