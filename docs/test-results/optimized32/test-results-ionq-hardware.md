![SharQDB](../../logo.png)

# SharQDB — Test Results: IonQ Forte Enterprise (Optimized32 Template)

## Test 2: 2-Byte Search — Find "CA" in ["FR", "EN", "CA", "US"] (2026-02-22)

**Template**: OPTIMIZED32 (32 qubits, no Toffoli cascade, classical post-processing)
**Target**: ionq.qpu.forte-enterprise-1
**Shots**: 100
**Error Mitigation**: OFF (debias=false)
**Total execution time**: ~12 min (circuit 1) + ~10 min (circuit 2) = ~22 min hardware

### Summary ✅ ALL 4 CIRCUITS CORRECT — "CA" FOUND AT INDEX 2

| Circuit | Query | Row Data | Expected | Confidence | Result | Job ID |
|---------|-------|----------|----------|------------|--------|--------|
| 1 | CA | FR | NO MATCH | **0%** | ✅ **NO MATCH** | `7ebfff55` |
| 2 | CA | EN | NO MATCH | **0%** | ✅ **NO MATCH** | `f87f98f8` |
| 3 | CA | **CA** | **MATCH** | **97%** | ✅ **MATCH** 🎯 | `8c1ecffe` |
| 4 | CA | US | NO MATCH | **0%** | ✅ **NO MATCH** | `f45fad92` |

**Result**: "CA" found at index 2 with **97% confidence** on real quantum hardware.

### Circuit 3: CA vs CA (MATCH) ✅ 🎯

**Job ID**: `8c1ecffe-3514-40fd-8c3a-9a8be482cd06`
**Submitted**: 2026-02-22T16:11:45Z
**Succeeded**: 2026-02-22T16:13:21Z (~96 seconds)
**Qubits**: 32 (16 data bits × 2 registers, no ancilla, no scratch)

#### Histogram

| State | Probability | Notes |
|-------|-------------|-------|
| **4294935234** | **0.88** | **✅ Dominant — ALL data bits = 1 → MATCH** |
| 4294935238 | 0.01 | Noise |
| 4294935242 | 0.01 | Noise |
| 4294935266 | 0.01 | Noise |
| 4294935490 | 0.01 | Noise |
| 4294939330 | 0.01 | Noise |
| 4294951618 | 0.01 | Noise |
| 4294934722 | 0.01 | Noise |
| 4294935106 | 0.01 | Noise |
| 4294935235 | 0.01 | Noise |
| 4294673090 | 0.01 | Noise |
| 4294410946 | 0.01 | Noise |
| 2147451586 | 0.01 | Noise |

**Post-processing confidence: 97%** (classical AND on all 16 data bit measurements)

### Circuit 4: CA vs US (NO MATCH) ✅

**Job ID**: `f45fad92-11d1-4279-bb33-67a97cab9d11`
**Submitted**: 2026-02-22T16:13:22Z
**Succeeded**: 2026-02-22T16:23:49Z (~627 seconds, long queue)
**Qubits**: 32

#### Histogram

| State | Probability | Notes |
|-------|-------------|-------|
| **3080159938** | **0.75** | **Dominant — NOT all bits match → NO MATCH** |
| 3082257090 | 0.05 | Noise |
| 3080684226 | 0.04 | Noise |
| 3080160194 | 0.02 | Noise |
| Other states | 0.14 | Noise (18 states total) |

**Post-processing confidence: 0%** (at least one data bit ≠ 1 → NO MATCH)

### Key Findings — 2-Byte (32 qubit) vs 1-Byte (23 qubit)

| Metric | 1 Byte (23 qubits) | 2 Bytes (32 qubits) |
|--------|--------------------|--------------------|
| Template | STANDARD (Toffoli) | OPTIMIZED32 (no Toffoli) |
| Match confidence | 90% avg (88-92%) | **97%** |
| No-match confidence | 2% noise | **0%** |
| Histogram states (match) | 9 | 13 |
| Hardware exec time | ~1.2s | ~96s |
| Queue time | 3-15 min | 2-10 min |

**The OPTIMIZED32 template outperforms STANDARD**: 97% vs 90% match confidence, 0% vs 2% false positive rate. Removing the Toffoli cascade and using classical post-processing gives cleaner results despite more qubits.

### Cost Summary (Full Test Campaign)

| Test | Circuits | Cost |
|------|----------|------|
| Test 1: 1-byte F vs F (×4) + F vs C | 5 | $170.30 CAD |
| Test 2: 2-byte CA search (×4) | 4 | $136.24 CAD |
| Duplicates (server crashes) | 15 | $510.90 CAD |
| **Total (billed)** | **24** | **$817.44 CAD** |
| **Total (useful only)** | **9** | **$306.54 CAD** |

> **Note**: Le coût total facturé ($817.44 CAD) inclut des doublons causés par des crashes serveur pendant les tests. Seulement 9 circuits sur 24 étaient nécessaires ($306.54 CAD).

### What This Proves (2-Byte)

- **Real 2-character string comparison** on quantum hardware — "CA" correctly found in ["FR", "EN", "CA", "US"]
- **32-qubit circuits execute successfully** on IonQ Forte Enterprise (within 36-qubit limit)
- **OPTIMIZED32 template works better than STANDARD** — higher confidence, no false positives
- **Classical post-processing viable** — measuring individual data qubits + AND gives cleaner results than ancilla-based approach
- **Full table scan works**: 4 rows searched, correct match identified with 97% confidence
