package com.sharqdb.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * Represents a SharQDB dataset loaded from JSON.
 * Each dataset contains entries with a code (the searchable value) and metadata.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class Dataset {

    private String name;
    private String description;
    private String encoding;
    private List<Entry> entries;

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Entry {
        private int index;
        private String code;
        private String hex;
        private String name;
        private int bytes;
        private int bits;

        public int getIndex() { return index; }
        public void setIndex(int index) { this.index = index; }
        public String getCode() { return code; }
        public void setCode(String code) { this.code = code; }
        public String getHex() { return hex; }
        public void setHex(String hex) { this.hex = hex; }
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public int getBytes() { return bytes; }
        public void setBytes(int bytes) { this.bytes = bytes; }
        public int getBits() { return bits; }
        public void setBits(int bits) { this.bits = bits; }

        /**
         * Returns the code as a byte array (ASCII encoding).
         */
        public byte[] getCodeBytes() {
            return code.getBytes(java.nio.charset.StandardCharsets.UTF_8);
        }
    }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getEncoding() { return encoding; }
    public void setEncoding(String encoding) { this.encoding = encoding; }
    public List<Entry> getEntries() { return entries; }
    public void setEntries(List<Entry> entries) { this.entries = entries; }

    /**
     * Loads a dataset from a JSON file in the data/ directory.
     *
     * @param datasetName short name like "4_countries" — maps to "data/sample_{name}.json"
     * @param dataDir     path to the data directory
     * @return parsed Dataset
     */
    public static Dataset load(String datasetName, Path dataDir) throws IOException {
        String filename = "sample_" + datasetName + ".json";
        Path filePath = dataDir.resolve(filename);
        if (!Files.exists(filePath)) {
            throw new IOException("Dataset not found: " + filePath);
        }
        ObjectMapper mapper = new ObjectMapper();
        return mapper.readValue(filePath.toFile(), Dataset.class);
    }
}
