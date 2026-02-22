![SharQDB](../../logo.png)

# Template: STANDARD

## Overview

The **Standard** template is the original SharQDB circuit design. It performs byte-level comparison using a **Toffoli cascade** to combine all bit-match results into a single ancilla qubit.

## Qubit Formula

```
qubits = 2 × byteLen × 8 + 1 + max(0, byteLen × 8 - 2)
```

- **1 byte** → **23 qubits** (8 ref + 8 data + 1 ancilla + 6 scratch)
- **2 bytes** → **49 qubits** (exceeds current hardware)

## How It Works

1. Encode query byte on **reference register** (X gates)
2. Encode row byte on **data register** (X gates)
3. **CNOT** each ref→data pair — data becomes XOR result
4. **X** on each data qubit — match bits become |1⟩
5. **Toffoli cascade** with scratch qubits — multi-controlled NOT decomposed into 2-control Toffoli gates
6. **Measure ancilla** — P(|1⟩) = 1.0 means MATCH

## Advantages

- ✅ Single ancilla qubit gives direct match/no-match answer
- ✅ Well-understood decomposition
- ✅ Validated on real quantum hardware (IonQ Forte Enterprise)

## Disadvantages

- ❌ High qubit count due to scratch qubits (6 for 1 byte)
- ❌ Toffoli cascade adds gate depth → more noise on hardware
- ❌ 2-byte comparison requires 49 qubits (beyond current hardware)

## Test Results

- [Local Simulator (Java)](test-results-local.md) — 16/16 tests passing
- [IonQ Simulator](test-results-ionq-simulator.md) — 100% confidence
- [IonQ Forte Hardware](test-results-ionq-hardware.md) — 90% match, 2% false positive
