package com.sharqdb.service;

import com.sharqdb.model.Dataset;
import com.sharqdb.model.SearchRequest;
import com.sharqdb.model.SearchResult;
import com.sharqdb.quantum.CircuitTemplate;
import com.sharqdb.quantum.QuantumExecutor;
import com.sharqdb.quantum.TemplateEngine;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Orchestrator for SharQDB quantum search.
 */
@Service
public class SharQSearchService {

    private static final Logger log = LoggerFactory.getLogger(SharQSearchService.class);
    private static final double MATCH_THRESHOLD = 0.5;

    private final QuantumExecutor executor;
    private final CircuitTemplate circuitTemplate;
    private final TemplateEngine templateEngine;
    private final Path dataDir;

    public SharQSearchService(QuantumExecutor executor,
                               CircuitTemplate circuitTemplate,
                               TemplateEngine templateEngine,
                               @Value("${sharqdb.data-dir:data}") String dataDir) {
        this.executor = executor;
        this.circuitTemplate = circuitTemplate;
        this.templateEngine = templateEngine;
        this.dataDir = Path.of(dataDir);
        log.info("SharQSearchService initialized with executor: {}", executor.getName());
    }

    /**
     * New POST /search — inline dataset, template selection.
     */
    public SearchResult search(SearchRequest request) {
        long startTime = System.currentTimeMillis();

        String query = request.getQuery();
        List<String> dataset = request.getDataset();
        TemplateEngine.Template template = TemplateEngine.Template.fromString(request.getTemplate());

        log.info("POST /search: query='{}', template={}, dataset={} rows",
                query, template, dataset.size());

        // Determine byte length for comparison
        int maxBytes = query.getBytes(StandardCharsets.UTF_8).length;
        for (String val : dataset) {
            maxBytes = Math.max(maxBytes, val.getBytes(StandardCharsets.UTF_8).length);
        }

        // For optimized32, enforce 2 bytes
        if (template == TemplateEngine.Template.OPTIMIZED32) {
            maxBytes = Math.max(maxBytes, 2);
        }

        int nBits = maxBytes * 8;
        int qubitsPerCircuit = templateEngine.getQubitCount(template, nBits);

        log.info("Comparison: {} bytes = {} bits, {} qubits/circuit (template={})",
                maxBytes, nBits, qubitsPerCircuit, template);

        // Log bit encoding
        boolean[] queryBits = circuitTemplate.toBitArray(query, maxBytes);
        logBits("Query '" + query + "'", queryBits);

        List<SearchResult.Match> matches = new ArrayList<>();

        for (int i = 0; i < dataset.size(); i++) {
            String value = dataset.get(i);
            boolean[] dataBits = circuitTemplate.toBitArray(value, maxBytes);
            logBits("Data[" + i + "] '" + value + "'", dataBits);

            // Build circuit via template engine (logs the JSON)
            var circuitJson = templateEngine.buildCircuit(template, queryBits, dataBits);
            log.info("Circuit for row {}: {} gates", i, circuitJson.get("circuit").size());

            // Execute with template
            double confidence = executor.executeCmp(queryBits, dataBits, template);

            // For optimized templates, the executor returns raw confidence
            // On real hardware, this is the product of individual qubit match probabilities
            log.info("Row {} '{}': confidence={}", i, value, confidence);

            if (confidence >= MATCH_THRESHOLD) {
                matches.add(new SearchResult.Match(i, value, value, confidence));
                log.info("  ✓ MATCH: row {} '{}' (confidence: {})", i, value, confidence);
            }
        }

        long elapsed = System.currentTimeMillis() - startTime;

        SearchResult result = new SearchResult();
        result.setQuery(query);
        result.setTemplate(template.name().toLowerCase());
        result.setDataset(String.join(",", dataset));
        result.setQubitsPerCircuit(qubitsPerCircuit);
        result.setTotalRows(dataset.size());
        result.setCircuitsExecuted(dataset.size());
        result.setExecutionTimeMs(elapsed);
        result.setExecutor(executor.getName());
        result.setMatches(matches);

        log.info("Search complete: {} matches in {}ms using {}", matches.size(), elapsed, executor.getName());
        return result;
    }

    /**
     * Legacy file-based search (kept for backward compat with GET endpoint).
     */
    public SearchResult search(String query, String datasetName) throws IOException {
        long startTime = System.currentTimeMillis();

        Dataset dataset = Dataset.load(datasetName, dataDir);
        List<Dataset.Entry> entries = dataset.getEntries();
        List<SearchResult.Match> matches = new ArrayList<>();

        log.info("Searching '{}' in dataset '{}' ({} rows) using {}",
                query, datasetName, entries.size(), executor.getName());

        for (Dataset.Entry entry : entries) {
            int compBytes = circuitTemplate.getComparisonBytes(query, entry.getCode());
            boolean[] queryBits = circuitTemplate.toBitArray(query, compBytes);
            boolean[] dataBits = circuitTemplate.toBitArray(entry.getCode(), compBytes);

            double confidence = executor.executeCmp(queryBits, dataBits);

            if (confidence >= MATCH_THRESHOLD) {
                matches.add(new SearchResult.Match(
                        entry.getIndex(), entry.getCode(), entry.getName(), confidence));
                log.info("  ✓ MATCH: row {} '{}' (confidence: {})", entry.getIndex(), entry.getCode(), confidence);
            }
        }

        long elapsed = System.currentTimeMillis() - startTime;

        SearchResult result = new SearchResult();
        result.setQuery(query);
        result.setDataset(datasetName);
        result.setTemplate("standard");
        result.setTotalRows(entries.size());
        result.setCircuitsExecuted(entries.size());
        result.setExecutionTimeMs(elapsed);
        result.setExecutor(executor.getName());
        result.setMatches(matches);

        log.info("Search complete: {} matches in {}ms", matches.size(), elapsed);
        return result;
    }

    private void logBits(String label, boolean[] bits) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < bits.length; i++) {
            sb.append(bits[i] ? '1' : '0');
            if ((i + 1) % 8 == 0 && i + 1 < bits.length) sb.append(' ');
        }
        log.info("  Bits {}: {}", label, sb);
    }
}
