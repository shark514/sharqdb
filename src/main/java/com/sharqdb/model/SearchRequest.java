package com.sharqdb.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

/**
 * POST /search request body.
 *
 * <p>Example:
 * <pre>
 * {
 *   "query": "CA",
 *   "template": "optimized32",
 *   "dataset": ["FR", "CA", "EN", "US"]
 * }
 * </pre></p>
 */
public class SearchRequest {

    private String query;
    private String template;
    private List<String> dataset;

    public String getQuery() { return query; }
    public void setQuery(String query) { this.query = query; }
    public String getTemplate() { return template; }
    public void setTemplate(String template) { this.template = template; }
    public List<String> getDataset() { return dataset; }
    public void setDataset(List<String> dataset) { this.dataset = dataset; }
}
