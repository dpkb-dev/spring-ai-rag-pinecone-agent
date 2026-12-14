package com.spring.util;

import java.util.List;
import java.util.Set;

/**
 * Retrieval quality scores for one question. "retrieved" is the ranked id list the retriever
 * returned; "relevant" is the set of ids a human marked as correct (the golden set).
 */
public final class RagMetrics {

    private RagMetrics() {
    }

    /** Share of the relevant chunks that made it into the top k. */
    public static double recallAtK(List<String> retrieved, Set<String> relevant, int k) {
        if (relevant.isEmpty()) return 0;
        return (double) hitsInTopK(retrieved, relevant, k) / relevant.size();
    }

    /** Share of the top k that is relevant. */
    public static double precisionAtK(List<String> retrieved, Set<String> relevant, int k) {
        if (k == 0) return 0;
        return (double) hitsInTopK(retrieved, relevant, k) / k;
    }

    /** 1 if at least one relevant chunk is in the top k, else 0. */
    public static double hitRateAtK(List<String> retrieved, Set<String> relevant, int k) {
        return hitsInTopK(retrieved, relevant, k) > 0 ? 1 : 0;
    }

    /** 1 / rank of the first relevant chunk (1.0 if it is first, 0.5 if second, 0 if none). */
    public static double reciprocalRank(List<String> retrieved, Set<String> relevant) {
        for (int i = 0; i < retrieved.size(); i++) {
            if (relevant.contains(retrieved.get(i))) return 1.0 / (i + 1);
        }
        return 0;
    }

    /** Rewards relevant chunks near the top: 1.0 when every relevant chunk comes first. */
    public static double ndcgAtK(List<String> retrieved, Set<String> relevant, int k) {
        double dcg = 0;
        for (int i = 0; i < Math.min(k, retrieved.size()); i++) {
            if (relevant.contains(retrieved.get(i))) dcg += discount(i);
        }
        double idcg = 0;
        for (int i = 0; i < Math.min(k, relevant.size()); i++) {
            idcg += discount(i);
        }
        return idcg == 0 ? 0 : dcg / idcg;
    }

    private static long hitsInTopK(List<String> retrieved, Set<String> relevant, int k) {
        return retrieved.stream().limit(k).filter(relevant::contains).count();
    }

    /** 1 / log2(rank + 1), with rank starting at 1. */
    private static double discount(int index) {
        return 1 / (Math.log(index + 2) / Math.log(2));
    }
}
