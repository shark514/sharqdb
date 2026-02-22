# SharQDB — Template Tests (LocalSimulator)

**Date**: 2026-02-22
**Executor**: LocalSimulator
**API**: POST /search (template-based)

## Results

### STANDARD Template
```json
POST /search {"query":"F","dataset":["F","C"],"template":"STANDARD"}

Response:
{
  "query": "F",
  "dataset": "F,C",
  "template": "standard",
  "qubitsPerCircuit": 23,
  "totalRows": 2,
  "circuitsExecuted": 2,
  "executionTimeMs": 21,
  "executor": "LocalSimulator",
  "matches": [{"index":0,"value":"F","name":"F","confidence":1.0,"rowIndex":0,"code":"F"}]
}
```
- **Result**: ✅ MATCH (F found at index 0)
- **Confidence**: 1.0
- **Qubits**: 23
- **Time**: 21ms

### OPTIMIZED Template
```json
POST /search {"query":"F","dataset":["F","C"],"template":"OPTIMIZED"}

Response:
{
  "query": "F",
  "dataset": "F,C",
  "template": "optimized",
  "qubitsPerCircuit": 16,
  "totalRows": 2,
  "circuitsExecuted": 2,
  "executionTimeMs": 6,
  "executor": "LocalSimulator",
  "matches": [{"index":0,"value":"F","name":"F","confidence":1.0,"rowIndex":0,"code":"F"}]
}
```
- **Result**: ✅ MATCH (F found at index 0)
- **Confidence**: 1.0
- **Qubits**: 16 (vs 23 for STANDARD — 30% reduction)
- **Time**: 6ms

### OPTIMIZED32 Template
```json
POST /search {"query":"CA","dataset":["FR","EN","CA","US"],"template":"OPTIMIZED32"}

Response:
{
  "query": "CA",
  "dataset": "FR,EN,CA,US",
  "template": "optimized32",
  "qubitsPerCircuit": 32,
  "totalRows": 4,
  "circuitsExecuted": 4,
  "executionTimeMs": 10,
  "executor": "LocalSimulator",
  "matches": [{"index":2,"value":"CA","name":"CA","confidence":1.0,"rowIndex":2,"code":"CA"}]
}
```
- **Result**: ✅ MATCH (CA found at index 2)
- **Confidence**: 1.0
- **Qubits**: 32
- **Time**: 10ms

## Summary

| Template | Qubits | Time | Match | Confidence |
|----------|--------|------|-------|------------|
| STANDARD | 23 | 21ms | ✅ | 1.0 |
| OPTIMIZED | 16 | 6ms | ✅ | 1.0 |
| OPTIMIZED32 | 32 | 10ms | ✅ | 1.0 |

## IonQ Simulator Tests

**Status**: ❌ BLOCKED — Azure Quantum API key returns 401 (unauthorized).
The API key in the vault appears to be expired or invalid. Need to regenerate from Azure Portal.

All 3 templates work correctly on LocalSimulator. IonQ testing requires valid Azure credentials.
