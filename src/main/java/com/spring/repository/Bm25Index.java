package com.spring.repository;

import org.apache.lucene.analysis.Analyzer;
import org.apache.lucene.analysis.standard.StandardAnalyzer;
import org.apache.lucene.document.Field;
import org.apache.lucene.document.StringField;
import org.apache.lucene.document.TextField;
import org.apache.lucene.index.DirectoryReader;
import org.apache.lucene.index.IndexWriter;
import org.apache.lucene.index.IndexWriterConfig;
import org.apache.lucene.queryparser.classic.ParseException;
import org.apache.lucene.queryparser.classic.QueryParser;
import org.apache.lucene.search.IndexSearcher;
import org.apache.lucene.search.ScoreDoc;
import org.apache.lucene.store.ByteBuffersDirectory;
import org.apache.lucene.store.Directory;
import org.springframework.ai.document.Document;
import org.springframework.stereotype.Repository;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.List;

/**
 * Lexical (keyword) search over the note chunks. Lucene ranks with BM25 by default:
 * exact words count, rare words count more, long chunks get a small penalty.
 * The index lives in memory and is rebuilt at startup from NoteChunks.
 */
@Repository
public class Bm25Index {

    private final Directory directory = new ByteBuffersDirectory();
    private final Analyzer analyzer = new StandardAnalyzer();

    public Bm25Index(NoteChunks chunks) {
        try (IndexWriter writer = new IndexWriter(directory, new IndexWriterConfig(analyzer))) {
            for (Document chunk : chunks.all()) {
                var doc = new org.apache.lucene.document.Document();
                doc.add(new StringField("id", chunk.getId(), Field.Store.YES));
                doc.add(new TextField("text", chunk.getText(), Field.Store.NO));
                writer.addDocument(doc);
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** Ids of the best k chunks, best first. */
    public List<String> search(String query, int k) {
        try (DirectoryReader reader = DirectoryReader.open(directory)) {
            IndexSearcher searcher = new IndexSearcher(reader);
            var parsed = new QueryParser("text", analyzer).parse(QueryParser.escape(query));
            List<String> ids = new ArrayList<>();
            for (ScoreDoc hit : searcher.search(parsed, k).scoreDocs) {
                ids.add(searcher.storedFields().document(hit.doc).get("id"));
            }
            return ids;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        } catch (ParseException e) {
            return List.of();
        }
    }
}
