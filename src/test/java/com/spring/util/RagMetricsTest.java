package com.spring.util;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RagMetricsTest {

    // Retriever returned a, b, c, d in that order; b and d are the correct chunks
    private final List<String> retrieved = List.of("a", "b", "c", "d");
    private final Set<String> relevant = Set.of("b", "d");

    @Test
    void recallCountsHowManyRelevantChunksWereFound() {
        assertEquals(0.5, RagMetrics.recallAtK(retrieved, relevant, 3));   // only b is in the top 3
        assertEquals(1.0, RagMetrics.recallAtK(retrieved, relevant, 4));
    }

    @Test
    void precisionCountsHowMuchOfTheTopKIsRelevant() {
        assertEquals(1.0 / 3, RagMetrics.precisionAtK(retrieved, relevant, 3), 1e-9);
    }

    @Test
    void hitRateIsOneWhenAnyRelevantChunkIsInTopK() {
        assertEquals(0.0, RagMetrics.hitRateAtK(retrieved, relevant, 1));
        assertEquals(1.0, RagMetrics.hitRateAtK(retrieved, relevant, 2));
    }

    @Test
    void reciprocalRankUsesTheFirstRelevantChunk() {
        assertEquals(0.5, RagMetrics.reciprocalRank(retrieved, relevant));   // b is at rank 2
        assertEquals(0.0, RagMetrics.reciprocalRank(retrieved, Set.of("z")));
    }

    @Test
    void ndcgIsOneOnlyWhenRelevantChunksComeFirst() {
        assertEquals(1.0, RagMetrics.ndcgAtK(List.of("b", "d", "a"), relevant, 3), 1e-9);
        double expected = (1 / log2(3)) / (1 + 1 / log2(3));   // b at rank 2, ideal has two hits at ranks 1-2
        assertEquals(expected, RagMetrics.ndcgAtK(retrieved, relevant, 3), 1e-9);
    }

    private static double log2(double x) {
        return Math.log(x) / Math.log(2);
    }
}
