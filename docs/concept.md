![SharQDB](logo.png)

# SharQDB — Concept Document

## What Is SharQDB

SharQDB is a **quantum circuit orchestrator** — not a database. It generates quantum circuits from predefined templates, injects data, submits them to quantum processors, and consolidates results.

Database search is the first use case. But SharQDB is an execution planner: any operation that benefits from quantum parallelism on byte-level data can be expressed as a template.

## The Problem with Existing Approaches

### Classical Databases
A CPU compares bytes **sequentially**. The `CMP` instruction handles 64 bits (8 bytes) at a time. Comparing a 500-byte string requires ~63 sequential `CMP` operations. Even with SIMD (AVX-512), it's ~8 operations.

### Grover-Based "Quantum Databases" (PlankDB, QuantumDatabaseSearch)
Grover's algorithm loads the **entire dataset** into superposition in a single circuit. The program assigns numeric indexes to rows (000, 001, 010...) and searches for an index. The quantum processor never sees the actual data. It's a search for a number, not a comparison of bytes.

**Fundamental limit**: all rows must fit in one circuit. With 36 qubits, that's ~8 rows max. With 1000 qubits, ~256 rows. The approach doesn't scale.

## The SharQDB Approach

### Quantum CMP
A quantum circuit can compare **all bits simultaneously** in one operation using superposition. Encode two byte arrays in qubits, apply bitwise CNOT gates with an ancilla qubit, measure. One operation — match or no match. This is the quantum equivalent of the CPU's `CMP` instruction, but with no register-size limit (only limited by available qubits).

### Circuit-Per-Row
Instead of loading all data into one circuit (Grover), SharQDB creates **one circuit per row**. Each circuit compares the real bytes of one row against the search reference. The number of rows is irrelevant — only the size of each value matters.

### Orchestrator
SharQDB's orchestrator:
1. Loads a circuit template (e.g. CMP)
2. Reads the dataset
3. Generates an execution plan: one circuit per row, same template, different data
4. Submits the batch to the quantum provider
5. Waits for all results
6. Consolidates: which circuit returned "match"?

### Scaling

| Qubits Available | Grover (max rows) | SharQDB (max value size) | SharQDB rows |
|-------------------|--------------------|--------------------------|--------------|
| 36 | ~8 | 2-3 characters | **unlimited** |
| 100 | ~32 | 10-12 characters | **unlimited** |
| 1,000 | ~256 | 125 characters | **unlimited** |
| 10,000 | ~2,048 | 1,250 characters | **unlimited** |

## Performance Analysis

### Where the Gain Is
The gain is on the **CMP operation itself** — comparing a string of bytes in one quantum operation vs. multiple sequential CPU operations. This gain increases with string length.

### Where the Bottleneck Is
Today: circuit submission latency. Each circuit must be sent via HTTPS to a cloud quantum provider, wait in a shared queue, execute (microseconds), and return. The network overhead dominates.

### When SharQDB Wins
With dedicated, low-latency, exclusive access to a QPU:
- No queue wait
- No network overhead (local connection)
- Circuit execution: microseconds
- Parameterized circuits: submit once, swap data

Under these conditions, for full-table scans of long strings, SharQDB would outperform both classical databases and Grover-based approaches.

## Beyond Database Search

SharQDB's template system is generic. The CMP template is one of many possible circuits:

| Template | Operation | Use Case |
|----------|-----------|----------|
| CMP | Byte-level equality | Database search, key-value lookup |
| PATTERN | Subsequence match | Text search, DNA matching |
| HASH_CMP | Hash comparison | Cryptanalysis, deduplication |
| RANGE | Greater/less than | Range queries, sorting |

Each template follows the same flow: define once in Q#, inject data from Java, submit, consolidate.

## Technical Architecture

```
Client (REST / WebSocket)
         │
         ▼
┌─────────────────────────────┐
│  Java Spring Boot Service    │
│                              │
│  ┌────────────────────────┐ │
│  │   Template Registry     │ │    Q# templates
│  │   (CMP, PATTERN, ...)  │ │    compiled to QIR
│  └───────────┬────────────┘ │
│              ▼               │
│  ┌────────────────────────┐ │
│  │   Execution Planner     │ │    Decides: how many circuits,
│  │                         │ │    what data, what batch size
│  └───────────┬────────────┘ │
│              ▼               │
│  ┌────────────────────────┐ │
│  │   Circuit Generator     │ │    Template + data → circuit
│  └───────────┬────────────┘ │
│              ▼               │
│  ┌────────────────────────┐ │
│  │   Quantum Executor      │ │    LocalSimulator (test)
│  │                         │ │    AzureQuantumClient (prod)
│  └───────────┬────────────┘ │
│              ▼               │
│  ┌────────────────────────┐ │
│  │   Result Consolidator   │ │    Aggregate → final answer
│  └────────────────────────┘ │
└─────────────────────────────┘
```

## Hardware Reality (2026)

- **IonQ Forte Enterprise**: 36 qubits, available via Azure Quantum (~$34 CAD/circuit)
- **Quantinuum H2**: 56 qubits, highest fidelity (~$150+ USD/circuit)
- **IBM Condor**: 1,121 qubits, but noisy (error-prone)

For the POC (1-byte ASCII = 23 qubits with Toffoli cascade), IonQ Forte Enterprise is sufficient.

## Real-World Pricing (2026-02-22)

**Tested on IonQ Forte Enterprise via Azure Quantum (Pay As You Go):**

| Metric | Value |
|--------|-------|
| Cost per circuit (error mitigation OFF) | **~$34 CAD** (25.79 AQT) |
| Cost per circuit (error mitigation ON) | **~$222 CAD** (168 AQT) |
| Hardware execution time | ~1.2 seconds |
| Queue wait time | 3–15 minutes |
| Shots | 100 |

### Scaling Cost Reality

| Dataset Size | Circuits | Cost (mitigation OFF) | Cost (mitigation ON) |
|-------------|----------|----------------------|---------------------|
| 2 rows | 2 | $68 CAD | $444 CAD |
| 10 rows | 10 | $340 CAD | $2,220 CAD |
| 100 rows | 100 | $3,400 CAD | $22,200 CAD |
| 1,000 rows | 1,000 | $34,000 CAD | $222,000 CAD |

**This is a POC.** Current quantum hardware pricing makes full-table scans economically unviable for production use. The value is in proving the circuit works correctly on real hardware, establishing the architecture, and being ready when:

1. **Quantum hardware prices drop** (historically ~50% every 2 years)
2. **Batch/parameterized circuits** reduce per-circuit overhead
3. **Dedicated QPU access** eliminates queue wait and per-job minimums
4. **Grover integration** reduces O(N) circuits to O(√N)

### IonQ Pricing Formula

```
AQT = m + 0.000220 × (N_1q × shots) + 0.000975 × (N_2q × shots)

Where:
  m = 25.79 AQT (minimum, error mitigation OFF)
  m = 168.195 AQT (minimum, error mitigation ON)
  N_1q = number of single-qubit gates
  N_2q = number of two-qubit gates
  shots = number of measurement repetitions

Multi-controlled gates: billed as 6 × (N-2) two-qubit gates
```

Source: [Azure Quantum Pricing](https://learn.microsoft.com/en-us/azure/quantum/pricing)

## POC Status (Updated 2026-02-22)

- ✅ Q# CMP circuit template
- ✅ Java Spring Boot orchestrator
- ✅ Local simulator (pure Java, 16 tests passing)
- ✅ IonQ circuit format (ionq.circuit.v1, gateset qis)
- ✅ Toffoli cascade decomposition (multi-controlled NOT)
- ✅ Azure Quantum pipeline (SAS URI → blob → job submit → poll → parse)
- ✅ IonQ Simulator validation (100% match/no-match)
- ✅ **IonQ Forte Enterprise — REAL HARDWARE VALIDATED**
  - F vs F = MATCH (90% avg confidence over 4 runs)
  - F vs C = NO MATCH (2% noise only)
  - Clear decision boundary, no ambiguity
