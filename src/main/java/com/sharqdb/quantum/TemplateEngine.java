package com.sharqdb.quantum;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Builds IonQ circuit JSON from templates and bit arrays.
 *
 * <p>Supports three templates:
 * <ul>
 *   <li><b>standard</b> — Toffoli cascade, ancilla qubit, full quantum AND (2n+1+max(0,n-2) qubits)</li>
 *   <li><b>optimized</b> — No Toffoli, classical post-processing (2n qubits, 1 byte)</li>
 *   <li><b>optimized32</b> — No Toffoli, classical post-processing (2n qubits, 2 bytes)</li>
 * </ul></p>
 */
@Component
public class TemplateEngine {

    private static final Logger log = LoggerFactory.getLogger(TemplateEngine.class);
    private static final ObjectMapper mapper = new ObjectMapper();

    /**
     * Template types supported.
     */
    public enum Template {
        STANDARD,
        OPTIMIZED,
        OPTIMIZED32;

        public static Template fromString(String s) {
            if (s == null) return STANDARD;
            return switch (s.toLowerCase().replace("-", "").replace("_", "")) {
                case "optimized" -> OPTIMIZED;
                case "optimized32" -> OPTIMIZED32;
                default -> STANDARD;
            };
        }

        public String templateFile() {
            return switch (this) {
                case STANDARD -> "cmp-standard.json";
                case OPTIMIZED -> "cmp-optimized.json";
                case OPTIMIZED32 -> "cmp-optimized32.json";
            };
        }
    }

    /**
     * Returns the number of qubits needed for a given template and bit count.
     */
    public int getQubitCount(Template template, int nBits) {
        return switch (template) {
            case STANDARD -> 2 * nBits + 1 + Math.max(0, nBits - 2);
            case OPTIMIZED, OPTIMIZED32 -> 2 * nBits;
        };
    }

    /**
     * Returns whether this template uses classical post-processing (no ancilla).
     */
    public boolean usesClassicalPostProcessing(Template template) {
        return template == Template.OPTIMIZED || template == Template.OPTIMIZED32;
    }

    /**
     * Builds the IonQ circuit JSON for the given template and bit arrays.
     *
     * @param template  the circuit template to use
     * @param queryBits query encoded as boolean array
     * @param dataBits  data encoded as boolean array
     * @return IonQ-format JSON ObjectNode ready for submission
     */
    public ObjectNode buildCircuit(Template template, boolean[] queryBits, boolean[] dataBits) {
        if (queryBits.length != dataBits.length) {
            throw new IllegalArgumentException(
                    "Bit arrays must have equal length: query=" + queryBits.length +
                    ", data=" + dataBits.length);
        }

        int n = queryBits.length;
        int nQubits = getQubitCount(template, n);

        log.info("Building circuit: template={}, bits={}, qubits={}, file={}",
                template, n, nQubits, template.templateFile());

        ObjectNode root = mapper.createObjectNode();
        root.put("gateset", "qis");
        root.put("qubits", nQubits);
        ArrayNode circuit = mapper.createArrayNode();

        // Encode query bits → qubits [0..n-1]
        int queryGates = 0;
        for (int i = 0; i < n; i++) {
            if (queryBits[i]) {
                ObjectNode gate = mapper.createObjectNode();
                gate.put("gate", "x");
                gate.put("target", i);
                circuit.add(gate);
                queryGates++;
            }
        }
        log.info("  Encoded query: {} X gates for {} bits", queryGates, n);

        // Encode data bits → qubits [n..2n-1]
        int dataGates = 0;
        for (int i = 0; i < n; i++) {
            if (dataBits[i]) {
                ObjectNode gate = mapper.createObjectNode();
                gate.put("gate", "x");
                gate.put("target", n + i);
                circuit.add(gate);
                dataGates++;
            }
        }
        log.info("  Encoded data: {} X gates for {} bits", dataGates, n);

        // CNOT comparison: ref[i] → data[i]
        for (int i = 0; i < n; i++) {
            ObjectNode gate = mapper.createObjectNode();
            gate.put("gate", "cnot");
            gate.put("control", i);
            gate.put("target", n + i);
            circuit.add(gate);
        }

        // Flip data qubits: X on [n..2n-1]
        for (int i = 0; i < n; i++) {
            ObjectNode gate = mapper.createObjectNode();
            gate.put("gate", "x");
            gate.put("target", n + i);
            circuit.add(gate);
        }

        // For STANDARD template: add Toffoli cascade → ancilla
        if (template == Template.STANDARD) {
            int ancillaIdx = 2 * n;
            if (n == 1) {
                ObjectNode gate = mapper.createObjectNode();
                gate.put("gate", "cnot");
                gate.put("control", n);
                gate.put("target", ancillaIdx);
                circuit.add(gate);
            } else if (n == 2) {
                addToffoli(circuit, n, n + 1, ancillaIdx);
            } else {
                int scratchStart = ancillaIdx + 1;
                addToffoli(circuit, n, n + 1, scratchStart);
                for (int i = 2; i < n - 1; i++) {
                    addToffoli(circuit, n + i, scratchStart + i - 2, scratchStart + i - 1);
                }
                addToffoli(circuit, n + n - 1, scratchStart + n - 3, ancillaIdx);
            }
            log.info("  Added Toffoli cascade for {} controls → ancilla qubit {}", n, ancillaIdx);
        }
        // For OPTIMIZED/OPTIMIZED32: no Toffoli, classical post-processing on measurements

        root.set("circuit", circuit);

        int totalGates = circuit.size();
        log.info("  Circuit complete: {} total gates, {} qubits", totalGates, nQubits);

        // Log the full circuit JSON
        log.info("Generated IonQ circuit JSON: {}", root.toString());

        return root;
    }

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
}
