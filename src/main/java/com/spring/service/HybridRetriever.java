package com.spring.service;

import com.spring.model.RetrievalMode;
import com.spring.repository.Bm25Index;
import com.spring.repository.NoteChunks;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Finds the chunks for a question in one of three ways:
 * SEMANTIC (Pinecone, by meaning), LEXICAL (BM25, by exact words),
 * or HYBRID (both lists fused with Reciprocal Rank Fusion).
 */
@Service
public class HybridRetriever {

    /** RRF smoothing constant: keeps one retriever's rank 1 from outweighing agreement between both. */
    static final int RRF_K = 60;

    private final VectorStore vectorStore;
    private final Bm25Index bm25;
    private final NoteChunks chunks;

    public HybridRetriever(VectorStore vectorStore, Bm25Index bm25, NoteChunks chunks) {
        this.vectorStore = vectorStore;
        this.bm25 = bm25;
        this.chunks = chunks;
    }

    public List<Document> retrieve(String question, RetrievalMode mode, int k) {
        List<String> ids = switch (mode) {
            case SEMANTIC -> semanticIds(question, k);
            case LEXICAL -> bm25.search(question, k);
            // Each side looks deeper (2k) so a chunk ranked lower by one retriever can still be fused in
            case HYBRID -> rrf(List.of(semanticIds(question, 2 * k), bm25.search(question, 2 * k)))
                    .stream().limit(k).toList();
        };
        return ids.stream().map(chunks::get).filter(Objects::nonNull).toList();
    }

    private List<String> semanticIds(String question, int k) {
        return vectorStore.similaritySearch(SearchRequest.builder().query(question).topK(k).build())
                .stream().map(Document::getId).toList();
    }

    /** Reciprocal Rank Fusion: score(id) = sum over lists of 1 / (RRF_K + rank), rank starting at 1. */
    static List<String> rrf(List<List<String>> rankings) {
        // LinkedHashMap + stable sort: on a tie, the chunk seen first (semantic list) stays first
        Map<String, Double> score = new LinkedHashMap<>();
        for (List<String> ranking : rankings) {
            for (int i = 0; i < ranking.size(); i++) {
                score.merge(ranking.get(i), 1.0 / (RRF_K + i + 1), Double::sum);
            }
        }
        return score.entrySet().stream()
                .sorted(Map.Entry.<String, Double>comparingByValue().reversed())
                .map(Map.Entry::getKey)
                .toList();
    }
}
