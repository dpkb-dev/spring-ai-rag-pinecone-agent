package com.spring.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.spring.model.GoldenQuestion;
import com.spring.model.RetrievalMode;
import com.spring.repository.NoteChunks;
import com.spring.util.RagMetrics;
import org.springframework.ai.document.Document;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Runs every golden-set question through each retrieval mode and averages the metrics.
 * A chunk counts as relevant when its text contains one of the question's phrases,
 * so the golden set survives a re-chunk (ids change, phrases do not).
 */
@Service
public class RagEvaluator {

    private final HybridRetriever retriever;
    private final NoteChunks chunks;
    private final List<GoldenQuestion> goldenSet;

    public RagEvaluator(HybridRetriever retriever, NoteChunks chunks, ObjectMapper json) {
        this.retriever = retriever;
        this.chunks = chunks;
        try (InputStream in = new ClassPathResource("golden-set.json").getInputStream()) {
            this.goldenSet = json.readValue(in, new TypeReference<List<GoldenQuestion>>() {});
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** mode → metric name → average over the golden set. */
    public Map<String, Map<String, Double>> evaluate(int k) {
        Map<String, Map<String, Double>> report = new LinkedHashMap<>();
        for (RetrievalMode mode : RetrievalMode.values()) {
            double recall = 0, precision = 0, hit = 0, mrr = 0, ndcg = 0;
            for (GoldenQuestion q : goldenSet) {
                List<String> got = retriever.retrieve(q.question(), mode, k).stream().map(Document::getId).toList();
                Set<String> relevant = relevantIds(q);
                recall += RagMetrics.recallAtK(got, relevant, k);
                precision += RagMetrics.precisionAtK(got, relevant, k);
                hit += RagMetrics.hitRateAtK(got, relevant, k);
                mrr += RagMetrics.reciprocalRank(got, relevant);
                ndcg += RagMetrics.ndcgAtK(got, relevant, k);
            }
            int n = goldenSet.size();
            Map<String, Double> scores = new LinkedHashMap<>();
            scores.put("recall@" + k, round(recall / n));
            scores.put("precision@" + k, round(precision / n));
            scores.put("hitRate@" + k, round(hit / n));
            scores.put("mrr", round(mrr / n));
            scores.put("ndcg@" + k, round(ndcg / n));
            report.put(mode.name().toLowerCase(), scores);
        }
        return report;
    }

    List<GoldenQuestion> goldenSet() {
        return goldenSet;
    }

    Set<String> relevantIds(GoldenQuestion q) {
        return chunks.all().stream()
                .filter(c -> q.relevantPhrases().stream().anyMatch(c.getText()::contains))
                .map(Document::getId)
                .collect(Collectors.toSet());
    }

    private static double round(double v) {
        return Math.round(v * 1000) / 1000.0;
    }
}
