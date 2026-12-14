package com.spring.tools;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.document.Document;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Tools the model may call. The model reads each description and decides by itself
 * whether to call a tool, which one, and with what argument.
 */
@Component
public class NotesTools {

    private static final Logger log = LoggerFactory.getLogger(NotesTools.class);

    private final VectorStore vectorStore;

    public NotesTools(VectorStore vectorStore) {
        this.vectorStore = vectorStore;
    }

    @Tool(description = "Search the Spring travel guide notes (controllers, Thymeleaf pages, form flow, "
            + "Spring AI calls). Use it for any question about how the travel guide app works.")
    public String searchSpringNotes(@ToolParam(description = "What to look for, in plain words") String query) {
        log.info("TOOL CALLED: searchSpringNotes(query={})", query);
        List<Document> documents = vectorStore.similaritySearch(SearchRequest.builder().topK(3).query(query).build());
        if (documents.isEmpty()) {
            return "No matching notes found.";
        }
        return documents.stream()
                .map(Document::getText)
                .collect(Collectors.joining("\n\n---\n\n"));
    }

    @Tool(description = "Get the current local date and time.")
    public String currentDateTime() {
        log.info("TOOL CALLED: currentDateTime()");
        return LocalDateTime.now().toString();
    }

    @Tool(description = "Count how many times a letter appears in a word (case-insensitive). "
            + "Use it for any question about counting letters, because you see tokens, not letters.")
    public String countLetter(@ToolParam(description = "The word to look in") String word,
                              @ToolParam(description = "A single letter to count") String letter) {
        log.info("TOOL CALLED: countLetter(word={}, letter={})", word, letter);
        if (letter == null || letter.length() != 1) {
            return "Please give exactly one letter.";
        }
        char target = Character.toLowerCase(letter.charAt(0));
        long count = word.toLowerCase().chars().filter(c -> c == target).count();
        return String.valueOf(count);
    }
}
