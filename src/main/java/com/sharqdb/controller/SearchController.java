package com.sharqdb.controller;

import com.sharqdb.model.SearchRequest;
import com.sharqdb.model.SearchResult;
import com.sharqdb.service.SharQSearchService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;

/**
 * REST endpoints for SharQDB quantum search.
 */
@RestController
public class SearchController {

    private final SharQSearchService searchService;

    public SearchController(SharQSearchService searchService) {
        this.searchService = searchService;
    }

    /**
     * POST /search — new endpoint with inline dataset and template selection.
     */
    @PostMapping("/search")
    public ResponseEntity<?> searchPost(@RequestBody SearchRequest request) {
        if (request.getQuery() == null || request.getDataset() == null || request.getDataset().isEmpty()) {
            return ResponseEntity.badRequest().body(java.util.Map.of("error", "query and dataset are required"));
        }
        try {
            SearchResult result = searchService.search(request);
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            return ResponseEntity.status(500).body(java.util.Map.of(
                    "error", e.getMessage() != null ? e.getMessage() : "Unknown error"));
        }
    }

    /**
     * GET /search — legacy endpoint (file-based dataset).
     */
    @GetMapping("/search")
    public ResponseEntity<SearchResult> searchGet(
            @RequestParam String query,
            @RequestParam(defaultValue = "4_countries") String dataset) {
        try {
            SearchResult result = searchService.search(query, dataset);
            return ResponseEntity.ok(result);
        } catch (IOException e) {
            return ResponseEntity.badRequest().build();
        }
    }
}
