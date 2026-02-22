package com.sharqdb.quantum;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.UUID;

/**
 * Azure Quantum REST API client for executing CMP circuits on real quantum hardware.
 *
 * <p>Flow:
 * <ol>
 *   <li>Request a SAS URI for blob storage from the workspace</li>
 *   <li>Upload the IonQ circuit JSON to the blob container</li>
 *   <li>Submit the job referencing the container</li>
 *   <li>Poll until job completes</li>
 *   <li>Download and parse results</li>
 * </ol></p>
 */
public class AzureQuantumClient implements QuantumExecutor {

    private static final Logger log = LoggerFactory.getLogger(AzureQuantumClient.class);
    private static final ObjectMapper mapper = new ObjectMapper();
    private static final String API_VERSION = "2026-01-15-preview";

    private final String endpoint;
    private final String subscriptionId;
    private final String resourceGroup;
    private final String workspace;
    private final String apiKey;
    private final String target;
    private final int shots;
    private final HttpClient httpClient;

    public AzureQuantumClient(String endpoint, String subscriptionId, String resourceGroup,
                               String workspace, String apiKey, String target, int shots) {
        this.endpoint = endpoint.replaceAll("/$", "");
        this.subscriptionId = subscriptionId;
        this.resourceGroup = resourceGroup;
        this.workspace = workspace;
        this.apiKey = apiKey;
        this.target = target;
        this.shots = shots;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(30))
                .build();
    }

    private String baseUrl() {
        return endpoint + "/subscriptions/" + subscriptionId +
               "/resourceGroups/" + resourceGroup +
               "/providers/Microsoft.Quantum/workspaces/" + workspace;
    }

    @Override
    public double executeCmp(boolean[] queryBits, boolean[] dataBits) {
        return executeCmp(queryBits, dataBits, TemplateEngine.Template.STANDARD);
    }

    @Override
    public double executeCmp(boolean[] queryBits, boolean[] dataBits, TemplateEngine.Template template) {
        if (queryBits.length != dataBits.length) {
            throw new IllegalArgumentException(
                    "Bit arrays must have equal length: query=" + queryBits.length +
                    ", data=" + dataBits.length);
        }

        int nDataBits = queryBits.length;
        boolean useClassicalPostProcessing = (template == TemplateEngine.Template.OPTIMIZED ||
                                               template == TemplateEngine.Template.OPTIMIZED32);

        int nQubits;
        int ancillaIdx;
        ObjectNode circuitData;

        if (useClassicalPostProcessing) {
            // Optimized: no Toffoli, no ancilla, 2n qubits
            nQubits = 2 * nDataBits;
            ancillaIdx = -1; // No ancilla
            TemplateEngine engine = new TemplateEngine();
            circuitData = engine.buildCircuit(template, queryBits, dataBits);
        } else {
            // Standard: Toffoli cascade
            ancillaIdx = 2 * nDataBits;
            int scratchQubits = Math.max(0, nDataBits - 2);
            nQubits = 2 * nDataBits + 1 + scratchQubits;
            circuitData = buildIonQCircuit(queryBits, dataBits, nQubits, ancillaIdx);
        }

        try {
            String circuitJson = circuitData.toString();
            log.info("Built IonQ circuit: {} qubits, {} data bits, template={}, target={}",
                    nQubits, nDataBits, template, target);

            // 2. Get a SAS URI for a blob container
            String jobId = UUID.randomUUID().toString();
            String containerName = "job-" + jobId;
            String containerSasUri = getSasUri(containerName);
            log.info("Got container SAS URI for job {}", jobId);

            // 3. Upload circuit JSON to blob
            String inputBlobUri = uploadInputData(containerSasUri, circuitJson);
            log.info("Uploaded circuit to blob storage");

            // 4. Submit the job
            submitJob(jobId, containerSasUri, inputBlobUri, nQubits);
            log.info("Job submitted: {}", jobId);

            // 5. Poll until complete
            JsonNode result = pollForResult(jobId);
            log.info("Job completed: {}", jobId);

            // 6. Parse result
            if (useClassicalPostProcessing) {
                return parseOptimizedResult(result, nQubits, nDataBits);
            }
            return parseMatchConfidence(result, nQubits, ancillaIdx);

        } catch (Exception e) {
            log.error("Azure Quantum execution failed", e);
            throw new RuntimeException("Azure Quantum execution failed: " + e.getMessage(), e);
        }
    }

    /**
     * Builds an IonQ native JSON circuit for CMP.
     */
    ObjectNode buildIonQCircuit(boolean[] queryBits, boolean[] dataBits, int nQubits, int ancillaIdx) {
        int n = queryBits.length;
        ObjectNode root = mapper.createObjectNode();
        root.put("gateset", "qis");
        root.put("qubits", nQubits);
        ArrayNode circuit = mapper.createArrayNode();

        // Step 1: Encode query into reference qubits [0..n-1]
        for (int i = 0; i < n; i++) {
            if (queryBits[i]) {
                ObjectNode gate = mapper.createObjectNode();
                gate.put("gate", "x");
                gate.put("target", i);
                circuit.add(gate);
            }
        }

        // Step 2: Encode data into data qubits [n..2n-1]
        for (int i = 0; i < n; i++) {
            if (dataBits[i]) {
                ObjectNode gate = mapper.createObjectNode();
                gate.put("gate", "x");
                gate.put("target", n + i);
                circuit.add(gate);
            }
        }

        // Step 3: CNOT(ref[i], data[i]) — XOR comparison
        for (int i = 0; i < n; i++) {
            ObjectNode gate = mapper.createObjectNode();
            gate.put("gate", "cnot");
            gate.put("control", i);
            gate.put("target", n + i);
            circuit.add(gate);
        }

        // Step 4: X(data[i]) — flip so |1⟩ = match
        for (int i = 0; i < n; i++) {
            ObjectNode gate = mapper.createObjectNode();
            gate.put("gate", "x");
            gate.put("target", n + i);
            circuit.add(gate);
        }

        // Step 5: Multi-controlled NOT → ancilla
        // Decompose into Toffoli cascade to avoid IonQ qubit overhead
        // For n controls, we need n-2 extra ancilla qubits
        // Total qubits = 2n + 1 + (n-2) = 3n - 1
        if (n == 1) {
            ObjectNode gate = mapper.createObjectNode();
            gate.put("gate", "cnot");
            gate.put("control", n);
            gate.put("target", ancillaIdx);
            circuit.add(gate);
        } else if (n == 2) {
            // Toffoli gate: 2 controls
            ObjectNode gate = mapper.createObjectNode();
            gate.put("gate", "not");
            ArrayNode controls = mapper.createArrayNode();
            controls.add(n);
            controls.add(n + 1);
            gate.set("controls", controls);
            gate.put("target", ancillaIdx);
            circuit.add(gate);
        } else {
            // Toffoli cascade for n > 2 controls
            // Use ancilla qubits starting at ancillaIdx + 1
            // Step 1: Toffoli(data[0], data[1]) → scratch[0]
            int scratchStart = ancillaIdx + 1;
            addToffoli(circuit, n + 0, n + 1, scratchStart);
            // Step 2..n-2: Toffoli(data[i+1], scratch[i-1]) → scratch[i]
            for (int i = 2; i < n - 1; i++) {
                addToffoli(circuit, n + i, scratchStart + i - 2, scratchStart + i - 1);
            }
            // Final: Toffoli(data[n-1], scratch[n-3]) → ancilla
            addToffoli(circuit, n + n - 1, scratchStart + n - 3, ancillaIdx);
        }

        root.set("circuit", circuit);
        return root;
    }

    /**
     * Gets a SAS URI for a blob container in the workspace's managed storage.
     */
    private String getSasUri(String containerName) throws Exception {
        String url = baseUrl() + "/storage/sasUri?api-version=" + API_VERSION;

        ObjectNode body = mapper.createObjectNode();
        body.put("containerName", containerName);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .header("Content-Type", "application/json")
                .header("x-ms-quantum-api-key", apiKey)
                .POST(HttpRequest.BodyPublishers.ofString(body.toString()))
                .timeout(Duration.ofSeconds(30))
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        log.debug("SAS URI response ({}): {}", response.statusCode(), response.body());

        if (response.statusCode() != 200) {
            throw new RuntimeException("Failed to get SAS URI (" + response.statusCode() + "): " + response.body());
        }

        JsonNode result = mapper.readTree(response.body());
        return result.path("sasUri").asText();
    }

    /**
     * Uploads the circuit JSON to the blob container as inputData.
     */
    private String uploadInputData(String containerSasUri, String circuitJson) throws Exception {
        // Container SAS URI format: https://storage.blob.core.windows.net/container-name?sv=...&sig=...
        // We need to upload to: https://storage.blob.core.windows.net/container-name/inputData?sv=...&sig=...
        String blobUri;
        int queryIdx = containerSasUri.indexOf('?');
        if (queryIdx > 0) {
            blobUri = containerSasUri.substring(0, queryIdx) + "/inputData" + containerSasUri.substring(queryIdx);
        } else {
            blobUri = containerSasUri + "/inputData";
        }

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(blobUri))
                .header("Content-Type", "application/json")
                .header("x-ms-blob-type", "BlockBlob")
                .PUT(HttpRequest.BodyPublishers.ofString(circuitJson))
                .timeout(Duration.ofSeconds(30))
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        log.debug("Blob upload response ({}): {}", response.statusCode(), response.body());

        if (response.statusCode() != 201 && response.statusCode() != 200) {
            throw new RuntimeException("Failed to upload circuit data (" + response.statusCode() + "): " + response.body());
        }

        return blobUri;
    }

    /**
     * Submits a job to Azure Quantum.
     */
    private void submitJob(String jobId, String containerSasUri, String inputBlobUri, int nQubits) throws Exception {
        String url = baseUrl() + "/jobs/" + jobId + "?api-version=" + API_VERSION;

        ObjectNode jobBody = mapper.createObjectNode();
        jobBody.put("id", jobId);
        jobBody.put("name", "sharqdb-cmp-" + jobId.substring(0, 8));
        jobBody.put("itemType", "Job");
        jobBody.put("providerId", "ionq");
        jobBody.put("target", target);
        jobBody.put("containerUri", containerSasUri);
        jobBody.put("inputDataFormat", "ionq.circuit.v1");
        jobBody.put("outputDataFormat", "ionq.quantum-results.v1");
        jobBody.put("inputDataUri", inputBlobUri);

        ObjectNode inputParams = mapper.createObjectNode();
        inputParams.put("shots", shots);
        inputParams.put("content-type", "application/json");
        // Disable error mitigation to reduce cost ($25.79 vs $168.20 minimum per circuit)
        ObjectNode errorMitigation = mapper.createObjectNode();
        errorMitigation.put("debias", false);
        inputParams.set("error_mitigation", errorMitigation);
        jobBody.set("inputParams", inputParams);

        log.debug("Submitting job to: {}", url);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .header("Content-Type", "application/json")
                .header("x-ms-quantum-api-key", apiKey)
                .PUT(HttpRequest.BodyPublishers.ofString(jobBody.toString()))
                .timeout(Duration.ofSeconds(30))
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        log.debug("Submit response ({}): {}", response.statusCode(), response.body());

        if (response.statusCode() != 200 && response.statusCode() != 201) {
            throw new RuntimeException("Job submission failed (" + response.statusCode() + "): " + response.body());
        }
    }

    /**
     * Polls for job completion with exponential backoff.
     */
    private JsonNode pollForResult(String jobId) throws Exception {
        String url = baseUrl() + "/jobs/" + jobId + "?api-version=" + API_VERSION;
        int maxAttempts = 600;  // ~30 min with 5s max backoff
        long waitMs = 1000;

        for (int attempt = 0; attempt < maxAttempts; attempt++) {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .header("x-ms-quantum-api-key", apiKey)
                    .GET()
                    .timeout(Duration.ofSeconds(30))
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            JsonNode job = mapper.readTree(response.body());
            String status = job.path("status").asText();

            log.info("Job {} status: {} (attempt {}/{})", jobId, status, attempt + 1, maxAttempts);

            switch (status) {
                case "Succeeded":
                    return job;
                case "Failed":
                case "Cancelled":
                    String error = job.path("errorData").path("message").asText(job.toString());
                    throw new RuntimeException("Job " + status + ": " + error);
                default:
                    Thread.sleep(waitMs);
                    waitMs = Math.min(waitMs * 2, 5000);
            }
        }
        throw new RuntimeException("Job timed out after " + maxAttempts + " poll attempts");
    }

    /**
     * Parses match confidence from job results.
     */
    private double parseMatchConfidence(JsonNode job, int nQubits, int ancillaIdx) {
        // Try getting results from output data URI
        String outputUri = job.path("outputDataUri").asText("");
        if (!outputUri.isEmpty()) {
            try {
                return fetchAndParseResults(outputUri, nQubits, ancillaIdx);
            } catch (Exception e) {
                log.error("Failed to fetch results from outputDataUri", e);
            }
        }

        // Try inline results
        JsonNode outputData = job.path("results");
        if (!outputData.isMissingNode()) {
            return parseHistogram(outputData, nQubits, ancillaIdx);
        }

        log.warn("No output data found in job response");
        return 0.0;
    }

    private double fetchAndParseResults(String outputUri, int nQubits, int ancillaIdx) throws Exception {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(outputUri))
                .GET()
                .timeout(Duration.ofSeconds(30))
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        log.info("Raw results: {}", response.body());
        JsonNode results = mapper.readTree(response.body());
        // IonQ returns {"histogram": {...}} — unwrap if needed
        if (results.has("histogram")) {
            results = results.get("histogram");
        }
        return parseHistogram(results, nQubits, ancillaIdx);
    }

    /**
     * Parses results for optimized templates (no ancilla).
     * For a match, ALL data qubits [n..2n-1] must be |1⟩.
     * We sum probabilities of outcomes where all data qubits are 1.
     */
    private double parseOptimizedResult(JsonNode job, int nQubits, int nDataBits) {
        String outputUri = job.path("outputDataUri").asText("");
        JsonNode histogram;
        if (!outputUri.isEmpty()) {
            try {
                HttpRequest request = HttpRequest.newBuilder()
                        .uri(URI.create(outputUri))
                        .GET()
                        .timeout(Duration.ofSeconds(30))
                        .build();
                HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
                log.info("Raw results (optimized): {}", response.body());
                JsonNode results = mapper.readTree(response.body());
                histogram = results.has("histogram") ? results.get("histogram") : results;
            } catch (Exception e) {
                log.error("Failed to fetch optimized results", e);
                return 0.0;
            }
        } else {
            histogram = job.path("results");
            if (histogram.isMissingNode()) return 0.0;
        }

        // For optimized: data qubits are [n..2n-1]
        // A match means ALL data qubits = 1
        // So bits n through 2n-1 must all be set
        long dataBitsMask = 0;
        for (int i = nDataBits; i < 2 * nDataBits; i++) {
            dataBitsMask |= (1L << i);
        }

        double matchProb = 0.0;
        var fields = histogram.fields();
        while (fields.hasNext()) {
            var entry = fields.next();
            double prob = entry.getValue().asDouble(0.0);
            try {
                long outcome = Long.parseLong(entry.getKey());
                if ((outcome & dataBitsMask) == dataBitsMask) {
                    matchProb += prob;
                }
            } catch (NumberFormatException e) {
                // Bitstring format
                String key = entry.getKey();
                boolean allMatch = true;
                for (int i = nDataBits; i < 2 * nDataBits && i < key.length(); i++) {
                    if (key.charAt(i) != '1') { allMatch = false; break; }
                }
                if (allMatch) matchProb += prob;
            }
        }

        log.info("Optimized post-processing: dataBitsMask=0x{}, matchProbability={}",
                Long.toHexString(dataBitsMask), matchProb);
        return matchProb;
    }

    /**
     * Parses IonQ histogram format.
     * IonQ returns: {"0": probability, "5": probability, ...}
     * Keys are decimal values. Check if ancilla bit is set.
     */
    private double parseHistogram(JsonNode histogram, int nQubits, int ancillaIdx) {
        double matchProbability = 0.0;

        var fields = histogram.fields();
        while (fields.hasNext()) {
            var entry = fields.next();
            String key = entry.getKey();
            double prob = entry.getValue().asDouble(0.0);

            try {
                long outcome = Long.parseLong(key);
                if (((outcome >> ancillaIdx) & 1) == 1) {
                    matchProbability += prob;
                }
            } catch (NumberFormatException e) {
                // Bitstring format
                if (key.length() > ancillaIdx && key.charAt(ancillaIdx) == '1') {
                    matchProbability += prob;
                }
            }
        }

        log.info("Ancilla match probability: {}", matchProbability);
        return matchProbability;
    }

    /**
     * Adds a Toffoli gate (2-controlled NOT) to the circuit.
     */
    private void addToffoli(ArrayNode circuit, int control1, int control2, int target) {
        ObjectNode gate = mapper.createObjectNode();
        gate.put("gate", "not");
        ArrayNode controls = mapper.createArrayNode();
        controls.add(control1);
        controls.add(control2);
        gate.set("controls", controls);
        gate.put("target", target);
        circuit.add(gate);
    }

    @Override
    public String getName() {
        return "AzureQuantum[" + target + "]";
    }
}
