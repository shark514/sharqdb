![SharQDB](../../logo.png)

# SharQDB — Test Results: IonQ Simulator (Optimized32 Template)

## Environment

- **Date**: 2026-02-22
- **Executor**: AzureQuantumClient → IonQ Simulator (cloud)
- **Workspace**: AzureQuantum514 (East US)
- **Target**: `ionq.simulator`
- **Template**: OPTIMIZED32
- **Qubits**: 32

## Result: ❌ FAILED

```
Error: Too many qubits requested
```

The IonQ Simulator is **limited to 29 qubits**. The Optimized32 template requires 32 qubits, which exceeds this limit.

## Why It Fails

| Resource | Available | Required |
|----------|-----------|----------|
| Simulator max qubits | 29 | 32 |
| Gap | — | **3 qubits over limit** |

## Workaround

The Optimized32 template **works on real hardware**:

- **IonQ Forte Enterprise**: 36 qubits (trapped ions) → ✅ 32 qubits fits
- See [Hardware test results](test-results-ionq-hardware.md) for successful execution

## Note

This is a simulator limitation, not a circuit design issue. The circuit is valid and executes correctly on IonQ Forte Enterprise hardware with 97% match confidence.
