/// SharQDB Optimized CMP Circuit — No Toffoli, 1 byte (8 bits)
///
/// Instead of using a multi-controlled Toffoli to collapse all bit comparisons
/// into a single ancilla qubit, we measure each data qubit individually and
/// perform the AND classically. This reduces qubit count from 23 to 16 for 1 byte.
///
/// Trade-off: On real hardware, each qubit measurement has independent noise,
/// so the effective confidence is p^n where p is single-qubit fidelity.
/// But we save qubits and avoid deep Toffoli cascades.

namespace SharQDB.Optimized {

    open Microsoft.Quantum.Canon;
    open Microsoft.Quantum.Intrinsic;
    open Microsoft.Quantum.Measurement;

    /// Compares reference bits vs data bits without Toffoli.
    /// Returns true if ALL individual qubit measurements indicate match.
    @EntryPoint()
    operation CompareBitsOptimized(referenceBits : Bool[], dataBits : Bool[]) : Bool {
        let nBits = Length(referenceBits);

        use refQubits = Qubit[nBits];
        use dataQubits = Qubit[nBits];

        // Step 1: Encode reference bits
        for i in 0..nBits - 1 {
            if referenceBits[i] {
                X(refQubits[i]);
            }
        }

        // Step 2: Encode data bits
        for i in 0..nBits - 1 {
            if dataBits[i] {
                X(dataQubits[i]);
            }
        }

        // Step 3: CNOT reference -> data
        for i in 0..nBits - 1 {
            CNOT(refQubits[i], dataQubits[i]);
        }

        // Step 4: Flip data qubits (|1⟩ = match)
        for i in 0..nBits - 1 {
            X(dataQubits[i]);
        }

        // Step 5: Measure each data qubit individually
        mutable allMatch = true;
        for i in 0..nBits - 1 {
            if M(dataQubits[i]) == Zero {
                set allMatch = false;
            }
        }

        // Reset
        ResetAll(refQubits + dataQubits);

        return allMatch;
    }
}
