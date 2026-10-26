# RCMClaim

Spring Boot microservices that receive healthcare claims from Kafka, validate and
persist them, and periodically assemble ANSI X12 837 (5010) files for a clearinghouse
pickup folder.

## Architecture

```mermaid
flowchart LR
    subgraph Kafka
        T1[rcm.claims.inbound]
        T1DLQ[rcm.claims.inbound.dlq]
        T2[rcm.claims.ready]
        T3[rcm.claims.837.generated]
    end

    Producer[Upstream claim producer] -->|Claim JSON| T1

    T1 --> Intake[claim-intake-service]
    Intake -->|validation failed| T1DLQ
    Intake -->|REJECTED| IntakeDB[(intake schema\nPostgreSQL)]
    Intake -->|READY_FOR_837| IntakeDB
    Intake -->|claim ready, full payload| T2

    T2 --> Edi[edi837-service]
    Edi -->|local copy| EdiDB[(edi schema\nPostgreSQL)]
    Edi -->|scheduled batch| X12Files[/D:\X12\outbound\ClearingHouse1/]
    Edi -->|file generated| T3

    Gateway[api-gateway] -->|/api/claims/**| Intake
    Gateway -->|/api/edi/**| Edi
    Gateway -.service discovery.-> Eureka[discovery-server]
    Intake -.register.-> Eureka
    Edi -.register.-> Eureka
    Intake -.fetch config.-> Config[config-server]
    Edi -.fetch config.-> Config
    Gateway -.fetch config.-> Config
```

| Service | Purpose | Port |
|---|---|---|
| `rcm-discovery-server` | Eureka service registry | 8761 |
| `rcm-config-server` | Spring Cloud Config (native profile, serves `config-repo/`) | 8888 |
| `rcm-api-gateway` | Routes `/api/claims/**` and `/api/edi/**` | 9080 |
| `rcm-claim-intake-service` | Kafka consumer, validation, persistence, REST API | 9081 |
| `rcm-edi837-service` | 837 batch builder, scheduler, REST API | 9082 |

Ports were chosen to avoid colliding with the common `8080`/`8081`/`8082`/`5432`/`9092`
defaults other local projects often use.

## Design decisions the original spec asked to be called out

- **How edi837-service gets READY_FOR_837 claims**: it consumes the full claim payload
  embedded in the `rcm.claims.ready` Kafka event (see `ClaimReadyEvent` in `rcm-common`)
  and keeps its own local copy in the `edi` schema, rather than calling
  claim-intake-service's REST API. This keeps the two services decoupled — edi837-service
  can keep generating files from what it already has even if claim-intake-service is
  down — at the cost of each claim being stored twice.
- **X12 writer**: hand-written (`rcm-edi837-service/.../x12`), not the StAEDI library.
  Keeps the dependency footprint small and gives full control over the HL hierarchy and
  per-claim-type differences (ABK/ABF vs BK/BF, SV1 vs SV2); StAEDI would be the better
  choice if strict implementation-guide-level validation becomes a requirement.
- **Usage indicator (ISA15, P/T)**: resolved per clearinghouse from configuration
  (`edi837.clearinghouses.<id>.usage-indicator`), not per claim — the claim contract has
  no test/production flag of its own.
- **OtherPayer (COB) shape**: `rcm-common`'s `OtherPayer` record (`sequence`, `name`,
  `payerId`, `claimFilingIndicator`, `address`, `paidAmount`) is a provisional shape; the
  original contract only showed `"otherPayers": []`. Revisit before relying on it for
  real coordination-of-benefits claims.
- **`claim-status-service`**: not built. It was marked optional in the original spec and
  wasn't in the agreed build order.

## Repository layout

```
rcmclaim/
├── rcm-common/                  Shared Claim DTOs, Kafka event contracts, X12 constants
├── rcm-claim-intake-service/    Kafka consumer -> validate -> persist -> publish
├── rcm-edi837-service/          837 batch builder, scheduler, retry/reconciliation/archive jobs
├── rcm-config-server/           Spring Cloud Config (config-repo/ is the source of truth)
├── rcm-discovery-server/        Eureka
├── rcm-api-gateway/             Spring Cloud Gateway
├── samples/                     Sample claim JSON payloads
├── scripts/                     publish-samples.sh / .ps1
└── docker-compose.yml
```

## Running locally

### Prerequisites

- JDK 21, Maven 3.9+ (or use the Maven wrapper once added)
- Docker Desktop (for the full-stack option, and for Testcontainers-based integration
  tests)

### Option A — one service at a time, no Docker

Each service's `local` Spring profile is self-contained: H2 in PostgreSQL-compatibility
mode for the database, Eureka registration disabled, and (for `edi837-service`) a
relative `./data/local/x12-outbound/ClearingHouse1` output path instead of `D:\X12`.
Kafka still needs to be reachable at `localhost:9092` for the Kafka consumer/producer
beans to connect (the app starts fine without it, but the claim intake/ready flow won't
actually move until Kafka is up) — point it elsewhere with
`--spring.kafka.bootstrap-servers=...` if needed.

```bash
mvn -pl rcm-claim-intake-service -am package -DskipTests
java -jar rcm-claim-intake-service/target/rcm-claim-intake-service.jar --spring.profiles.active=local

mvn -pl rcm-edi837-service -am package -DskipTests
java -jar rcm-edi837-service/target/rcm-edi837-service.jar --spring.profiles.active=local
```

Each service exposes `/actuator/health`, `/actuator/prometheus`, and (where added)
`/swagger-ui.html`.

### Option B — full stack via Docker Compose

```bash
docker compose up -d --build
```

This starts Postgres, a single-node KRaft Kafka broker, Kafka UI, Config Server, Eureka,
both backend services, and the gateway, all on the `rcm-*` ports listed above, plus:

| Infra | Host port |
|---|---|
| PostgreSQL | 55432 |
| Kafka (external listener) | 19094 |
| Kafka UI | 9095 |

By default the 837 output/archive folders are bind-mounted from `./data/x12` under the
repo. To use the real `D:\X12` tree the original spec describes, set `X12_HOST_PATH`
before starting the stack:

```powershell
$env:X12_HOST_PATH = "D:/X12"
docker compose up -d --build
```

Publish the two sample claims once the stack is healthy:

```bash
./scripts/publish-samples.sh        # or scripts\publish-samples.ps1 on Windows
```

Then:

```bash
curl http://localhost:9080/api/claims
curl -X POST http://localhost:9080/api/edi/837/run   # trigger the batch immediately
curl http://localhost:9080/api/claims/CLM-2026-000123
```

### Running on Windows as a service

For a non-Docker Windows deployment, wrap each jar with
[WinSW](https://github.com/winsw/winsw):

1. Download `WinSW-x64.exe`, rename it to e.g. `rcm-claim-intake-service.exe`, and place
   it next to the jar.
2. Add `rcm-claim-intake-service.xml`:
   ```xml
   <service>
     <id>rcm-claim-intake-service</id>
     <name>RCMClaim Claim Intake Service</name>
     <executable>java</executable>
     <arguments>-jar rcm-claim-intake-service.jar --spring.profiles.active=prod</arguments>
     <log mode="roll-by-size"/>
   </service>
   ```
3. `rcm-claim-intake-service.exe install` then `rcm-claim-intake-service.exe start`.

Repeat per service. Point `prod` profile's environment variables (`DB_URL`,
`KAFKA_BOOTSTRAP_SERVERS`, etc. — see below) at your real infrastructure, since `prod`
assumes a reachable Config Server/Eureka/Postgres/Kafka rather than the `local`
profile's embedded H2.

## Configuration reference

All runtime configuration is layered, highest precedence first:

1. Command line / environment variables passed to the process
2. Spring Cloud Config Server (`rcm-config-server`, serving `config-repo/`) — only
   consulted under `dev`/`prod` profiles, via `spring.config.import`
3. The service's own bundled `application.yml` profile block — acts as a static
   fallback if the Config Server is unreachable

| Property | Meaning | Default |
|---|---|---|
| `rcm.kafka.topics.inbound` | Inbound claim topic | `rcm.claims.inbound` |
| `rcm.kafka.topics.inbound-dlq` | DLQ for invalid/malformed claims | `rcm.claims.inbound.dlq` |
| `rcm.kafka.topics.ready` | Published once a claim is `READY_FOR_837` | `rcm.claims.ready` |
| `rcm.kafka.topics.generated` | Published once an 837 file is written | `rcm.claims.837.generated` |
| `edi837.scheduler.enabled` | On/off switch for the batch scheduler | `true` |
| `edi837.scheduler.cron` | Batch cron (see below) | `0 */15 * * * *` |
| `edi837.batch-max-claims` | Max claims pulled per scheduler run | `500` |
| `edi837.max-claims-per-st` | Max claims per ST/SE transaction set before chunking | `5000` |
| `edi837.archive-retention-days` | Files older than this are archived | `30` (dev) / `90` (prod) |
| `edi837.max-retry-attempts` | Max automatic retries for `GENERATION_FAILED` claims | `3` |
| `edi837.clearinghouses.<id>.output-path` | Where that clearinghouse's `.x12` files are written | — |
| `edi837.clearinghouses.<id>.archive-path` | Where they're archived to | — |
| `edi837.clearinghouses.<id>.usage-indicator` | ISA15: `P` or `T` | `P` |
| `edi837.clearinghouses.<id>.isa-sender-qualifier` / `isa-receiver-qualifier` | ISA05/ISA07 | `ZZ` |
| `edi837.clearinghouses.<id>.element-delimiter` / `component-delimiter` / `repetition-separator` / `segment-terminator` | X12 delimiters | `*` `:` `^` `~` |

**Before using this in a real submission**, confirm with the actual clearinghouse's 837
companion guide: the batch cadence, the ISA/GS sender and receiver IDs and qualifiers,
and any file-size or claims-per-file limits — clearinghouses frequently set their own.

### Scheduler cron settings

- `Edi837BatchScheduler` (the main batch): default `0 */15 * * * *` (every 15 minutes).
  `config-repo/rcm-edi837-service-prod.yml` shows an alternative: `0 0 6,12,18 * * MON-FRI`
  (three fixed runs on weekdays).
- `FailedClaimRetryJob`: `0 0 * * * *` (hourly)
- `OutboundReconciliationJob`: `0 30 * * * *` (hourly, offset from the retry job)
- `OutboundArchiveJob`: `0 0 2 * * *` (daily at 02:00)

All four are guarded by ShedLock (`edi837.shedlock` table, Postgres-backed), so only one
running instance executes a given job at a time.

## Sample message and sample 837 output

`samples/claim-professional.json` and `samples/claim-institutional.json` match the Kafka
message contract in `rcm-common`'s `ClaimMessage`. `scripts/publish-samples.sh` /
`.ps1` publish both to `rcm.claims.inbound` through the Kafka broker running in
docker-compose.

A representative generated 837P (dates and control numbers normalized out, since those
are different on every real run) is checked in as a golden-file test fixture:
`rcm-edi837-service/src/test/resources/golden/837p-professional.x12`. The same directory
has the 837I and subscriber-not-patient variants.

## Testing

```bash
mvn test                 # unit tests, all modules
mvn test -DskipITs       # same, but skip the Testcontainers-based integration tests
mvn verify               # unit + integration tests (needs Docker, and real memory headroom --
                          # see note below)
```

`*IntegrationTest.java` classes use Testcontainers (Kafka + PostgreSQL) to verify the
Kafka-consumer-driven flows end-to-end. They were written and believed correct but could
not be run to completion in the environment this project was built in, because that
machine was already running several unrelated Docker containers from other projects and
had under 1GB of free RAM at the time — starting two more containers per test class was
too risky. Run `mvn verify` on a machine with more headroom to confirm them.

Everything else — the X12 builder, formatting, control-number concurrency, ShedLock
concurrency, claim validation, and grouping logic — is covered by ordinary unit tests
that ran and passed during development, along with one full manual smoke test of the
whole stack (Config Server → Eureka → both services → Gateway) that caught and led to
fixing three real bugs (see commit history: the `-parameters` compiler flag, a
transaction-ordering issue where a Kafka publish failure could roll back an
already-validated claim's save, and an invalid NPI in the sample claim JSON).

## API reference

Each service exposes OpenAPI/Swagger UI at `/swagger-ui.html` (via springdoc).

- `claim-intake-service`:
  - `POST /api/claims` — manual submission (same validation/persistence path as the
    Kafka consumer)
  - `GET /api/claims/{claimId}` — latest version of a claim
  - `GET /api/claims?status=READY_FOR_837` — list by status
- `edi837-service`:
  - `POST /api/edi/837/run` — trigger the batch immediately (bypasses the cron schedule)

Both are reachable directly on their own ports, or through the gateway at
`http://localhost:9080/api/claims/**` and `http://localhost:9080/api/edi/**`.
