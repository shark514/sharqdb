package com.sharqdb.quantum;

/**
 * Local quantum CMP simulator — pure Java, no external dependencies.
 *
 * <p>Simulates the SharQDB CMP circuit logic without full state-vector simulation.
 * The CMP circuit is deterministic: ancilla measures |1⟩ if and only if ALL bits match.
 * So we can compute the result directly from the classical bit comparison.</p>
 *
 * <p>This is mathematically equivalent to running the full quantum circuit because
 * the CMP circuit has no superposition or entanglement that affects the outcome —
 * it's a classical function mapped onto quantum gates. The quantum advantage comes
 * from executing all bit comparisons in a single clock cycle on real hardware.</p>
 */
public class LocalSimulator implements QuantumExecutor {

    @Override
    public double executeCmp(boolean[] queryBits, boolean[] dataBits) {
        if (queryBits.length != dataBits.length) {
            throw new IllegalArgumentException(
                    "Bit arrays must have equal length: query=" + queryBits.length +
                    ", data=" + dataBits.length);
        }

        // Simulate the CMP circuit:
        // 1. Encode query bits into reference qubits (X gates for 1-bits)
        // 2. Encode data bits into data qubits (X gates for 1-bits)
        // 3. CNOT(ref, data) for each pair → data = ref XOR data (|0⟩ if match)
        // 4. X(data) → flip so |1⟩ means match
        // 5. Multi-controlled Toffoli → ancilla = AND of all data qubits
        //
        // Result: ancilla = 1 iff ALL bits match (i.e., query == data)

        for (int i = 0; i < queryBits.length; i++) {
            if (queryBits[i] != dataBits[i]) {
                return 0.0; // At least one bit differs → no match
            }
        }
        return 1.0; // All bits match
    }

    @Override
    public String getName() {
        return "LocalSimulator";
    }
}
