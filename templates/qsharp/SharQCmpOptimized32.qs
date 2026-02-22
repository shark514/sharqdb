/// SharQDB Optimized CMP Circuit — No Toffoli, 2 bytes (16 bits, 32 qubits)
///
/// Same approach as SharkCmpOptimized but for 2-byte values (e.g., country codes).
/// 16 reference qubits + 16 data qubits = 32 qubits total.
/// Each data qubit measured independently; classical AND determines match.

namespace SharQDB.Optimized32 {

    open Microsoft.Quantum.Canon;
    open Microsoft.Quantum.Intrinsic;
    open Microsoft.Quantum.Measurement;

    /// Compares two 2-byte values (16 bits each) without Toffoli.
    @EntryPoint()
    operation CompareBitsOptimized32(referenceBits : Bool[], dataBits : Bool[]) : Bool {
        let nBits = Length(referenceBits);

        use refQubits = Qubit[nBits];
        use dataQubits = Qubit[nBits];

        // Encode reference bits
        for i in 0..nBits - 1 {
            if referenceBits[i] {
                X(refQubits[i]);
            }
        }

        // Encode data bits
        for i in 0..nBits - 1 {
            if dataBits[i] {
                X(dataQubits[i]);
            }
        }

        // CNOT comparison
        for i in 0..nBits - 1 {
            CNOT(refQubits[i], dataQubits[i]);
        }

        // Flip for match detection
        for i in 0..nBits - 1 {
            X(dataQubits[i]);
        }

        // Measure individually, classical AND
        mutable allMatch = true;
        for i in 0..nBits - 1 {
            if M(dataQubits[i]) == Zero {
                set allMatch = false;
            }
        }

        ResetAll(refQubits + dataQubits);

        return allMatch;
    }
}
