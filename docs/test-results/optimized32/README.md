![SharQDB](../../logo.png)

# Template: OPTIMIZED32

## Overview

The **Optimized32** template extends the Optimized approach to **2-byte (16-bit) comparisons**, using 32 qubits. Like Optimized, it uses no Toffoli cascade and relies on classical post-processing. This is the template that successfully ran a **real database search on quantum hardware**.

## Qubit Formula

```
qubits = 2 × byteLen × 8
```

- **2 bytes** → **32 qubits** (16 ref + 16 data)

## How It Works

1. Encode 2-byte query on **reference register** (16 qubits, X gates)
2. Encode 2-byte row on **data register** (16 qubits, X gates)
3. **CNOT** each ref→data pair — data becomes XOR result
4. **X** on each data qubit — match bits become |1⟩
5. **Measure all 16 data qubits**
6. **Classical AND** of all measurements → MATCH if all 1s

## Advantages

- ✅ **Real string comparison**: compares 2-character strings (country codes, etc.)
- ✅ **Fits on current hardware**: 32 qubits < IonQ Forte's 36-qubit limit
- ✅ **Best accuracy**: 97% match confidence on hardware (vs 90% for Standard)
- ✅ **Zero false positives**: 0% noise on non-matching rows
- ✅ No Toffoli cascade → shallower circuit → less noise

## Disadvantages

- ❌ **Cannot run on IonQ Simulator** (limited to 29 qubits)
- ❌ Requires classical post-processing
- ❌ Expensive on hardware (~$34 CAD per circuit)

## Test Results

- [IonQ Simulator](test-results-ionq-simulator.md) — ❌ FAILED (29-qubit limit)
- [IonQ Forte Hardware](test-results-ionq-hardware.md) — ✅ "CA" found in ["FR","EN","CA","US"] at 97% confidence
