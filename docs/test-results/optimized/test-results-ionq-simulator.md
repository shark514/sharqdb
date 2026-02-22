![SharQDB](../../logo.png)

# SharQDB — Test Results: IonQ Simulator (Optimized Template)

## Environment

- **Date**: 2026-02-22
- **Executor**: AzureQuantumClient → IonQ Simulator (cloud)
- **Workspace**: AzureQuantum514 (East US)
- **Target**: `ionq.simulator`
- **Template**: OPTIMIZED
- **Shots**: 100
- **Qubits**: 16 (8 ref + 8 data, no ancilla, no scratch)

## Test: Query "F" in ["F", "C"]

| Row | Value | P(match) | Result |
|-----|-------|----------|--------|
| 0 | F | **1.0** | ✅ **MATCH** |
| 1 | C | **0.0** | ✅ **NO MATCH** |

**Total execution time**: ~16.6 seconds (2 circuits)

## Circuit Architecture

```
16 qubits per circuit:
- 8 reference qubits: encode query byte
- 8 data qubits: encode row byte
- No ancilla, no scratch qubits

Gate sequence:
1. X gates → encode query + data
2. CNOT(ref[i], data[i]) → XOR result
3. X on data → match bits become |1⟩
4. Measure all data qubits
5. Classical post-processing: AND of all 8 data measurements
   → all 1s = MATCH, otherwise = NO MATCH
```

## Key Differences vs Standard

| Metric | Standard | Optimized |
|--------|----------|-----------|
| Qubits (1 byte) | 23 | **16** |
| Ancilla | Yes | No |
| Scratch qubits | 6 | 0 |
| Toffoli cascade | Yes | **No** |
| Match detection | Quantum (ancilla) | Classical (AND) |

## Conclusion

✅ **100% accuracy** on simulator. The Optimized template achieves the same results as Standard with **30% fewer qubits** and a shallower circuit, making it more suitable for near-term quantum hardware.
