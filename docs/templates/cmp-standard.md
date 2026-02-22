# CMP Standard — Toffoli Cascade

> Full quantum comparison with on-chip AND via Toffoli cascade.

## Architecture

```
  Query "FR"              Data "CA"
  ┌─────────┐             ┌─────────┐
  │ F = 0x46│             │ C = 0x43│
  │ 01000110│             │ 01000011│
  │ R = 0x52│             │ A = 0x41│
  │ 01010010│             │ 01000001│
  └────┬────┘             └────┬────┘
       │                       │
       ▼                       ▼
  ref qubits [0..15]     data qubits [16..31]
       │                       │
       └───────┐   ┌───────────┘
               ▼   ▼
```

## Circuit Steps

### Step 1 — Encode (X gates)
```
ref[0..15]:   X on each qubit where query bit = 1
data[16..31]: X on each qubit where data bit = 1
```
Both strings are loaded into their respective qubit registers in parallel.
This is just state preparation — no quantum advantage here.

### Step 2 — Parallel CNOT comparison ⚡
```
  ref[0]  ──●──          All 16 CNOT gates execute
  data[16] ─⊕──          IN A SINGLE CLOCK CYCLE
                          on quantum hardware.
  ref[1]  ──●──
  data[17] ─⊕──          After CNOT:
                            data[i] = ref[i] ⊕ data[i]
  ...                       = |0⟩ if bits match
                            = |1⟩ if bits differ
  ref[15] ──●──
  data[31] ─⊕──
```

**This is the quantum advantage.** A classical CPU compares bits sequentially
(or 64 at a time with SIMD). The quantum circuit compares ALL bits simultaneously
in one operation. The comparison result exists across all data qubits at once.

### Step 3 — Flip (X gates)
```
  data[16..31]: X on each → invert so |1⟩ = match, |0⟩ = mismatch
```

### Step 4 — Toffoli Cascade → Ancilla
```
  data[16] ──●──────────────────
  data[17] ──●──┐
  scratch[0] ◄──┘  Toffoli(16,17) → scratch[0]

  data[18] ──●──────────────────
  scratch[0]─●──┐
  scratch[1] ◄──┘  Toffoli(18, scratch[0]) → scratch[1]

  ...cascade continues...

  data[31] ──●──────────────────
  scratch[13]●──┐
  ancilla ◄─────┘  Toffoli(31, scratch[13]) → ancilla
```

The Toffoli cascade computes: `ancilla = AND(data[16], data[17], ..., data[31])`

Ancilla = |1⟩ **if and only if ALL 16 bits matched**.

### Step 5 — Measure
```
  Measure ancilla → |1⟩ = MATCH, |0⟩ = NO MATCH
```

## Qubit Count

| Component | Count | Formula |
|-----------|-------|---------|
| Reference qubits | n | n = bits |
| Data qubits | n | |
| Ancilla | 1 | |
| Scratch (Toffoli) | max(0, n−2) | |
| **Total** | **3n − 1** | |

| Comparison | Bits | Qubits |
|------------|------|--------|
| 1 byte (F vs C) | 8 | **23** |
| 2 bytes (FR vs CA) | 16 | **47** |
| 5 bytes (Paris) | 40 | **119** |

## Pros & Cons

**✅ Advantages:**
- Single measurement — ancilla gives binary match/no-match
- No classical post-processing needed
- Clean result: confidence ≈ 1.0 on match, ≈ 0.0 on no-match

**❌ Disadvantages:**
- High qubit count (3n−1) — 47 qubits for 2-byte comparison
- Toffoli cascade adds circuit depth (more gates = more noise)
- Exceeds IonQ simulator limit (29 qubits) for anything > 1 byte
- Each Toffoli decomposes to ~15 native gates on trapped-ion hardware

## When to Use

- Small comparisons (≤ 1 byte / 8 bits → 23 qubits)
- When you need clean binary match results
- When qubit count isn't a constraint (future hardware)
