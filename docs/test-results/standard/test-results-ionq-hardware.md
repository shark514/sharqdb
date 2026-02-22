![SharQDB](logo.png)

# SharQDB — Test Results: IonQ Forte Enterprise (Real Quantum Hardware)

## Environment

- **Date**: 2026-02-22
- **Executor**: AzureQuantumClient → IonQ QPU Forte Enterprise
- **Workspace**: AzureQuantum514 (East US)
- **Target**: `ionq.qpu.forte-enterprise-1` (36 qubits, trapped ions)
- **Shots**: 100
- **Error Mitigation**: OFF (debias=false) — reduces minimum cost from $168 to $25.79 per circuit

## Summary ✅ BOTH CIRCUITS CORRECT

| Circuit | Query | Row | Expected | Ancilla P(match) | Result | Cost (CAD) |
|---------|-------|-----|----------|-------------------|--------|------------|
| 1 | F | F | MATCH | **88%** | ✅ **MATCH** | $34.06 |
| 2 | F | C | NO MATCH | **2%** | ✅ **NO MATCH** | $34.06 |

**Total cost: ~$68 CAD** for 2 circuits on real quantum hardware.

---

## Circuit 1: F vs F (MATCH) ✅

**Job ID**: `0a9a8f0a-530f-43ba-b962-f18b2355763f`
**Begin Execution**: 2026-02-22T06:37:37.884Z
**End Execution**: 2026-02-22T06:37:39.094Z
**Hardware Execution Time**: ~1.2 seconds
**Qubits**: 23 (8 data bits × 2 registers + 1 ancilla + 6 scratch)

### Histogram

| State | Probability | Ancilla | Notes |
|-------|-------------|---------|-------|
| **8388450** | **0.88** | **1** | **✅ MATCH** |
| 8388458 | 0.03 | 1 | Noise |
| 8386402 | 0.02 | 1 | Noise |
| 8387426 | 0.02 | 1 | Noise |
| 4194146 | 0.01 | 0 | Noise |
| 8355810 | 0.01 | 1 | Noise |
| 8388418 | 0.01 | 1 | Noise |
| 8388466 | 0.01 | 1 | Noise |
| 8388578 | 0.01 | 1 | Noise |

**Ancilla Match Probability: 88%** (consistent across 3 runs: 88%, 91%, 92%)

### Repeated Runs (F vs F)

| Job ID | Confidence | Cost |
|--------|-----------|------|
| `0a9a8f0a` | 88% | $34.06 CAD |
| `3c277fca` | 91% | $34.06 CAD |
| `d362f36c` | 89% | $34.06 CAD |
| `9cd5aab2` | 92% | $34.06 CAD |

**Average confidence: 90%** across 4 independent hardware executions.

---

## Circuit 2: F vs C (NO MATCH) ✅

**Job ID**: `5caefb06-cb3d-4083-b570-1b83c4f3de51`
**Qubits**: 23
**Queue wait**: ~13 minutes
**Cost**: $34.06 CAD

### Histogram

| State | Probability | Ancilla | Notes |
|-------|-------------|---------|-------|
| **1990498** | **0.82** | **0** | **✅ NO MATCH (dominant)** |
| 1990514 | 0.05 | 0 | Noise |
| 1990626 | 0.03 | 0 | Noise |
| 1974114 | 0.02 | 0 | Noise |
| 1990499 | 0.02 | 0 | Noise |
| 2023266 | 0.02 | 0 | Noise |
| 2056034 | 0.01 | **1** | Noise (false positive) |
| 2056050 | 0.01 | **1** | Noise (false positive) |
| 1990502 | 0.01 | 0 | Noise |
| 1990506 | 0.01 | 0 | Noise |

**Ancilla Match Probability: 2%** (noise only — correctly identifies NO MATCH)

---

## Comparison: Simulator vs Real Hardware

| Metric | IonQ Simulator | IonQ Forte Enterprise |
|--------|---------------|----------------------|
| F vs F confidence | 1.00 (100%) | **0.90 avg (88-92%)** |
| F vs C confidence | 0.00 (0%) | **0.02 (2% noise)** |
| Execution time | ~8s (queue) | ~1.2s (hardware) + queue |
| Histogram states (match) | 1 (deterministic) | 9 (quantum noise) |
| Histogram states (no match) | 1 (deterministic) | 10 (quantum noise) |
| Cost per circuit | Free | ~$34 CAD |

## Key Observations

1. **90% average confidence for MATCH** — excellent for 23-qubit NISQ circuit
2. **2% false positive rate for NO MATCH** — clean separation between match/no-match
3. **Decision boundary clear**: match ≥ 88%, no-match ≤ 2% — no ambiguity
4. **Reproducible**: 4 independent F vs F runs all within 88-92%
5. **Hardware execution blazing fast**: 1.2s actual compute
6. **Queue times variable**: 3-15 minutes depending on load
7. **Error mitigation OFF** — turning ON ($168/circuit) would likely improve to 95%+

## Cost Summary

| Item | Count | Unit Cost | Total |
|------|-------|-----------|-------|
| F vs F circuits | 4 | $34.06 CAD | $136.24 CAD |
| F vs C circuit | 1 | $34.06 CAD | $34.06 CAD |
| **Total** | **5** | | **$170.30 CAD** |

Note: 4 F vs F runs were due to process crashes requiring resubmission. In production, only 1 per row is needed.

## Azure Quantum Job Details

| Field | Value |
|-------|-------|
| Provider | IonQ |
| Target | ionq.qpu.forte-enterprise-1 |
| Input Format | ionq.circuit.v1 |
| Gate Set | qis |
| Shots | 100 |
| Error Mitigation | OFF (debias=false) |
| Currency | CAD |
| AQT per circuit | 25.79 |

## What This Proves

SharQDB's CMP circuit **correctly identifies matching AND non-matching data on real quantum hardware**:

- **Real byte comparison** — not numeric index tricks (unlike PlankDB)
- **Clear match/no-match separation** — 90% vs 2%, no overlap
- **Full pipeline validated end-to-end**: Java orchestrator → circuit generation → Azure Quantum → IonQ Forte Enterprise → result parsing → correct answer
- **Production-viable architecture**: one circuit per row, parallel execution possible
- **Quantum advantage path**: Grover's algorithm can reduce O(N) to O(√N) searches once hardware scales

## Qubit Formula Reference

```
qubits = 2 × byteLen × 8 + 1 + max(0, byteLen × 8 - 2)

Examples:
  1 byte  → 23 qubits  (Forte Enterprise ✅, tested & validated)
  2 bytes → 49 qubits  (exceeds Forte 36-qubit limit — future hardware)
```

---

