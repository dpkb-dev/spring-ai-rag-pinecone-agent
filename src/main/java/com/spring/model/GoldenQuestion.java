package com.spring.model;

import java.util.List;

/** One golden-set entry: a chunk is correct when its text contains one of the phrases. */
public record GoldenQuestion(String question, List<String> relevantPhrases) {
}
