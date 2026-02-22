package com.sharqdb;

import com.sharqdb.model.SearchRequest;
import com.sharqdb.model.SearchResult;
import com.sharqdb.quantum.CircuitTemplate;
import com.sharqdb.quantum.LocalSimulator;
import com.sharqdb.quantum.TemplateEngine;
import com.sharqdb.service.SharQSearchService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests for SharQDB quantum CMP search.
 */
class SharQDbTests {

    private LocalSimulator simulator;
    private CircuitTemplate circuitTemplate;
    private TemplateEngine templateEngine;
    private SharQSearchService searchService;

    @BeforeEach
    void setUp() {
        simulator = new LocalSimulator();
        circuitTemplate = new CircuitTemplate();
        templateEngine = new TemplateEngine();
        searchService = new SharQSearchService(simulator, circuitTemplate, templateEngine, "src/test/resources/data");
    }

    // --- CircuitTemplate tests ---

    @Test
    void testToBitArray_FR() {
        boolean[] bits = circuitTemplate.toBitArray("FR", 2);
        assertEquals(16, bits.length);
        // F = 0x46 = 01000110, R = 0x52 = 01010010
        assertFalse(bits[0]);  // F bit 7 = 0
        assertTrue(bits[1]);   // F bit 6 = 1
        assertFalse(bits[2]);  // F bit 5 = 0
        assertFalse(bits[3]);  // F bit 4 = 0
        assertFalse(bits[4]);  // F bit 3 = 0
        assertTrue(bits[5]);   // F bit 2 = 1
        assertTrue(bits[6]);   // F bit 1 = 1
        assertFalse(bits[7]);  // F bit 0 = 0
    }

    // --- LocalSimulator CMP tests ---

    @Test
    void testCmp_FRvsFR_match() {
        boolean[] fr = circuitTemplate.toBitArray("FR", 2);
        assertEquals(1.0, simulator.executeCmp(fr, fr));
    }

    @Test
    void testCmp_FRvsCA_noMatch() {
        boolean[] fr = circuitTemplate.toBitArray("FR", 2);
        boolean[] ca = circuitTemplate.toBitArray("CA", 2);
        assertEquals(0.0, simulator.executeCmp(fr, ca));
    }

    @Test
    void testCmp_allPairs_4countries() {
        String[] codes = {"FR", "CA", "EN", "US"};
        for (String a : codes) {
            for (String b : codes) {
                boolean[] bitsA = circuitTemplate.toBitArray(a, 2);
                boolean[] bitsB = circuitTemplate.toBitArray(b, 2);
                double result = simulator.executeCmp(bitsA, bitsB);
                if (a.equals(b)) {
                    assertEquals(1.0, result, a + " should match itself");
                } else {
                    assertEquals(0.0, result, a + " should NOT match " + b);
                }
            }
        }
    }

    // --- End-to-end search tests (legacy GET) ---

    @Test
    void testSearch_FR_in_4countries() throws Exception {
        SearchResult result = searchService.search("FR", "4_countries");
        assertEquals(1, result.getMatches().size());
        assertEquals("FR", result.getMatches().get(0).getCode());
        assertEquals(0, result.getMatches().get(0).getRowIndex());
        assertEquals(4, result.getCircuitsExecuted());
    }

    @Test
    void testSearch_US_in_4countries() throws Exception {
        SearchResult result = searchService.search("US", "4_countries");
        assertEquals(1, result.getMatches().size());
        assertEquals("US", result.getMatches().get(0).getCode());
    }

    @Test
    void testSearch_CA_in_4countries() throws Exception {
        SearchResult result = searchService.search("CA", "4_countries");
        assertEquals(1, result.getMatches().size());
        assertEquals("CA", result.getMatches().get(0).getCode());
    }

    @Test
    void testSearch_EN_in_4countries() throws Exception {
        SearchResult result = searchService.search("EN", "4_countries");
        assertEquals(1, result.getMatches().size());
        assertEquals("EN", result.getMatches().get(0).getCode());
    }

    @Test
    void testSearch_XX_notFound() throws Exception {
        SearchResult result = searchService.search("XX", "4_countries");
        assertEquals(0, result.getMatches().size());
        assertEquals(4, result.getCircuitsExecuted());
    }

    @Test
    void testSearch_allCountries_each() throws Exception {
        String[] codes = {"FR", "CA", "EN", "US"};
        for (String code : codes) {
            SearchResult result = searchService.search(code, "4_countries");
            assertEquals(1, result.getMatches().size(),
                    "Should find exactly one match for " + code);
            assertEquals(code, result.getMatches().get(0).getCode());
        }
    }

    // --- 6 cities dataset tests ---

    @Test
    void testSearch_Paris_in_6cities() throws Exception {
        SearchResult result = searchService.search("Paris", "6_cities");
        assertEquals(1, result.getMatches().size());
        assertEquals("Paris", result.getMatches().get(0).getCode());
    }

    @Test
    void testSearch_Laval_in_6cities() throws Exception {
        SearchResult result = searchService.search("Laval", "6_cities");
        assertEquals(1, result.getMatches().size());
        assertEquals("Laval", result.getMatches().get(0).getCode());
    }

    @Test
    void testSearch_London_in_6cities() throws Exception {
        SearchResult result = searchService.search("London", "6_cities");
        assertEquals(1, result.getMatches().size());
        assertEquals("London", result.getMatches().get(0).getCode());
    }

    @Test
    void testSearch_Tokyo_notFound_in_6cities() throws Exception {
        SearchResult result = searchService.search("Tokyo", "6_cities");
        assertEquals(0, result.getMatches().size());
    }

    // --- Qubit count tests ---

    @Test
    void testQubitCount_2bytes() {
        assertEquals(33, circuitTemplate.getQubitCount(2));
    }

    @Test
    void testQubitCount_9bytes() {
        assertEquals(145, circuitTemplate.getQubitCount(9));
    }

    // --- TemplateEngine tests ---

    @Test
    void testTemplateEngine_standardQubitCount() {
        // 8 bits: 2*8 + 1 + max(0, 8-2) = 23
        assertEquals(23, templateEngine.getQubitCount(TemplateEngine.Template.STANDARD, 8));
    }

    @Test
    void testTemplateEngine_optimizedQubitCount() {
        // 8 bits: 2*8 = 16
        assertEquals(16, templateEngine.getQubitCount(TemplateEngine.Template.OPTIMIZED, 8));
    }

    @Test
    void testTemplateEngine_optimized32QubitCount() {
        // 16 bits: 2*16 = 32
        assertEquals(32, templateEngine.getQubitCount(TemplateEngine.Template.OPTIMIZED32, 16));
    }

    @Test
    void testTemplateEngine_buildStandardCircuit() {
        boolean[] q = circuitTemplate.toBitArray("F", 1);
        boolean[] d = circuitTemplate.toBitArray("C", 1);
        var circuit = templateEngine.buildCircuit(TemplateEngine.Template.STANDARD, q, d);
        assertEquals(23, circuit.get("qubits").asInt());
        assertNotNull(circuit.get("circuit"));
        assertTrue(circuit.get("circuit").size() > 0);
    }

    @Test
    void testTemplateEngine_buildOptimizedCircuit() {
        boolean[] q = circuitTemplate.toBitArray("F", 1);
        boolean[] d = circuitTemplate.toBitArray("C", 1);
        var circuit = templateEngine.buildCircuit(TemplateEngine.Template.OPTIMIZED, q, d);
        assertEquals(16, circuit.get("qubits").asInt());
    }

    @Test
    void testTemplateEngine_buildOptimized32Circuit() {
        boolean[] q = circuitTemplate.toBitArray("FR", 2);
        boolean[] d = circuitTemplate.toBitArray("CA", 2);
        var circuit = templateEngine.buildCircuit(TemplateEngine.Template.OPTIMIZED32, q, d);
        assertEquals(32, circuit.get("qubits").asInt());
    }

    // --- POST /search tests (inline dataset) ---

    @Test
    void testPostSearch_standard_match() {
        SearchRequest req = new SearchRequest();
        req.setQuery("CA");
        req.setTemplate("standard");
        req.setDataset(List.of("FR", "CA", "EN", "US"));

        SearchResult result = searchService.search(req);
        assertEquals(1, result.getMatches().size());
        assertEquals("CA", result.getMatches().get(0).getValue());
        assertEquals(1, result.getMatches().get(0).getIndex());
        assertEquals(4, result.getCircuitsExecuted());
        assertEquals("standard", result.getTemplate());
        assertEquals("LocalSimulator", result.getExecutor());
    }

    @Test
    void testPostSearch_optimized_match() {
        SearchRequest req = new SearchRequest();
        req.setQuery("F");
        req.setTemplate("optimized");
        req.setDataset(List.of("F", "C"));

        SearchResult result = searchService.search(req);
        assertEquals(1, result.getMatches().size());
        assertEquals("F", result.getMatches().get(0).getValue());
        assertEquals(0, result.getMatches().get(0).getIndex());
        assertEquals(16, result.getQubitsPerCircuit());
    }

    @Test
    void testPostSearch_optimized32_match() {
        SearchRequest req = new SearchRequest();
        req.setQuery("CA");
        req.setTemplate("optimized32");
        req.setDataset(List.of("FR", "CA", "EN", "US"));

        SearchResult result = searchService.search(req);
        assertEquals(1, result.getMatches().size());
        assertEquals("CA", result.getMatches().get(0).getValue());
        assertEquals(32, result.getQubitsPerCircuit());
        assertEquals("optimized32", result.getTemplate());
    }

    @Test
    void testPostSearch_optimized32_noMatch() {
        SearchRequest req = new SearchRequest();
        req.setQuery("XX");
        req.setTemplate("optimized32");
        req.setDataset(List.of("FR", "CA", "EN", "US"));

        SearchResult result = searchService.search(req);
        assertEquals(0, result.getMatches().size());
        assertEquals(4, result.getCircuitsExecuted());
    }

    @Test
    void testPostSearch_allTemplates_match() {
        for (String tmpl : List.of("standard", "optimized", "optimized32")) {
            SearchRequest req = new SearchRequest();
            req.setQuery("CA");
            req.setTemplate(tmpl);
            req.setDataset(List.of("FR", "CA", "EN", "US"));

            SearchResult result = searchService.search(req);
            assertEquals(1, result.getMatches().size(),
                    "Template " + tmpl + " should find CA");
            assertEquals("CA", result.getMatches().get(0).getValue());
        }
    }

    // --- Template parsing ---

    @Test
    void testTemplateFromString() {
        assertEquals(TemplateEngine.Template.STANDARD, TemplateEngine.Template.fromString("standard"));
        assertEquals(TemplateEngine.Template.OPTIMIZED, TemplateEngine.Template.fromString("optimized"));
        assertEquals(TemplateEngine.Template.OPTIMIZED32, TemplateEngine.Template.fromString("optimized32"));
        assertEquals(TemplateEngine.Template.STANDARD, TemplateEngine.Template.fromString(null));
        assertEquals(TemplateEngine.Template.STANDARD, TemplateEngine.Template.fromString("unknown"));
    }
}
