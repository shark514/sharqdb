# CMP Optimized — Classical Post-Processing, 1 Byte

> Same parallel CNOT core, but skip the Toffoli — measure each qubit and AND classically.

## Architecture

```
  Query "F"               Data "C"
  ┌─────────┐             ┌─────────┐
  │ F = 0x46│             │ C = 0x43│
  │ 01000110│             │ 01000011│
  └────┬────┘             └────┬────┘
       │                       │
       ▼                       ▼
  ref qubits [0..7]      data qubits [8..15]
       │                       │
       └───────┐   ┌───────────┘
               ▼   ▼
```

## Circuit Steps

### Step 1 — Encode (X gates)
```
ref[0..7]:   X on each qubit where query bit = 1
data[8..15]: X on each qubit where data bit = 1
```

### Step 2 — Parallel CNOT comparison ⚡
```
  ref[0]  ──●──          All 8 CNOT gates execute
  data[8]  ─⊕──          IN A SINGLE CLOCK CYCLE.

  ref[1]  ──●──          After CNOT:
  data[9]  ─⊕──            data[i] = |0⟩ if match
                            data[i] = |1⟩ if differ
  ...

  ref[7]  ──●──
  data[15] ─⊕──
```

**Same quantum advantage as standard.** The comparison happens all at once.
What differs is what happens *after*.

### Step 3 — Flip (X gates)
```
  data[8..15]: X on each → |1⟩ = match, |0⟩ = mismatch
```

### Step 4 — NO TOFFOLI ❌
```
  ┌─────────────────────────────────────────┐
  │  That's it. No more quantum gates.      │
  │  No ancilla. No scratch qubits.         │
  │  No Toffoli cascade.                    │
  └─────────────────────────────────────────┘
```

### Step 5 — Measure ALL data qubits
```
  Measure data[8]  → 1 or 0
  Measure data[9]  → 1 or 0
  ...
  Measure data[15] → 1 or 0
```

### Step 6 — Classical AND (post-processing)
```
  match = data[8] AND data[9] AND ... AND data[15]

  If ALL data qubits = |1⟩ → MATCH
  If ANY data qubit = |0⟩  → NO MATCH
```

The AND that the Toffoli cascade computed on-chip is now done classically
after measurement. Same result, fewer qubits, shallower circuit.

## Qubit Count

| Component | Count | Formula |
|-----------|-------|---------|
| Reference qubits | n | n = bits |
| Data qubits | n | |
| Ancilla | 0 | ← saved |
| Scratch | 0 | ← saved |
| **Total** | **2n** | |

| Comparison | Bits | Qubits | vs Standard |
|------------|------|--------|-------------|
| 1 byte | 8 | **16** | 23 (−30%) |

## Pros & Cons

**✅ Advantages:**
- 30% fewer qubits (2n vs 3n−1)
- Shallower circuit — no Toffoli decomposition = less noise
- Fits IonQ simulator (16 < 29 qubit limit)
- Faster execution on real hardware (fewer gates)

**❌ Disadvantages:**
- Confidence is probabilistic: each qubit has independent measurement error
- Effective confidence = p^n where p = single-qubit fidelity
  - At p=0.99: 8 bits → 0.92 confidence
  - At p=0.95: 8 bits → 0.66 confidence
- Need to set match threshold carefully

## IonQ Simulator Results

```
POST /search
  query: "F", template: "optimized", dataset: ["F", "C"]

Result: match at index 0 ("F"), confidence: 1.0
  qubitsPerCircuit: 16
  executionTimeMs: 24767
  executor: ionq.simulator
```

Simulator gives perfect 1.0 (no noise). Real hardware will be lower.

## When to Use

- 1-byte comparisons on current hardware
- When qubit count matters (limited QPU)
- When you can tolerate probabilistic confidence
- IonQ simulator testing
