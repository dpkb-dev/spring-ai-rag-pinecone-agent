package com.spring.controller;


import com.spring.model.RetrievalMode;
import com.spring.service.RagEvaluator;
import com.spring.service.RagService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
public class RagRestController {

    @Autowired
    private RagService ragService;

    @Autowired
    private RagEvaluator ragEvaluator;

    // mode: semantic (Pinecone), lexical (BM25) or hybrid (both, fused with RRF)
    @GetMapping("/rag")
    public String ask(@RequestParam String question,
                      @RequestParam(defaultValue = "hybrid") String mode){
        return ragService.ask(question, RetrievalMode.valueOf(mode.toUpperCase()));
    }

    // Scores all three modes against the golden set (no LLM call, only retrieval)
    @GetMapping("/rag/eval")
    public Map<String, Map<String, Double>> evaluate(@RequestParam(defaultValue = "3") int k){
        return ragEvaluator.evaluate(k);
    }
}
