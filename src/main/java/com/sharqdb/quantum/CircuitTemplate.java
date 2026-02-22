package com.sharqdb.quantum;

import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;

/**
 * Converts string values into bit arrays for quantum CMP circuits.
 *
 * <p>The Q# template (qsharp/SharkCmp.qs) defines the circuit structure.
 * This class handles the data encoding: converting string bytes to boolean
 * arrays that represent qubit states.</p>
 *
 * <p>Encoding: each character → 8 bits (UTF-8), MSB first.
 * Both query and data are padded/truncated to the same length.</p>
 */
@Component
public class CircuitTemplate {

    /**
     * Converts a string to a boolean bit array (MSB first per byte).
     *
     * @param value the string to encode
     * @param targetBytes the target byte length (pads with 0x00 if shorter)
     * @return boolean array of length targetBytes * 8
     */
    public boolean[] toBitArray(String value, int targetBytes) {
        byte[] raw = value.getBytes(StandardCharsets.UTF_8);
        boolean[] bits = new boolean[targetBytes * 8];

        int len = Math.min(raw.length, targetBytes);
        for (int byteIdx = 0; byteIdx < len; byteIdx++) {
            for (int bitIdx = 0; bitIdx < 8; bitIdx++) {
                bits[byteIdx * 8 + bitIdx] = ((raw[byteIdx] >> (7 - bitIdx)) & 1) == 1;
            }
        }
        return bits;
    }

    /**
     * Determines the byte length needed for comparison.
     * Uses the longer of query or data value.
     */
    public int getComparisonBytes(String query, String dataValue) {
        int queryLen = query.getBytes(StandardCharsets.UTF_8).length;
        int dataLen = dataValue.getBytes(StandardCharsets.UTF_8).length;
        return Math.max(queryLen, dataLen);
    }

    /**
     * Returns the number of qubits needed for a comparison.
     * Formula: 2 * byteLen * 8 + 1 (reference + data + ancilla)
     */
    public int getQubitCount(int byteLen) {
        return 2 * byteLen * 8 + 1;
    }
}
