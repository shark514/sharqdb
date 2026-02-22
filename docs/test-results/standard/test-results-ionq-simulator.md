![SharQDB](logo.png)

# SharQDB — Test Results: IonQ Simulator (Azure Quantum)

## Environment

- **Date**: 2026-02-22 06:08 UTC
- **Executor**: AzureQuantumClient → IonQ Simulator (cloud)
- **Workspace**: AzureQuantum514 (East US)
- **Target**: `ionq.simulator`
- **Shots**: 100

## Test: 1-Byte CMP — Dataset `2_letters`

- **Dataset**: F, C (1-byte ASCII entries)
- **Query**: `F`
- **Qubits per circuit**: 23

### Circuit Architecture

```
Per-row CMP circuit (1-byte comparison):
- 8 reference qubits: encode query byte (F = 0x46 = 01000110)
- 8 data qubits: encode row byte
- 1 ancilla qubit: flipped to |1⟩ if all bits match
- 6 scratch qubits: Toffoli cascade decomposition

Gate sequence:
1. X gates to encode query bits on reference register
2. X gates to encode data bits on data register
3. CNOT(ref[i], data[i]) for each bit — data register becomes XOR result
4. X gate on each data qubit — flips: match bits become |1⟩
5. Toffoli cascade: multi-controlled NOT decomposed into 2-control Toffoli gates
6. Measure ancilla — P(|1⟩) = 1.0 means MATCH
```

### Results ✅

| Row | Value | Hex | Raw Histogram | Ancilla P(match) | Result |
|-----|-------|-----|---------------|-------------------|--------|
| 0 | F | 0x46 | `{"8388450": 1.0}` | **1.0** | ✅ **MATCH** |
| 1 | C | 0x43 | `{"1990498": 1.0}` | **0.0** | ✅ **NO MATCH** |

**Total execution time**: 17.4 seconds (2 circuits)
**Per-circuit time**: ~8-9 seconds (mostly Azure queue wait)

### Pipeline Validated End-to-End

```
Java Orchestrator
  → Build IonQ circuit JSON (ionq.circuit.v1, gateset=qis)
  → POST /jobs → get SAS URI
  → Upload circuit blob to Azure Storage
  → PUT job submission
  → Poll job status (Waiting → Succeeded)
  → GET output data URI → parse histogram
  → Extract ancilla bit → determine match/no-match
```

### Key Technical Details

- **Input format**: `ionq.circuit.v1` (NOT v0 — v0 was rejected by Azure)
- **Gate set**: `qis` (native IonQ gate set)
- **Multi-control decomposition**: Toffoli cascade with scratch qubits instead of single n-controlled gate
- **Confidence**: 1.0 (100%) — expected on simulator (no quantum noise)

### Job IDs

| Circuit | Job ID | Status | Duration |
|---------|--------|--------|----------|
| F vs F | `b3d50ee9-d937-41b1-a61a-931b9cb67c85` | Succeeded | ~8s |
| F vs C | `fd73af30-e507-49f3-a93e-2f54e87c8bcb` | Succeeded | ~7s |

### Logs

```
06:08:07 SharkSearchService  : Searching 'F' in dataset '2_letters' (2 rows) using AzureQuantum[ionq.simulator]
06:08:07 AzureQuantumClient  : Built IonQ circuit: 23 qubits, 8 data bits, target=ionq.simulator
06:08:08 AzureQuantumClient  : Got container SAS URI for job b3d50ee9
06:08:09 AzureQuantumClient  : Uploaded circuit to blob storage
06:08:09 AzureQuantumClient  : Job submitted: b3d50ee9
06:08:16 AzureQuantumClient  : Job completed: b3d50ee9
06:08:16 AzureQuantumClient  : Raw results: {"histogram":{"8388450": 1.0}}
06:08:16 AzureQuantumClient  : Ancilla match probability: 1.0
06:08:16 SharkSearchService  : ✓ MATCH: row 0 'F' (confidence: 1.0)
06:08:17 AzureQuantumClient  : Built IonQ circuit: 23 qubits, 8 data bits, target=ionq.simulator
06:08:17 AzureQuantumClient  : Job submitted: fd73af30
06:08:24 AzureQuantumClient  : Job completed: fd73af30
06:08:24 AzureQuantumClient  : Raw results: {"histogram":{"1990498": 1.0}}
06:08:24 AzureQuantumClient  : Ancilla match probability: 0.0
06:08:24 SharkSearchService  : Search complete: 1 matches in 17417ms
```

## Qubit Formula Reference

```
qubits = 2 × byteLen × 8 + 1 + max(0, byteLen × 8 - 2)

Examples:
  1 byte  → 23 qubits  (IonQ Simulator ✅)
  2 bytes → 49 qubits  (exceeds simulator 29-qubit limit)
```
