package com.spring.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.spring.repository.Bm25Index;
import com.spring.repository.NoteChunks;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Runs without Pinecone, Ollama or OpenAI: only the local chunks, BM25 and RRF. */
class HybridRetrievalTest {

    private final NoteChunks chunks = new NoteChunks();
    private final Bm25Index bm25 = new Bm25Index(chunks);

    @Test
    void rrfPutsAChunkFoundByBothRetrieversOnTop() {
        List<String> semantic = List.of("billing", "createTask", "permissions");
        List<String> lexical = List.of("checkTaskLimit", "taskLimits", "createTask");

        List<String> fused = HybridRetriever.rrf(List.of(semantic, lexical));

        assertEquals("createTask", fused.get(0));      // rank 2 + rank 3 beats a single rank 1
        assertEquals(5, fused.size());                  // every chunk from both lists, no duplicates
    }

    @Test
    void bm25FindsAnExactIdentifier() {
        List<String> ids = bm25.search("marked.parse", 3);

        assertFalse(ids.isEmpty());
        assertTrue(chunks.get(ids.get(0)).getText().contains("marked.parse"));
    }

    @Test
    void everyGoldenQuestionPointsToAtLeastOneChunk() {
        var evaluator = new RagEvaluator(null, chunks, new ObjectMapper());
        // A phrase that matches no chunk would make recall 0 for that question in every mode
        evaluator.goldenSet().forEach(q -> assertFalse(evaluator.relevantIds(q).isEmpty(), q.question()));
    }
}
