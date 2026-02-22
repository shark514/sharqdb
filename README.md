![SharQDB](docs/logo.png)

# 🦈 SharQDB

**A quantum circuit orchestrator for real-data operations.**

[![Ko-fi](https://img.shields.io/badge/Ko--fi-Support%20SharQDB-FF5E5B?logo=ko-fi&logoColor=white)](https://ko-fi.com/sharqdb)

SharQDB generates, submits, and consolidates quantum circuits based on predefined templates. It is not a database — it is an execution planner that uses quantum processors as parallel byte comparators.

The first use case is database search: comparing each row of a dataset against a reference using quantum superposition. But the architecture is generic — any operation that benefits from parallel bitwise computation can be templated.

## What SharQDB Does

1. **Takes a template** — a predefined quantum circuit (e.g. CMP for byte comparison)
2. **Generates an execution plan** — N circuits from the same template, each with different data injected
3. **Submits to quantum hardware** — batch execution via Azure Quantum REST API
4. **Consolidates results** — aggregates measurements and returns the answer

## How the CMP Use Case Works

```
Query: "Find FR in the countries table"

SharQDB (Java orchestrator):
  ├─ Template: Q# CMP circuit (compiled once)
  ├─ Generates circuit #0: CMP(FR, FR) → match ✅
  ├─ Generates circuit #1: CMP(FR, CA) → no match
  ├─ Generates circuit #2: CMP(FR, EN) → no match
  ├─ Generates circuit #3: CMP(FR, US) → no match
  ├─ Batch submit → Azure Quantum
  └─ Result: "FR found at index 0"
```

Each circuit compares the **real bytes** of the data — not an index, not a hash. The ASCII bytes of "FR" (0x46 0x52) are encoded in qubits and compared against the bytes of each row simultaneously in a single quantum operation.

## Why Not Grover?

Every existing "quantum database" project (PlankDB, Joel Leach's QuantumDatabaseSearch) uses Grover's algorithm. They all have the same problem: **they don't actually compare data.**

Grover requires loading the entire dataset into superposition in one circuit. The program assigns each row a numeric index (000, 001, 010...) and searches for that index. The quantum processor never sees the actual data — it just confirms "yes, index 101 exists." The mapping from index to data is done classically. It's a demo of Grover, not a real database search.

**SharQDB is different:**

| | Grover-based (PlankDB, etc.) | SharQDB |
|---|---|---|
| What the QPU sees | Numeric indexes (0–255 for 1 byte) | Real data bytes (actual content) |
| What it searches | "Is index N in the list?" | "Does this value match?" |
| Data comparison | **None** — only searches positions | **Bitwise** — compares actual bytes |
| Circuit model | One circuit for the **entire table** | One circuit **per row** |
| Row limit | **Hard cap** — all rows must fit in one circuit | **Unlimited** — rows are independent |
| Value size | Limited to numeric indexes (1 byte = 256 possible values) | Limited by qubit count (2n qubits per n bits) |

### Scaling comparison

| Qubits available | Grover (PlankDB) | SharQDB |
|---|---|---|
| 36 | ~8 numeric indexes (no real data) | **Unlimited rows**, each up to 2 bytes of real data |
| 100 | ~32 numeric indexes (no real data) | **Unlimited rows**, each up to 6 bytes of real data |
| 1000 | ~256 numeric indexes (no real data) | **Unlimited rows**, each up to 62 bytes of real data |

**The fundamental difference**: Grover-based approaches search *positions* in a list — the QPU never sees actual data, just index numbers (0 to N). A 1-byte index gives you 256 possible positions, that's it. SharQDB compares *actual byte content* — the QPU encodes real data (like "CA", "France", etc.) and performs a bitwise comparison. More qubits = longer strings, not more rows.

## Performance

The quantum CMP advantage is at the instruction level. A classical CPU compares bytes register by register (64 bits max per `CMP` instruction). A quantum circuit compares **all bits simultaneously** in one operation.

- 500-byte string: classical CPU needs ~8-63 `CMP` operations. Quantum CMP: **1 operation.**
- The gain scales with string length and available qubits.

The real bottleneck today is **circuit submission latency** — network round-trips to cloud quantum providers. With dedicated, low-latency access to a QPU, SharQDB would achieve significant performance gains over both classical and Grover-based approaches.

An exclusive, zero-latency connection to a quantum processor would make SharQDB competitive with classical databases for full-table scans of long strings.

## 🏆 Hardware Results — IonQ Forte Enterprise

SharQDB has been validated on **real quantum hardware** (IonQ Forte Enterprise via Azure Quantum).

### 1-Byte Comparison (23 qubits — standard template)

| Metric | Value |
|--------|-------|
| Match confidence | **90%** |
| Noise | 2% |
| Qubits used | 23 |
| Template | `standard` (Toffoli-based) |

### 2-Byte Comparison (32 qubits — optimized32 template)

| Metric | Value |
|--------|-------|
| Match confidence | **97%** |
| Noise | 0% |
| Qubits used | 32 |
| Template | `optimized32` |

### Full Table Scan

> **"CA" found in ["FR", "EN", "CA", "US"]** on IonQ Forte Enterprise — real quantum hardware, real data bytes.

Total cost of all hardware tests: **$817.44 CAD**.

> **Note**: Le coût total facturé ($817.44 CAD) inclut des doublons causés par des crashes serveur pendant les tests. Seulement 9 circuits sur 24 étaient nécessaires ($306.54 CAD).

## Circuit Templates

SharQDB ships with 3 circuit templates:

| Template | Qubits | Technique | Best for |
|----------|--------|-----------|----------|
| `standard` | 23 | Toffoli cascade | 1-byte, reference implementation |
| `optimized` | 16 | Optimized gates | 1-byte, fewer qubits |
| `optimized32` | 32 | Optimized 2-byte | 2-byte values (country codes, etc.) |

Template documentation: [`docs/templates/`](docs/templates/)

## Architecture

```
┌──────────────────────────────────────────────┐
│              SharQDB (Java Spring Boot)        │
│                                                │
│  ┌─────────────┐  ┌──────────────────────┐    │
│  │  Templates   │  │  Execution Planner   │    │
│  │  (Q# CMP,   │  │  (how many circuits,  │    │
│  │   future...) │  │   what data to inject)│    │
│  └──────┬──────┘  └──────────┬───────────┘    │
│         │                    │                 │
│         └────────┬───────────┘                 │
│                  ▼                              │
│       ┌─────────────────────┐                  │
│       │  Circuit Generator   │                  │
│       │  template + data     │                  │
│       │  → ready circuits    │                  │
│       └─────────┬───────────┘                  │
│                 ▼                               │
│       ┌─────────────────────┐                  │
│       │   Quantum Executor   │                  │
│       │  LocalSimulator (dev)│                  │
│       │  AzureQuantum (prod) │                  │
│       └─────────┬───────────┘                  │
│                 ▼                               │
│       ┌─────────────────────┐                  │
│       │    Consolidator      │                  │
│       │  aggregate results   │                  │
│       │  → final answer      │                  │
│       └─────────────────────┘                  │
└──────────────────────────────────────────────┘
                    │
            Azure Quantum REST API
                    │
        ┌───────────┴───────────┐
        │   IonQ Forte (36 qb)  │
        │   Quantinuum H2       │
        │   IBM Eagle/Condor    │
        └───────────────────────┘
```

## Possible Use Cases Beyond Database Search

- **Pattern matching** — search for a byte pattern in a data stream
- **Cryptanalysis** — parallel hash comparison
- **Bioinformatics** — DNA sequence matching (ATCG = 2 bits per base)
- **Network security** — deep packet inspection, signature matching

Any problem that reduces to "compare a reference against many data blocks" can use a SharQDB template.

## Sample Data

Three datasets are provided in `data/` for testing and benchmarking:

| File | Content | Entries | Bytes/entry | Bits/entry |
|------|---------|---------|-------------|------------|
| `sample_4_countries.json` | FR, CA, EN, US | 4 | 2 | 16 |
| `sample_all_countries.json` | AD → ZA (ISO 3166-1) | 121 | 2 | 16 |
| `sample_6_cities.json` | Paris, Laval, Bruxelles, Chicago, London, Montréal | 6 | 5-9 | 40-72 |

## Getting Started

### Prerequisites

- Java 21+
- Maven 8+ (wrapper included)

### Build

```bash
git clone https://gitlab.eparknshare.com/pierre/sharkdb.git
cd sharqdb
mvn clean package
```

### Build the JAR

```bash
mvn package -DskipTests
```

### Run tests

```bash
mvn test
```

### Start the service

```bash
java -jar target/sharqdb-0.1.0-SNAPSHOT.jar
```

The API starts on `http://localhost:8080`.

### Search example

```bash
# Search for "CA" in a dataset using the optimized 2-byte template
curl -X POST http://localhost:8080/search \
  -H "Content-Type: application/json" \
  -d '{"query":"CA","dataset":["FR","EN","CA","US"],"template":"optimized32"}'
```

Response:
```json
{
  "query": "CA",
  "dataset": "FR,EN,CA,US",
  "template": "optimized32",
  "qubitsPerCircuit": 32,
  "totalRows": 4,
  "circuitsExecuted": 4,
  "matches": [{"index": 2, "value": "CA", "confidence": 0.97}],
  "executor": "AzureQuantum[ionq.qpu.forte-enterprise-1]"
}
```

### Postman Collection

Import [`docs/sharqdb-postman.json`](docs/sharqdb-postman.json) into Postman for ready-to-use requests.

### Project structure

```
sharqdb/
├── docs/
│   ├── concept.md               # Technical concept document
│   ├── article.md               # Article / write-up
│   ├── logo.png / logo.svg      # SharQDB logo
│   ├── openapi.yaml             # OpenAPI spec
│   ├── sharqdb-postman.json     # Postman collection
│   ├── templates/               # Template documentation
│   │   ├── cmp-standard.md
│   │   ├── cmp-optimized.md
│   │   └── cmp-optimized32.md
│   └── test-results/            # Hardware & simulator test results
│       ├── standard/            # 1-byte, 23 qubits (Toffoli)
│       ├── optimized/           # 1-byte, 16 qubits (no Toffoli)
│       └── optimized32/         # 2-byte, 32 qubits
├── templates/
│   ├── qsharp/                  # Q# circuit templates
│   │   ├── SharQCmp.qs
│   │   ├── SharQCmpOptimized.qs
│   │   └── SharQCmpOptimized32.qs
│   └── ionq/                    # IonQ native JSON templates
│       ├── cmp-standard.json
│       ├── cmp-optimized.json
│       └── cmp-optimized32.json
├── src/main/java/com/sharqdb/
│   ├── SharQDbApplication.java  # Spring Boot entry point
│   ├── config/
│   │   └── QuantumConfig.java
│   ├── controller/
│   │   └── SearchController.java
│   ├── model/
│   │   ├── Dataset.java
│   │   ├── SearchRequest.java
│   │   └── SearchResult.java
│   ├── quantum/
│   │   ├── CircuitTemplate.java     # Template → circuit with data
│   │   ├── TemplateEngine.java      # Template selection & loading
│   │   ├── QuantumExecutor.java     # Interface (simulator or real QPU)
│   │   ├── LocalSimulator.java      # Pure Java simulator for dev
│   │   └── AzureQuantumClient.java  # Azure Quantum REST API (prod)
│   └── service/
│       └── SharQSearchService.java  # Orchestrator
├── src/test/java/com/sharqdb/       # Unit tests
├── src/test/resources/data/          # Sample datasets (JSON)
├── pom.xml
└── README.md
```

## Tech Stack

- **Java 21 / Spring Boot 3** — Orchestrator, REST API, WebSocket
- **Q#** — Quantum circuit templates
- **Maven** — Build system
- **Azure Quantum REST API** — Hardware access (IonQ Forte, Quantinuum)
- **Local simulator** — Pure Java, for development and testing

## Quantum Hardware & Providers

### Azure Quantum

SharQDB targets [Azure Quantum](https://azure.microsoft.com/en-us/products/quantum/) as its execution backend. Azure Quantum acts as a broker — you submit circuits once, and Azure routes them to the chosen hardware provider.

### Providers (cheapest first)

| Provider | Qubits | Min cost per circuit | Best for |
|----------|--------|---------------------|----------|
| **IonQ Forte** | 36 | ~$34 CAD (error mitigation off) | POC, low cost |
| **IonQ Simulator** | unlimited | **Free** | Testing circuit format |
| **Quantinuum H2** | 56 | ~$150+ (HQC credits) | High fidelity |
| **Microsoft Estimator** | — | Free | Resource estimation only |

**IonQ is the recommended provider** for SharQDB — cheapest real hardware and sufficient qubits (36) for 2-byte comparisons.

### Circuit Pipeline: Q# → QIR → Any Provider

SharQDB uses Q# as the single source of truth for circuit templates. The compilation pipeline:

```
SharQCmp.qs (Q# template)
      │
      ▼  dotnet build (one-time compilation)
      │
   QIR (Quantum Intermediate Representation — LLVM bitcode)
      │
      ▼  Java submits via Azure Quantum REST API
      │
   Azure Quantum (broker)
      │
      ├──→ IonQ Forte (36 qubits)      ← cheapest
      ├──→ IonQ Simulator               ← free, for format validation
      ├──→ Quantinuum H2 (56 qubits)   ← highest fidelity
      └──→ Future providers...
```

**Key advantage**: one template, multiple backends. Switching from IonQ to Quantinuum requires changing only the target parameter — the Q# template and QIR stay the same. Azure handles the translation to each provider's native format.

### Authentication

The Java service authenticates with Azure Quantum via OAuth2 (Azure AD service principal or managed identity). The subscription ID, resource group, and workspace name are configured in `application.properties`.

### Actual Cost (POC — Real Hardware)

| Test | Circuits | Provider | Cost (CAD) |
|------|----------|----------|------------|
| Format validation | 2 | IonQ Simulator | **Free** |
| 1-byte CMP (F vs F, F vs C) | 5 | IonQ Forte Enterprise | $170.30 |
| 2-byte search (CA in 4 countries) | 4 | IonQ Forte Enterprise | $136.24 |
| Duplicates (server crashes) | 15 | IonQ Forte Enterprise | $510.90 |
| **Total** | **24** | | **$817.44 CAD** |

> **Note**: Le coût total facturé ($817.44 CAD) inclut des doublons causés par des crashes serveur pendant les tests. Seulement 9 circuits sur 24 étaient nécessaires ($306.54 CAD).

☕ Help fund the next circuits: [ko-fi.com/sharqdb](https://ko-fi.com/sharqdb)

## Roadmap

### Phase 1 — Proof of Concept ✅ COMPLETE
- [x] Q# CMP circuit template (3 variants: standard, optimized, optimized32)
- [x] Java orchestrator with local simulator
- [x] Country code search POC (4 entries)
- [x] Unit tests passing
- [x] Azure Quantum account setup (AzureQuantum514, East US)
- [x] IonQ Simulator validation (1 byte, 23 qubits — 100% correct)
- [x] IonQ Forte Enterprise — 1-byte hardware validation (23 qubits, 90% confidence)
- [x] IonQ Forte Enterprise — 2-byte hardware validation (32 qubits, 97% confidence)
- [x] Full table scan: "CA" found in ["FR","EN","CA","US"] on real quantum hardware
- [x] Postman collection (`docs/sharqdb-postman.json`)

### Phase 2 — Execution Planner
- [ ] Parameterized circuits (compile once, inject data at runtime)
- [ ] Batch submission to Azure Quantum
- [ ] WebSocket interface for streaming queries
- [ ] Benchmarking framework (quantum vs classical comparison time)

### Phase 3 — Scale
- [ ] Additional templates beyond CMP
- [ ] Multi-QPU distribution
- [ ] Larger data blocks as hardware scales
- [ ] Query language (SQL-like subset)

## Origin

> "Every quantum database project out there is faking it — they search for indexes, not data. SharQDB does real byte comparison."

Born from a late-night conversation about quantum computing, databases, and the Red Book.

## ☕ Support This Project

Running quantum circuits on real hardware is expensive (~$34 CAD per circuit). If you like this project and want to help us keep experimenting, buy us a coffee!

**[☕ Buy me a coffee → ko-fi.com/sharqdb](https://ko-fi.com/sharqdb)**

## License

MIT — Open source, open science.

## Author

Pierre Henelle ([@pierrot81](https://t.me/pierrot81))
