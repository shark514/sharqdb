# CMP Optimized32 — Sans Toffoli, 2 bytes (32 qubits)

## Résumé

Même approche que `cmp-optimized` mais pour des valeurs de **2 bytes** (ex: codes pays, short integers). 16 bits comparés en parallèle, post-traitement classique.

**Template:** `templates/cmp-optimized32.json`  
**Q#:** `qsharp/SharQCmpOptimized32.qs`

## Nombre de qubits

| Bytes | Bits (n) | Ref | Data | Total |
|-------|----------|-----|------|-------|
| 2     | 16       | 16  | 16   | **32** |

**Formule:** `2*n = 2*16 = 32`

Comparaison : le standard pour 2 bytes nécessiterait **47 qubits**.

## Le cœur quantique : 16 CNOT parallèles

Le double du circuit 1-byte. **16 comparaisons en 1 step** :

```
CNOT(ref[0],  data[0])  ─┐
CNOT(ref[1],  data[1])   │
CNOT(ref[2],  data[2])   │
CNOT(ref[3],  data[3])   │
CNOT(ref[4],  data[4])   │
CNOT(ref[5],  data[5])   │
CNOT(ref[6],  data[6])   │
CNOT(ref[7],  data[7])   │ EN MÊME TEMPS
CNOT(ref[8],  data[8])   │ (1 seul "moment" quantique)
CNOT(ref[9],  data[9])   │
CNOT(ref[10], data[10])  │
CNOT(ref[11], data[11])  │
CNOT(ref[12], data[12])  │
CNOT(ref[13], data[13])  │
CNOT(ref[14], data[14])  │
CNOT(ref[15], data[15]) ─┘
```

## Ce qui diffère du standard

Identique à `cmp-optimized` : pas de Toffoli, mesure individuelle des 16 data qubits, AND classique en Java.

Pour 2 bytes avec Toffoli (standard), il faudrait 47 qubits et une cascade Toffoli de 14 scratch qubits. L'approche optimized réduit ça à **32 qubits** avec un circuit plat.

## Circuit complet (2 bytes = 32 qubits)

```
          ┌──────────┐  ┌──────────┐  ┌───────┐  ┌───────┐  ┌────────────────┐
ref[0-15] │ X gates  │  │          │  │ CNOT  │  │       │  │                │
          │ (encode  │  │          │  │ ref→  │  │       │  │                │
          │ query)   │  │          │  │ data  │  │       │  │                │
          └──────────┘  │          │  └───────┘  │       │  │                │
                        │          │             │       │  │                │
          ┌──────────┐  │          │  ┌───────┐  │ X     │  │ Measure ALL    │
data[0-15]│ X gates  │  │          │  │(targ) │  │ flip  │  │ 16 data qubits │
          │ (encode  │  │          │  │       │  │ data  │  │ → AND en Java  │
          │ data)    │  │          │  │       │  │       │  │                │
          └──────────┘  └──────────┘  └───────┘  └───────┘  └────────────────┘
  Step:       1              2           3           4              5
```

### Post-traitement Java

```java
boolean match = true;
for (int i = 0; i < 16; i++) {
    if (measurement[16 + i] != 1) {
        match = false;
        break;
    }
}
```

## Avantages

- ✅ **32 qubits** (vs 47 pour standard avec Toffoli)
- ✅ Circuit plat — profondeur constante quel que soit le nombre de bits
- ✅ Idéal pour comparer des codes pays (2 chars ASCII = 2 bytes)
- ✅ Exploite le maximum des QPU actuels (IonQ Aria = 25 qubits, Forte = 36)

## Inconvénients

- ❌ 32 qubits = nécessite IonQ Forte (Aria limité à 25 qubits)
- ❌ 16 mesures indépendantes → probabilité correcte = p^16
- ❌ Post-traitement classique obligatoire
- ❌ Plus de shots nécessaires pour atteindre la même confidence

## Coût estimé (IonQ)

- **Simulator:** gratuit
- **QPU (Forte):** ~$0.01-0.02 par circuit (32 qubits, ~40 gates)
- Ne tourne PAS sur Aria (max 25 qubits)

## Comparaison des 3 variantes (2 bytes)

| Variante | Qubits | Toffoli | Post-traitement | QPU minimum |
|----------|--------|---------|-----------------|-------------|
| standard | 47     | Oui     | Non             | Forte+      |
| optimized | N/A   | Non     | Oui             | N/A (1 byte)|
| **optimized32** | **32** | **Non** | **Oui** | **Forte** |
