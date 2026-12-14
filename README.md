# Spring AI RAG with Pinecone and a Tool-Calling Agent

A Spring Boot + Spring AI service that answers questions from a notes file using Retrieval-Augmented Generation (RAG), plus a small agent that decides by itself when to call tools.

## Features

- **RAG endpoint** (`GET /rag`): finds the top 3 chunks, puts them in the prompt and asks the LLM. Three retrieval modes:
  - `semantic`: Pinecone vector search (finds by meaning)
  - `lexical`: in-memory Lucene BM25 index (finds exact words such as `marked.parse`)
  - `hybrid` (default): both lists fused with Reciprocal Rank Fusion, `score = sum of 1 / (60 + rank)`, so a chunk both retrievers agree on rises to the top
- **Retrieval evaluation** (`GET /rag/eval`): runs a 10-question golden set (`golden-set.json`) through all three modes and reports Recall@K, Precision@K, Hit rate, MRR and nDCG
- **Idempotent ingestion**: `DataLoader` splits `spring-notes.txt` into 100-token chunks and upserts them with an id derived from the chunk text, so reloading never creates duplicates
- **Tool-calling agent** (`GET /agent`): the model chooses between three `@Tool` methods (`searchSpringNotes`, `currentDateTime`, `countLetter`) or answers directly. Spring AI runs the tool-call loop
- **Provider switch by config**: chat runs on OpenAI `gpt-4o-mini` or local Ollama `llama3.2:3b` with one property

## Tech stack

| Part | Version / choice |
|---|---|
| Java | 17 |
| Spring Boot | 3.3.5 |
| Spring AI | 1.0.1 |
| Chat model | OpenAI `gpt-4o-mini` (or Ollama `llama3.2:3b`) |
| Embedding model | Ollama `nomic-embed-text` (768 dimensions) |
| Vector store | Pinecone (index `springai3`, 768, cosine) |
| Keyword search | Apache Lucene 9.12 (BM25, in memory) |

## Project structure

```
com.spring
├── Application.java
├── controller/   RagRestController, AgentController   HTTP only
├── service/      RagService          retrieve → prompt → LLM
│                 HybridRetriever     semantic / lexical / hybrid (RRF)
│                 RagEvaluator        golden set → metrics per mode
│                 AgentService        tool-calling agent
├── repository/   NoteChunks          notes → chunks with stable ids
│                 Bm25Index           Lucene BM25 index in memory
├── model/        RetrievalMode, GoldenQuestion
├── tools/        NotesTools          @Tool methods for the agent
├── config/       HttpTimeoutConfig   120s read timeout for Ollama calls
├── beans/        DataLoader          one-time upsert of the chunks to Pinecone
└── util/         RagMetrics          Recall, Precision, Hit rate, MRR, nDCG
```

## Run locally

1. Install [Ollama](https://ollama.com) and pull the embedding model (and the chat model if you want local chat):
   ```
   ollama pull nomic-embed-text
   ollama pull llama3.2:3b
   ```
2. Create a Pinecone index named `springai3` with dimension **768** and metric **cosine**.
3. Set environment variables: `PINECONE_API_KEY` and `OPENAI_API_KEY`.
4. First run only: set `data.loader.enabled: true` in `application.yaml`, start the app once to load the notes, then set it back to `false`.
5. Start the app:
   ```
   ./mvnw spring-boot:run
   ```

To use local chat instead of OpenAI, set `spring.ai.model.chat: ollama`.

## Endpoints

| Method | Path | What it does |
|---|---|---|
| GET | `/rag?question=...&mode=hybrid` | RAG answer from the notes; `mode` is `semantic`, `lexical` or `hybrid` (default) |
| GET | `/rag/eval?k=3` | Retrieval scores for all three modes on the golden set (no LLM call) |
| GET | `/agent?question=...` | Agent: may call a tool, then answers |

Examples:

```
http://localhost:8080/rag?question=What happens when the user clicks Generate?
http://localhost:8080/rag?question=Where is marked.parse used?&mode=lexical
http://localhost:8080/rag/eval?k=3
http://localhost:8080/agent?question=How many r are in the word strawberry?
```

## Retrieval results

`GET /rag/eval?k=3` on the 10-question golden set (23 chunks):

| Mode | Recall@3 | Precision@3 | Hit rate@3 | MRR | nDCG@3 |
|---|---|---|---|---|---|
| semantic (Pinecone) | 0.75 | 0.333 | 0.8 | 0.700 | 0.688 |
| lexical (BM25) | 0.70 | 0.300 | 0.8 | 0.633 | 0.619 |
| **hybrid (RRF)** | **0.75** | **0.333** | **0.8** | **0.800** | **0.753** |

Hybrid found the same chunks as semantic search but ranked the right chunk higher: MRR went from 0.70 to 0.80 (+14%) and nDCG@3 from 0.688 to 0.753. The golden set is small, so read these as a direction, not a benchmark.

## What I learned

- **Duplicate vectors** (115 instead of 23) pushed one chunk into all top 3 results. A content-based id plus upsert fixed it
- **A 10-second timeout** came from OkHttp, pulled in by the Pinecone client. A `RestClientCustomizer` with a 120s read timeout fixed it
- **Small local models** (3B) picked the wrong tools and hallucinated; `gpt-4o-mini` made the right tool calls with the same code
- **LLMs see tokens, not letters**: the model said "strawberry" has 2 r's until a `countLetter` tool did the counting
- Spring AI retries only the chat call, and only on 5xx errors, not on timeouts
- **Hybrid search helps ranking more than recall** here: BM25 alone was the weakest mode, yet fusing it with vectors put the right chunk first more often (MRR 0.70 → 0.80)
- **RRF needs no score tuning**: it uses only rank positions, so BM25 scores and cosine scores never have to be put on one scale
- **A golden set keyed by phrases, not ids**, survives re-chunking: a chunk is relevant when it contains the expected phrase
