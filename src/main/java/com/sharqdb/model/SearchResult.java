package com.sharqdb.model;

import java.util.List;

/**
 * Result of a SharQDB quantum search operation.
 */
public class SearchResult {

    private String query;
    private String dataset;
    private String template;
    private int qubitsPerCircuit;
    private int totalRows;
    private int circuitsExecuted;
    private long executionTimeMs;
    private String executor;
    private List<Match> matches;

    public static class Match {
        private int index;
        private String value;
        private String name;
        private double confidence;

        public Match() {}

        public Match(int index, String value, String name, double confidence) {
            this.index = index;
            this.value = value;
            this.name = name;
            this.confidence = confidence;
        }

        // Keep old getters for backward compat during transition
        public int getIndex() { return index; }
        public void setIndex(int index) { this.index = index; }
        public int getRowIndex() { return index; }
        public void setRowIndex(int rowIndex) { this.index = rowIndex; }
        public String getValue() { return value; }
        public void setValue(String value) { this.value = value; }
        public String getCode() { return value; }
        public void setCode(String code) { this.value = code; }
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public double getConfidence() { return confidence; }
        public void setConfidence(double confidence) { this.confidence = confidence; }
    }

    public SearchResult() {}

    public String getQuery() { return query; }
    public void setQuery(String query) { this.query = query; }
    public String getDataset() { return dataset; }
    public void setDataset(String dataset) { this.dataset = dataset; }
    public String getTemplate() { return template; }
    public void setTemplate(String template) { this.template = template; }
    public int getQubitsPerCircuit() { return qubitsPerCircuit; }
    public void setQubitsPerCircuit(int qubitsPerCircuit) { this.qubitsPerCircuit = qubitsPerCircuit; }
    public int getTotalRows() { return totalRows; }
    public void setTotalRows(int totalRows) { this.totalRows = totalRows; }
    public int getCircuitsExecuted() { return circuitsExecuted; }
    public void setCircuitsExecuted(int circuitsExecuted) { this.circuitsExecuted = circuitsExecuted; }
    public long getExecutionTimeMs() { return executionTimeMs; }
    public void setExecutionTimeMs(long executionTimeMs) { this.executionTimeMs = executionTimeMs; }
    public String getExecutor() { return executor; }
    public void setExecutor(String executor) { this.executor = executor; }
    public List<Match> getMatches() { return matches; }
    public void setMatches(List<Match> matches) { this.matches = matches; }
}
