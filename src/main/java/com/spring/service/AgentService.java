package com.spring.service;

import com.spring.tools.NotesTools;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;

/**
 * Agent version of RagService: the model decides whether to search the notes,
 * check the date, or answer directly. Spring AI runs the tool-call loop.
 */
@Service
public class AgentService {

    private final ChatClient chatClient;

    private final NotesTools notesTools;

    public AgentService(ChatClient.Builder chatClientBuilder, NotesTools notesTools) {
        this.chatClient = chatClientBuilder.build();
        this.notesTools = notesTools;
    }

    public String ask(String question) {
        return chatClient.prompt()
                .system("""
                        You are a helpful assistant.
                        For questions about the Spring travel guide app, call searchSpringNotes and answer only from its result.
                        For questions about the date or time, call currentDateTime.
                        For counting letters in a word, call countLetter.
                        For anything else, answer directly without tools.
                        """)
                .user(question)
                .tools(notesTools)
                .call()
                .content();
    }
}
