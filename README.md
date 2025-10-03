# Log Wars Engine

A simplified Java implementation of the "Log Wars" analytics engine. It builds a columnar index over CSV logs and exposes CLI commands to run distinct-count, top-K, and user-action queries. A Docker-based harness is included to run repeatable benchmarks.

## Project layout

- `engine-core/` – core indexing, codecs, dictionaries, and query logic.
- `engine-cli/` – picocli-based command-line application.
- `data/example.csv` – tiny dataset used by tests and examples.
- `queries/suite_public.json` – minimal public query suite.
- `out/` – host directory for benchmark results.

## Requirements

- Java 17+
- Maven 3.9+

## Build

```
mvn -q -DskipTests package
```

## Usage

### Build index

```
java -jar engine-cli/target/engine-cli-0.1.0-SNAPSHOT-shaded.jar build \
  --data data/example.csv \
  --index /tmp/logwars-index
```

### Queries

```
java -jar engine-cli/target/engine-cli-0.1.0-SNAPSHOT-shaded.jar q1 \
  --index /tmp/logwars-index --t1 1759415395000 --t2 1759418010311
```

```
java -jar engine-cli/target/engine-cli-0.1.0-SNAPSHOT-shaded.jar q2 \
  --index /tmp/logwars-index --t1 1759415395000 --t2 1759418010311 --k 3
```

```
java -jar engine-cli/target/engine-cli-0.1.0-SNAPSHOT-shaded.jar q3 \
  --index /tmp/logwars-index --t1 1759415395000 --t2 1759418010311 \
  --user kuyxmftc.ejems@eaovyd.example \
  --action 88a4a464-8a88-c3bb-29ec-354d63af0e7e
```

Naïve commands scan the CSV directly for correctness checks: `naive-q1`, `naive-q2`, and `naive-q3` with analogous options.

## Docker benchmark harness

Build the fat JAR and image:

```
docker compose build
```

Run the harness (mounts `./data`, `./queries`, `./out`):

```
docker compose up
```

The harness will:

1. Build the index using `engine build`.
2. Execute the query suite multiple times.
3. Write detailed latency data to `out/latencies.csv` and a summary to `out/summary.json`.

## Testing

```
mvn test
```

## Notes

- The engine stores data in 100k-row blocks by default (configurable via `--block-size`).
- Columns are delta-varint encoded (timestamps) and dictionary coded (users/actions). Pre-aggregates include HyperLogLog sketches, action counts, and per-user positional indexes.
- Query execution loads the minimal block slices required for the requested time range.
