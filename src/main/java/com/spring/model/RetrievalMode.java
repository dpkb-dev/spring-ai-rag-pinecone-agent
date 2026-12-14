package com.spring.model;

/** How chunks are found: by meaning (Pinecone), by exact words (BM25), or both fused with RRF. */
public enum RetrievalMode { SEMANTIC, LEXICAL, HYBRID }
