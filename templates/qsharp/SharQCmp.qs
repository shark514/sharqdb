/// SharQDB Quantum CMP Circuit Template
///
/// Compares two byte arrays (reference query vs row data) using quantum parallelism.
/// All bits are compared SIMULTANEOUSLY in a single quantum operation.
///
/// Architecture:
///   - Reference qubits: encode the search query bytes (prepared via X gates)
///   - Data qubits: encode the row's bytes (prepared via X gates)
///   - Ancilla qubit: measures to |1⟩ if and only if ALL bits match
///
/// Circuit pattern for each bit pair:
///   1. Prepare reference qubit to match query bit (X if bit=1)
///   2. Prepare data qubit to match row bit (X if bit=1)
///   3. CNOT(reference, data) — data becomes |0⟩ if bits match, |1⟩ if different
///   4. X(data) — flip so |1⟩ means match
///   5. Multi-controlled Toffoli: all data qubits control ancilla
///
/// For N-byte comparison: needs N*8 reference qubits + N*8 data qubits + 1 ancilla
/// Example: 2-byte country code = 16 + 16 + 1 = 33 qubits

namespace SharQDB {

    open Microsoft.Quantum.Canon;
    open Microsoft.Quantum.Intrinsic;
    open Microsoft.Quantum.Measurement;

    /// Performs a quantum byte-comparison between reference and data.
    /// Returns true if all bits match.
    @EntryPoint()
    operation CompareBits(referenceBits : Bool[], dataBits : Bool[]) : Bool {
        let nBits = Length(referenceBits);

        // Allocate: nBits reference + nBits data + 1 ancilla
        use refQubits = Qubit[nBits];
        use dataQubits = Qubit[nBits];
        use ancilla = Qubit();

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

        // Step 3: CNOT reference -> data (data becomes |0⟩ if match)
        for i in 0..nBits - 1 {
            CNOT(refQubits[i], dataQubits[i]);
        }

        // Step 4: Flip data qubits so |1⟩ = match
        for i in 0..nBits - 1 {
            X(dataQubits[i]);
        }

        // Step 5: Multi-controlled Toffoli — ancilla = AND of all data qubits
        Controlled X(dataQubits, ancilla);

        // Measure ancilla
        let result = M(ancilla) == One;

        // Reset all qubits
        ResetAll(refQubits + dataQubits + [ancilla]);

        return result;
    }
}
