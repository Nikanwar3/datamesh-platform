# DataMesh — Distributed Data Catalog & Lineage Platform

A simplified enterprise data platform in the spirit of a Spotify-style Backend Engineer, Data
Platform role: a dataset catalog with schema evolution, lineage tracking (DAG + OpenLineage
ingestion), event-driven metadata processing over Kafka, a Spark/Iceberg/MinIO batch pipeline, and
configurable data-quality gates on publishing.

## Contents

- [Architecture](#architecture)
- [Tech stack](#tech-stack)
- [Project structure](#project-structure)
- [Running locally](#running-locally)
- [Database schema](#database-schema)
- [Kafka topics](#kafka-topics)
- [API examples / demo workflow](#api-examples--demo-workflow)
- [Spark batch pipeline](#spark-batch-pipeline)
- [Testing](#testing)
- [CI/CD](#cicd)
- [Known limitations in this environment](#known-limitations-in-this-environment).

## Architecture

```mermaid
flowchart TB
    subgraph Clients
        U[REST clients / Swagger UI]
    end

    subgraph CatalogService["catalog-service (Spring Boot, modular monolith)"]
        direction TB
        Catalog[catalog<br/>dataset registry, search, lifecycle]
        Schema[schema<br/>versions, compatibility checks]
        Lineage[lineage<br/>DAG edges, OpenLineage ingestion]
        Pipeline[pipeline<br/>run tracking]
        Quality[quality<br/>rules, validation, publish gate]
        Events[events<br/>transactional outbox, Kafka producer/consumer]
        Common[common<br/>exceptions, paging, Redis cache config]
    end

    U -->|/api/v1/datasets| Catalog
    U -->|/api/v1/datasets/-id-/schemas| Schema
    U -->|/api/v1/lineage, /lineage/openlineage| Lineage
    U -->|/api/v1/pipeline-runs| Pipeline
    U -->|/api/v1/datasets/-id-/quality| Quality

    Catalog -.->|publish gate port| Quality
    Catalog --> Events
    Schema --> Events
    Lineage --> Events
    Pipeline --> Events

    Events -->|outbox row, same DB txn| PG[(PostgreSQL)]
    Events -->|relay poll -> publish| Kafka[(Kafka)]
    Kafka -->|idempotent consume| Events

    Catalog --> Redis[(Redis cache)]
    Catalog --> PG
    Schema --> PG
    Lineage --> PG
    Pipeline --> PG
    Quality --> PG

    subgraph SparkJobs["spark-jobs (standalone Spark app)"]
        Spark[TransactionAggregationJob<br/>clean -> transform -> aggregate]
    end

    Spark -->|writes Iceberg table| MinIO[(MinIO / S3A)]
    Spark -.->|OpenLineage RunEvents - optional| Lineage

    CatalogService --> OTel[OpenTelemetry traces -> Jaeger]
    CatalogService --> Prom[Prometheus metrics]
```

**Modules** map directly to Java packages under `com.datamesh` in `catalog-service` (a single
Spring Boot deployable, not separate Maven modules — a true "modular monolith" rather than a
distributed system, per the brief). Dataset *search* is implemented inside `catalog` itself
(JPA Specifications over the `Dataset` aggregate) rather than as a separate module: a dedicated
`search` package would only re-export catalog's own repository, which is the kind of
unnecessary abstraction the brief explicitly asks to avoid. `spark-jobs` is intentionally a
separate Maven module / separate deployable, as specified.

**Dependency direction**: `catalog` never depends on `quality` directly. It defines a port
(`DatasetPublishGate`) that `quality` implements — this keeps the publish-time quality gate
pluggable without a hard compile-time dependency from catalog to quality internals.

## Tech stack

Java 21 · Spring Boot 3.3 · Spring Data JPA/Hibernate · PostgreSQL 16 · Flyway · Apache Kafka ·
Redis · Apache Spark 4.0 · Apache Iceberg 1.12 · MinIO · OpenLineage (ingested event format) ·
OpenTelemetry + Prometheus · Docker/Docker Compose · Maven · JUnit 5/Mockito/Testcontainers ·
GitHub Actions.

## Project structure

```
datamesh-platform/
├── pom.xml                       # reactor parent
├── docker-compose.yml            # postgres, kafka, minio, redis, jaeger, prometheus, catalog-service
├── monitoring/prometheus.yml
├── .github/workflows/ci.yml
├── catalog-service/              # Spring Boot modular monolith
│   ├── pom.xml
│   └── src/main/java/com/datamesh/
│       ├── catalog/     # dataset registry, search, lifecycle, publishing
│       ├── schema/      # schema versions + compatibility checker
│       ├── lineage/     # DAG edges, cycle detection, OpenLineage ingestion
│       ├── pipeline/    # pipeline run tracking (OpenLineage-driven)
│       ├── quality/     # rules, validation engine, publish gate
│       ├── events/      # transactional outbox, Kafka topics, idempotent consumer
│       └── common/      # exceptions, paging DTOs, Redis cache config
└── spark-jobs/                   # standalone Spark batch application
    └── src/main/java/com/datamesh/spark/
        ├── TransactionAggregationJob.java
        ├── config/SparkSessionFactory.java   # Iceberg + MinIO (S3A) wiring
        └── transform/                        # clean / transform / aggregate
```

## Running locally

Prerequisites: Docker + Docker Compose, Java 21, Maven. (If your JDK 21 isn't the default
`JAVA_HOME`, export it before running Maven commands below.)

```bash
# 1. Build everything (compiles, runs all unit tests)
mvn -q package

# 2. Start the full stack: Postgres, Kafka, MinIO, Redis, Jaeger, Prometheus, catalog-service
docker compose up --build

# Services:
#   catalog-service  http://localhost:8080        (Swagger UI: /swagger-ui.html)
#   Postgres         localhost:5432
#   Kafka            localhost:9094 (host), kafka:9092 (in-network)
#   MinIO            http://localhost:9000  (console: http://localhost:9001, minioadmin/minioadmin)
#   Redis            localhost:6379
#   Jaeger UI        http://localhost:16686
#   Prometheus       http://localhost:9090
```

Flyway migrations run automatically on startup. `minio-init` auto-creates the `datamesh` bucket
used as the Iceberg warehouse root.

### Running the Spark job

The job is a separate deployable; run it after `docker compose up` has MinIO available:

```bash
cd spark-jobs
mvn -q package
MINIO_ENDPOINT=http://localhost:9000 \
MINIO_ACCESS_KEY=minioadmin \
MINIO_SECRET_KEY=minioadmin \
ICEBERG_WAREHOUSE=s3a://datamesh/warehouse \
java --add-opens=java.base/java.lang=ALL-UNNAMED \
     --add-opens=java.base/java.lang.invoke=ALL-UNNAMED \
     --add-opens=java.base/java.lang.reflect=ALL-UNNAMED \
     --add-opens=java.base/java.io=ALL-UNNAMED \
     --add-opens=java.base/java.net=ALL-UNNAMED \
     --add-opens=java.base/java.nio=ALL-UNNAMED \
     --add-opens=java.base/java.util=ALL-UNNAMED \
     --add-opens=java.base/java.util.concurrent=ALL-UNNAMED \
     --add-opens=java.base/java.util.concurrent.atomic=ALL-UNNAMED \
     --add-opens=java.base/sun.nio.ch=ALL-UNNAMED \
     --add-opens=java.base/sun.nio.cs=ALL-UNNAMED \
     --add-opens=java.base/sun.security.action=ALL-UNNAMED \
     --add-opens=java.base/sun.util.calendar=ALL-UNNAMED \
     -Djdk.reflect.useDirectMethodHandle=false \
     -jar target/spark-jobs-0.1.0.jar src/main/resources/sample-data/transactions.csv local.analytics.customer_daily_spend
```

The `--add-opens` flags are required for Spark's Janino-generated code to run on Java 17+ (this
is a known Spark/JDK interaction, not specific to this project — see `pom.xml` for the same flags
wired into the test runner).

## Database schema

Normalized PostgreSQL tables (see `catalog-service/src/main/resources/db/migration`):

| Table | Purpose |
|---|---|
| `datasets` | name, namespace, description, storage location, lifecycle stage, publishing status |
| `dataset_owners` | per-dataset owners (individual/team, primary flag) |
| `dataset_tags` | free-form tags, unique per dataset |
| `dataset_versions` | schema versions (JSONB field list + compatibility mode) |
| `lineage_edges` | source→target dataset dependency DAG |
| `pipeline_runs` | OpenLineage-driven run state machine (STARTED→RUNNING→COMPLETED/FAILED/ABORTED) |
| `quality_rules` | NOT_NULL / UNIQUE / GREATER_THAN / DUPLICATE rules per dataset |
| `quality_results` | one row per rule per validation run |
| `metadata_events` | transactional outbox (also the durable event log) |
| `processed_events` | consumer-side idempotency ledger (`event_id` + `consumer_group`, unique) |

All tables use UUID primary keys, `created_at`/`updated_at`/`version` (optimistic locking) via a
shared `BaseEntity`, and foreign keys with `ON DELETE CASCADE` where a child row has no meaning
without its parent.

## Kafka topics

| Topic | Producer | Purpose |
|---|---|---|
| `datamesh.dataset-events` | catalog | create/update/delete/publish/unpublish/lifecycle change |
| `datamesh.schema-events` | schema | new schema version registered |
| `datamesh.lineage-events` | lineage | lineage edge created |
| `datamesh.pipeline-events` | pipeline | pipeline run state transitions |

Each has a matching `<topic>.DLT` dead-letter topic. Delivery path: business write + outbox row
commit atomically (transactional outbox) → `OutboxRelay` polls `PENDING` rows every 2s and
publishes, retrying up to 5 times before marking a row `FAILED` → `MetadataEventConsumer` consumes
all four topics, checks the `processed_events` idempotency ledger before acting, and tolerates
concurrent-insert races via the table's unique constraint. Consumer-side retries use
`DefaultErrorHandler` + `DeadLetterPublishingRecoverer` (3 retries, 1s backoff, then DLT).

## API examples / demo workflow

All endpoints are under `/api/v1`. Full OpenAPI docs at `/swagger-ui.html` once running.

```bash
BASE=http://localhost:8080/api/v1

# 1. Register a dataset
DATASET_ID=$(curl -s -X POST $BASE/datasets -H 'Content-Type: application/json' -d '{
  "name": "orders", "namespace": "commerce",
  "description": "Order transactions",
  "storageLocation": "s3a://datamesh/warehouse/analytics/customer_daily_spend",
  "owners": [{"ownerName": "Data Platform Team", "ownerEmail": "data-platform@datamesh.io", "ownerType": "TEAM", "primary": true}],
  "tags": ["pii", "finance"]
}' | jq -r .id)

# 2. Register a schema version (BACKWARD compatible by default)
curl -s -X POST $BASE/datasets/$DATASET_ID/schemas -H 'Content-Type: application/json' -d '{
  "schemaDefinition": {"fields": [
    {"name": "customer_id", "type": "STRING", "nullable": false},
    {"name": "total_amount", "type": "DOUBLE", "nullable": false}
  ]},
  "compatibilityMode": "BACKWARD"
}'

# 3. Move to ACTIVE, then try publishing (blocked: no quality rules satisfied yet is fine if none are mandatory,
#    but let's register a mandatory rule first to see the gate in action)
curl -s -X PATCH $BASE/datasets/$DATASET_ID/lifecycle -H 'Content-Type: application/json' -d '{"lifecycleStage": "ACTIVE"}'

curl -s -X POST $BASE/datasets/$DATASET_ID/quality/rules -H 'Content-Type: application/json' -d '{
  "ruleType": "NOT_NULL", "columnName": "customer_id", "mandatory": true
}'

# Publish now fails: the mandatory rule has never been evaluated
curl -s -X POST $BASE/datasets/$DATASET_ID/publish   # -> 422

# 4. Validate a batch of records against registered rules
curl -s -X POST $BASE/datasets/$DATASET_ID/quality/validate -H 'Content-Type: application/json' -d '{
  "records": [{"customer_id": "c1"}, {"customer_id": "c2"}]
}'

# Now publish succeeds
curl -s -X POST $BASE/datasets/$DATASET_ID/publish   # -> 200

# 5. Lineage: register an upstream raw dataset and link it
RAW_ID=$(curl -s -X POST $BASE/datasets -H 'Content-Type: application/json' -d '{
  "name": "raw_transactions", "namespace": "commerce",
  "owners": [{"ownerName": "Data Platform Team", "ownerEmail": "data-platform@datamesh.io", "ownerType": "TEAM", "primary": true}]
}' | jq -r .id)

curl -s -X POST $BASE/lineage/edges -H 'Content-Type: application/json' -d "{
  \"sourceDatasetId\": \"$RAW_ID\", \"targetDatasetId\": \"$DATASET_ID\", \"jobName\": \"transaction-aggregation-job\"
}"

curl -s "$BASE/datasets/$DATASET_ID/lineage/upstream?transitive=true"

# 6. Simulate the Spark job reporting an OpenLineage run event
curl -s -X POST $BASE/lineage/openlineage/events -H 'Content-Type: application/json' -d "{
  \"eventType\": \"COMPLETE\", \"eventTime\": \"2024-01-01T12:00:00Z\",
  \"run\": {\"runId\": \"$(uuidgen)\"}, \"job\": {\"namespace\": \"commerce\", \"name\": \"transaction-aggregation-job\"},
  \"inputs\": [{\"namespace\": \"commerce\", \"name\": \"raw_transactions\"}],
  \"outputs\": [{\"namespace\": \"commerce\", \"name\": \"orders\"}]
}"

curl -s "$BASE/pipeline-runs?jobNamespace=commerce&jobName=transaction-aggregation-job"
```

## Spark batch pipeline

`spark-jobs` reads `sample-data/transactions.csv` (31 synthetic rows, deliberately including
nulls, a negative amount, an invalid status, and a true duplicate `transaction_id` to exercise
every cleaning rule), then:

1. **Clean** (`TransactionCleaner`): drops rows with missing required fields, non-positive
   amounts, or invalid status; deduplicates by `transaction_id`.
2. **Transform** (`TransactionTransformer`): uppercases currency/status, parses the timestamp,
   derives `transaction_date`, casts `amount` to `decimal(18,2)`.
3. **Aggregate** (`TransactionAggregator`): daily per-customer, per-currency spend — counting only
   `COMPLETED` transactions, since pending/failed/refunded never resulted in realized spend.
4. **Write**: the result is written to an Iceberg table (`local.analytics.customer_daily_spend`)
   backed by MinIO via the S3A connector.

## Testing

- **Unit tests** (71 total, no external services required): business logic in every service,
  the schema compatibility checker (10 cases covering BACKWARD/FORWARD/FULL/NONE and type
  widening), lineage cycle detection, the outbox relay's retry/DLQ bookkeeping, the idempotent
  consumer, the quality check engine (all four rule types), and the Spark clean/transform/
  aggregate pipeline (run against a real local `SparkSession`, including an end-to-end smoke test
  over the actual shipped sample dataset).
- **Integration test** (`DatasetCatalogIntegrationTest`): full Spring context + a real PostgreSQL
  via Testcontainers, exercising the dataset lifecycle end-to-end over HTTP (register → publish
  gate rejection → lifecycle transition → publish → duplicate rejection → search → delete).

```bash
mvn test                                        # unit tests only is NOT the default —
mvn test -Dtest='!DatasetCatalogIntegrationTest'  # use this if Docker isn't available locally
mvn verify                                      # full suite including the Testcontainers test, needs Docker
```

## CI/CD

`.github/workflows/ci.yml` runs on every push/PR to `main`: sets up JDK 21, runs `mvn verify` for
both modules (GitHub-hosted runners have Docker available, so the Testcontainers integration test
executes for real there), verifies the `catalog-service` Docker image builds, and uploads surefire
reports as artifacts.

## Known limitations in this environment

This project was built and verified in a sandboxed dev environment whose local Docker runtime
(colima) is broken at the OS/toolchain level and cannot be repaired here, and whose disk is nearly
full. As a result, the following are implemented and unit-tested but **not** exercised live in
this environment — they're expected to work out of the box with a working Docker install (and are
exactly what CI verifies on every push):

- The Testcontainers-based `DatasetCatalogIntegrationTest` (real Postgres, full Spring context).
- The Kafka producer/consumer path end-to-end (unit-tested with mocks; topic creation and
  `@KafkaListener` wiring are standard Spring Kafka autoconfiguration).
- The Spark job's Iceberg/MinIO write (the clean/transform/aggregate logic is tested against a
  real local Spark session; only the final `writeTo(...).createOrReplace()` against a live MinIO
  warehouse is unverified here).
- Redis caching and the Jaeger/Prometheus wiring (standard Spring Boot autoconfiguration;
  `@Cacheable`/`@CacheEvict` annotations are verified compile-clean, actual cache hits need a
  running Redis).
