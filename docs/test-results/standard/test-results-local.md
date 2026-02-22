![SharQDB](logo.png)

# SharQDB — Test Results: LocalSimulator

## Environment

- **Date**: 2026-02-22
- **Java**: OpenJDK 21.0.9
- **Maven**: 3.9.9
- **OS**: Ubuntu Linux 6.14.0 (x64)
- **Executor**: LocalSimulator (pure Java, no external dependencies)

## Unit Tests

16 tests — **all passing**.

```
Tests run: 16, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS (4.8s)
```

### Test Coverage

| Test | Query | Dataset | Expected | Result |
|------|-------|---------|----------|--------|
| searchFR | FR | 4_countries | row 0 (France) | ✅ MATCH |
| searchCA | CA | 4_countries | row 1 (Canada) | ✅ MATCH |
| searchEN | EN | 4_countries | row 2 (England) | ✅ MATCH |
| searchUS | US | 4_countries | row 3 (United States) | ✅ MATCH |
| searchAllCountries | FR,CA,EN,US | 4_countries | each found | ✅ ALL MATCH |
| searchNotFound | XX | 4_countries | no match | ✅ EMPTY |
| searchParis | Paris | 6_cities | row 0 | ✅ MATCH |
| searchLaval | Laval | 6_cities | row 1 | ✅ MATCH |
| searchLondon | London | 6_cities | row 4 | ✅ MATCH |
| searchCityNotFound | Tokyo | 6_cities | no match | ✅ EMPTY |
| qubitCount | — | — | 16 bits for 2-byte code | ✅ CORRECT |
| cmpMatch | FR vs FR | — | match | ✅ MATCH |
| cmpNoMatch | FR vs CA | — | no match | ✅ NO MATCH |
| circuitTemplate | — | — | correct bit encoding | ✅ CORRECT |
| executorInterface | — | — | LocalSimulator implements QuantumExecutor | ✅ CORRECT |
| datasetLoading | — | — | datasets load from JSON | ✅ CORRECT |

## REST API Tests (Live Service)

Service started on `http://localhost:8080`, tested via curl.

### 4 Countries Dataset

```bash
$ curl "http://localhost:8080/search?query=FR&dataset=4_countries"
{
    "query": "FR",
    "dataset": "4_countries",
    "totalRows": 4,
    "circuitsExecuted": 4,
    "executionTimeMs": 54,
    "matches": [
        {
            "rowIndex": 0,
            "code": "FR",
            "name": "France",
            "confidence": 1.0
        }
    ]
}

$ curl "http://localhost:8080/search?query=CA&dataset=4_countries"
{
    "query": "CA",
    "dataset": "4_countries",
    "totalRows": 4,
    "circuitsExecuted": 4,
    "executionTimeMs": 3,
    "matches": [
        {
            "rowIndex": 1,
            "code": "CA",
            "name": "Canada",
            "confidence": 1.0
        }
    ]
}

$ curl "http://localhost:8080/search?query=EN&dataset=4_countries"
{
    "query": "EN",
    "dataset": "4_countries",
    "totalRows": 4,
    "circuitsExecuted": 4,
    "executionTimeMs": 3,
    "matches": [
        {
            "rowIndex": 2,
            "code": "EN",
            "name": "England (GB)",
            "confidence": 1.0
        }
    ]
}

$ curl "http://localhost:8080/search?query=US&dataset=4_countries"
{
    "query": "US",
    "dataset": "4_countries",
    "totalRows": 4,
    "circuitsExecuted": 4,
    "executionTimeMs": 3,
    "matches": [
        {
            "rowIndex": 3,
            "code": "US",
            "name": "United States",
            "confidence": 1.0
        }
    ]
}

$ curl "http://localhost:8080/search?query=XX&dataset=4_countries"
{
    "query": "XX",
    "dataset": "4_countries",
    "totalRows": 4,
    "circuitsExecuted": 4,
    "executionTimeMs": 3,
    "matches": []
}
```

### 6 Cities Dataset

```bash
$ curl "http://localhost:8080/search?query=Paris&dataset=6_cities"
{
    "query": "Paris",
    "dataset": "6_cities",
    "totalRows": 6,
    "circuitsExecuted": 6,
    "executionTimeMs": 3,
    "matches": [
        {
            "rowIndex": 0,
            "code": "Paris",
            "confidence": 1.0
        }
    ]
}

$ curl "http://localhost:8080/search?query=Bruxelles&dataset=6_cities"
{
    "query": "Bruxelles",
    "dataset": "6_cities",
    "totalRows": 6,
    "circuitsExecuted": 6,
    "executionTimeMs": 3,
    "matches": [
        {
            "rowIndex": 2,
            "code": "Bruxelles",
            "confidence": 1.0
        }
    ]
}

$ curl "http://localhost:8080/search?query=Montréal&dataset=6_cities"
{
    "query": "Montréal",
    "dataset": "6_cities",
    "totalRows": 6,
    "circuitsExecuted": 6,
    "executionTimeMs": 4,
    "matches": [
        {
            "rowIndex": 5,
            "code": "Montréal",
            "confidence": 1.0
        }
    ]
}
```

## Performance Summary

| Dataset | Rows | Circuits | Avg Time |
|---------|------|----------|----------|
| 4_countries | 4 | 4 | 3ms |
| 6_cities | 6 | 6 | 3-4ms |

**Confidence**: 1.0 (100%) for all matches on the local simulator. This is expected — the simulator performs exact bitwise comparison with no quantum noise.

On real quantum hardware (IonQ Forte), confidence will be < 1.0 due to gate errors and decoherence. Typical expected range: 0.85-0.95.
