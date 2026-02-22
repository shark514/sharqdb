![SharQDB](../../logo.png)

# Template: OPTIMIZED

## Overview

The **Optimized** template removes the Toffoli cascade and scratch qubits from the Standard template. Instead of combining all bit comparisons into a single ancilla, it measures each data qubit individually and uses **classical post-processing** (AND of all measurements) to determine match/no-match.

## Qubit Formula

```
qubits = 2 × byteLen × 8
```

- **1 byte** → **16 qubits** (8 ref + 8 data, no ancilla, no scratch)
- **2 bytes** → **32 qubits** (see [OPTIMIZED32](../optimized32/README.md))

## How It Works

1. Encode query byte on **reference register** (X gates)
2. Encode row byte on **data register** (X gates)
3. **CNOT** each ref→data pair — data becomes XOR result
4. **X** on each data qubit — match bits become |1⟩
5. **Measure all data qubits** — if ALL are |1⟩ → MATCH (classical AND)

## Advantages

- ✅ **Fewer qubits**: 16 vs 23 for 1-byte comparison (30% reduction)
- ✅ **Shallower circuit**: no Toffoli cascade → less gate depth → less noise
- ✅ **Simpler decomposition**: only CNOT + X gates needed
- ✅ **Better scalability**: 2-byte = 32 qubits (fits on IonQ Forte)

## Disadvantages

- ❌ Requires classical post-processing (not purely quantum answer)
- ❌ Match confidence depends on AND of all qubit measurements

## Test Results

- [IonQ Simulator](test-results-ionq-simulator.md) — 100% confidence
- No hardware test yet (planned)
