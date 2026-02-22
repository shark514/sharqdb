![SharQDB](logo.png)

# SharQDB — Comment ça marche (avec un vrai exemple)

> **☕ Un mot avant de commencer** — Faire tourner des circuits sur de vrais ordinateurs quantiques, ça coûte cher. Très cher. Chaque exécution sur du hardware IonQ nous revient à ~34$ CAD. Pas par heure — par circuit. Si ce projet vous intéresse et que vous voulez nous aider à continuer d'explorer, un petit don fait une vraie différence. Merci. 🙏
>
> [![Ko-fi](https://img.shields.io/badge/Ko--fi-Support%20SharQDB-FF5E5B?logo=ko-fi&logoColor=white)](https://ko-fi.com/sharqdb)

## Le problème

Tu as une liste de lettres et tu cherches "F".

```
Dataset : [ "F", "C" ]
Recherche : "F"
```

## Ce qu'un ordi classique fait

```
Pour chaque ligne du dataset :
    Prendre la lettre (ex: "F" = 01000110 en binaire)
    Prendre la recherche ("F" = 01000110)
    Comparer bit par bit :
        bit 0 : 0 == 0 ? oui
        bit 1 : 1 == 1 ? oui
        bit 2 : 1 == 1 ? oui
        ...les 8 bits un par un
    Si TOUS les bits matchent → TROUVÉ
```

→ 8 comparaisons **séquentielles** par lettre.

## Ce que SharQDB fait avec un circuit quantique

```
Pour chaque ligne du dataset :

    1. ENCODER la recherche dans 8 qubits "référence"
       qubit_ref = |01000110⟩  (F en binaire)
       
    2. ENCODER la donnée dans 8 qubits "data"  
       qubit_data = |01000110⟩  (F en binaire, ligne 0)

    3. COMPARER tous les bits EN MÊME TEMPS
       Pour chaque paire (ref[i], data[i]) :
           CNOT(ref[i], data[i])
           // Si les 2 bits sont pareils → data[i] devient 0
           // Si différents → data[i] devient 1
       
       Inverser les data qubits (porte X)
       // Maintenant : bit qui matchait = 1, bit différent = 0

    4. VÉRIFIER si TOUS les bits matchent
       Toffoli cascade sur les 8 data qubits → ancilla
       // Si les 8 bits sont TOUS à 1 → ancilla = 1 (MATCH)
       // Si UN SEUL bit est à 0 → ancilla = 0 (PAS MATCH)

    5. MESURER l'ancilla
       Si ancilla = 1 → MATCH (cette ligne contient "F")
       Si ancilla = 0 → PAS MATCH
```

## L'avantage quantique

L'étape 3 (CNOT) compare les 8 bits **en une seule opération quantique** grâce à la superposition. Un CPU fait ça bit par bit. Plus la chaîne est longue, plus l'avantage grandit.

## Concrètement, ce qui s'est passé le 22 février 2026

```
Circuit 1 : "F" vs "F" (ligne 0)
  → Envoyé à IonQ Forte Enterprise (vrais ions piégés)
  → 23 qubits, 100 mesures (shots)
  → Résultat : ancilla = 1 dans 90% des cas
  → Verdict : MATCH ✅

Circuit 2 : "F" vs "C" (ligne 1)  
  → Même hardware
  → Résultat : ancilla = 1 dans 2% des cas (bruit)
  → Verdict : PAS MATCH ✅

Coût : ~34$ CAD par circuit
Temps d'exécution sur le hardware : 1.2 secondes
```

## Pourquoi c'est pas 100% ?

Parce que les vrais qubits sont imparfaits — les ions bougent, les lasers dérivent, la décohérence fait son travail. 90% match vs 2% no-match, c'est **excellent** pour du hardware NISQ en 2026. La frontière est claire : au-dessus de ~50% = MATCH, en dessous = PAS MATCH.
