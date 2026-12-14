# Spring AI RAG with Pinecone and a Tool-Calling Agent

A Spring Boot + Spring AI service that answers questions from a notes file using Retrieval-Augmented Generation (RAG), plus a small agent that decides by itself when to call tools.

## Features

- **RAG endpoint** (`GET /rag`): embeds the question, takes the top 3 chunks from Pinecone, puts them in the prompt and asks the LLM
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
| GET | `/rag?question=...` | RAG answer from the notes |
| GET | `/agent?question=...` | Agent: may call a tool, then answers |

Examples:

```
http://localhost:8080/rag?question=What happens when the user clicks Generate?
http://localhost:8080/agent?question=How many r are in the word strawberry?
```

## What I learned

- **Duplicate vectors** (115 instead of 23) pushed one chunk into all top 3 results. A content-based id plus upsert fixed it
- **A 10-second timeout** came from OkHttp, pulled in by the Pinecone client. A `RestClientCustomizer` with a 120s read timeout fixed it
- **Small local models** (3B) picked the wrong tools and hallucinated; `gpt-4o-mini` made the right tool calls with the same code
- **LLMs see tokens, not letters**: the model said "strawberry" has 2 r's until a `countLetter` tool did the counting
- Spring AI retries only the chat call, and only on 5xx errors, not on timeouts
