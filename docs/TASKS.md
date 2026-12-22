# FitG — Implementation Tasks (Production-Lab Track)

**Goal:** a FitG you can run like production on your laptop, then break, observe and fix. Each task gives you a real system to talk about in senior and principal interviews.

**How we work**
1. One branch per task, e.g. `git checkout -b lab-01-observability`.
2. Build **file by file**: Claude explains each file, you write it and say "done", Claude reviews it. You write every test: Claude gives each one as a `// TODO(you)` description (setup, assertions, control, why it matters).
3. When the task's **Done when** checks pass, ask Claude to "review LAB-01" for the whole branch. Fix, merge to `master`, tick the box.
4. **Every task ends with three things:**
   - a **story seed** in `docs/STORIES.md`: the problem, the decision and trade-offs, the numbers, and "map this to: a time at Sagent when…";
   - any **measured numbers** in `docs/PERF.md`;
   - a **test in the Interview Playground** on what you just built.
5. **Drills:** Claude breaks something in the lab without saying what. You diagnose it from Grafana alone, fix it, and write the post-mortem in `docs/drills/`.

**The lab** (`lab/compose.yaml`, all local in Docker Desktop):

| Container | Role | Arrives in |
|---|---|---|
| `postgres` | The database (seeded with millions of rows in SQL-01) | already running |
| `fitg-backend` | The app, built from a Dockerfile | LAB-01 |
| `grafana/otel-lgtm` | APM in one container: Grafana, Tempo (traces), Prometheus (metrics), Loki (logs) | LAB-01 |
| `k6` | Load generator | LOAD-01 |
| `wiremock` | Fake FatSecret and Strava APIs: no real keys, and they can be made slow or broken on demand | RES-01 |
| `toxiproxy` | Injects latency, timeouts and dropped connections between services | RES-01 |
| `redis` | Cache | CACHE-01 |
| `kafka` (KRaft, single node) | Events | EVT-01 |
| `fitg-insights` | Second service: consumes events, computes streaks and trends | EVT-01 |

---

## Done so far

### [x] SETUP-01 · Tooling & first run
### [x] BE-01 · Initial schema with Flyway
### [x] BE-02 · Auth: register / login / JWT
### [x] BE-03 · Profile + error handling
### [x] BE-04 · Food entries CRUD (timezone-aware daily listing)

---

## Phase A — Finish the core API

### [ ] BE-05 · Activities + manual entry + activity types  ← **in progress**
- `V3__activities.sql` (`activities` + `daily_metrics`, with `UNIQUE (user_id, source, external_id)`).
- `ActivityType` enum with display names; `GET /api/activity-types`.
- `GET /api/activities?from&to` (max 92 days, `to` inclusive), `POST /api/activities` (source=MANUAL, set by the server).

**Done when:** tests pass: create → 201 with MANUAL; blank name defaults to the type's display name; missing duration → 400; invalid range → 400 (with a 92-day control); only my activities; no token → 401; the types catalog.

### [ ] BE-06 · Dashboard endpoint
- `GET /api/dashboard?date=` → caloriesIn, activeCaloriesOut, net, goal, activities[] for the user's local day.
- One SQL query with aggregates over both tables, not two round trips plus Java sums. Explain the choice.

**Done when:** a test with food and activities on the same local day (and one just outside it) returns the right totals.

---

## Phase B — Make it observable

### [ ] LAB-01 · Containerise + OpenTelemetry + Grafana
- `backend/Dockerfile`: a multi-stage build (JDK to build, JRE to run), layered jar, non-root user, `JAVA_TOOL_OPTIONS` for memory.
- `lab/compose.yaml`: `postgres`, `fitg-backend`, `grafana/otel-lgtm` (Grafana on `:3000`, OTLP on `:4317`/`:4318`).
- Tracing and metrics over OTLP: Spring Boot 4's OpenTelemetry support (we confirm the exact starter when building). Add `datasource-micrometer` so **every SQL statement is a span**.
- Logs: structured JSON (Boot's `logging.structured.format.console`), with `traceId`/`spanId` on every line, shipped to Loki.
- Actuator: `health` (liveness and readiness), `prometheus`; expose only what's needed.
- A Grafana dashboard: request rate, error rate, p50/p95/p99 per endpoint (RED), JVM heap, GC pauses, Hikari pool usage (active, idle, pending).

**Done when:** a Swagger request shows up in Tempo as one trace containing the HTTP span and its SQL spans; you jump from a log line to its trace and back; the dashboard shows p95 per endpoint.
**Interview value:** the three pillars, sampling, cardinality (why `userId` must never be a metric label), RED vs USE.

### [ ] OPS-01 · CI pipeline
- `.github/workflows/backend.yml`: JDK 21, `./gradlew test` (Testcontainers works on GitHub's runners), build the Docker image. Status badge in the README.

---

## Phase C — Real SQL on real volume

### [ ] SQL-01 · Seed 10 million rows and learn the planner
- `lab/seed/seed.sql`: 20k users, about 10M `food_entries` and 2M `activities` over 2 years, with `generate_series` and realistic skew (a few heavy users, most light).
- Run `EXPLAIN (ANALYZE, BUFFERS)` on the BE-04, BE-05 and BE-06 queries. Record the plans and timings in `docs/PERF.md`.
- Experiments: drop and re-add `(user_id, eaten_at)`; a function on the column (`date(eaten_at)`); a stale-statistics case (`ANALYZE`); a covering index (`INCLUDE`); a partial index.

**Done when:** PERF.md has before-and-after numbers for at least 3 experiments, each with the reason in one line.

### [ ] SQL-02 · Insights queries
- `GET /api/insights/streak`: current and longest logging streak in the user's time zone (**gaps-and-islands** with window functions).
- `GET /api/insights/trends?weeks=12`: weekly calories in and out, plus a **7-day moving average** (`AVG() OVER (ROWS BETWEEN 6 PRECEDING AND CURRENT ROW)`).
- `GET /api/activities/history?cursor=`: **keyset pagination**; compare it with `OFFSET 500000` on the seeded data.
- Native queries live in the repository; tests use Testcontainers with small, hand-made data, where the expected answer is obvious.

**Done when:** tests pass; PERF.md shows keyset vs offset timings on the 10M-row data.

### [ ] LOAD-01 · Load test with k6
- `lab/k6/dashboard.js`: log in, then read the dashboard and food list for random users; ramp to N virtual users.
- Find the knee: the load at which p99 stops being flat. Record p95/p99 and throughput in PERF.md, and the Hikari and CPU graphs alongside.

**Done when:** PERF.md has a baseline you can quote: "p95 X ms at Y req/s on Z rows".

### [ ] DRILL-01 · Incident drills, round 1 (Claude breaks it, you fix it)
- 1: Slow after a deploy (a missing index, or a query regression).
- 2: Connection-pool exhaustion under load.
- 3: An N+1 query, found from a trace.

**Done when:** each drill has a post-mortem in `docs/drills/`: timeline, detection, root cause, fix, prevention, the numbers.

---

## Phase D — Resilience against the outside world

### [ ] RES-01 · External APIs behind WireMock + Resilience4j
- BE-11's `FoodCatalog` port, with a `FatSecretClient` that uses `RestClient` and points at **WireMock** in the lab (real FatSecret keys are optional).
- **Toxiproxy** sits between the backend and WireMock.
- Resilience4j: explicit connect and read **timeouts**; **retry** with exponential backoff plus jitter (idempotent calls only); a **circuit breaker** with a fallback; a **bulkhead** so a slow provider can't take every thread.
- Metrics for breaker state and retries on the dashboard.

**Done when:** with 5 s of latency injected by Toxiproxy, food search fails fast with a clear 503, the rest of the API keeps its p95, and the breaker shows OPEN then HALF_OPEN in Grafana.

### [ ] CACHE-01 · Redis cache-aside for food search
- Redis in the lab; cache-aside with a TTL; key design; what happens on a cache stampede, and one mitigation (a lock, or early refresh).

**Done when:** PERF.md shows p95 with and without the cache under k6; the stampede scenario is demonstrated and fixed.

### [ ] DRILL-02 · Incident drills, round 2
- 4: A downstream hangs (a timeout was removed).
- 5: A retry storm (retries without backoff on a struggling dependency).
- 6: A memory leak or GC pressure, diagnosed with a heap dump.

---

## Phase E — Events, a second service, distributed traces

### [ ] RFC-01 · Write the design first
- `docs/rfc/001-insights-events.md`: problem, goals and non-goals, options (synchronous calls vs events; dual write vs outbox vs CDC), decision, failure modes, rollout and rollback, what we'll measure.

**Done when:** Claude reviews it as a principal reviewer would, and you defend it.

### [ ] EVT-01 · Kafka + transactional outbox + `fitg-insights`
- Backend: writing an activity or food entry also inserts an `outbox` row **in the same transaction**. A relay publishes the pending rows to Kafka (`FOR UPDATE SKIP LOCKED`, batched).
- `fitg-insights`: a second Spring Boot app with its own schema. It consumes `ActivityRecorded`/`FoodLogged` and keeps per-user daily stats and streaks up to date.
- Idempotent consumer (a `processed_events` table); partition key = `userId` so each user's events stay in order; a dead-letter topic for poison messages.
- Trace context travels in the Kafka headers, so **one trace spans backend → Kafka → insights**.

**Done when:** one trace in Tempo crosses both services; replaying a topic doesn't double-count; a poison message lands in the DLT while the others keep flowing; killing `fitg-insights` for a minute loses nothing.

### [ ] CONC-01 · Concurrent, idempotent import
- A Strava-like import from WireMock: pages fetched in parallel on **virtual threads**, with a `Semaphore` limiting concurrency towards the downstream and the database pool.
- Upsert with `INSERT … ON CONFLICT (user_id, source, external_id)`; `@Version` for edits that race with imports.

**Done when:** two concurrent "sync now" calls for the same user create no duplicates (a test with a latch that starts both at the same moment); PERF.md compares virtual threads with a fixed pool.

### [ ] DRILL-03 · Incident drills, round 3
- 7: Consumer lag builds up. 8: A duplicate event. 9: The outbox relay stops. 10: An event schema change breaks the consumer.

---

## Phase F — Run it like a principal would

### [ ] SLO-01 · SLOs and alerting
- 2–3 SLOs (for example, dashboard availability 99.5%, p95 < 300 ms), an error budget, and multi-window burn-rate alerts in Grafana.
- `docs/runbooks/`: one runbook per alert.

### [ ] DOC-01 · Interview-ready docs
- README: what it is, an architecture diagram, how to run the lab, the CI badge, headline PERF numbers.
- `docs/adr/`: 6–8 ADRs (stateless JWT via the resource server; package-by-feature; outbox over dual write; Kafka partitioning by user; cache-aside with a TTL; virtual threads; WireMock-first integrations).
- `docs/STORIES.md`: complete, with every seed mapped to a Sagent situation.

---

## Later (only if time allows)
- [ ] BE-12 exercise library (wger import), BE-13 strength workouts (one atomic save)
- [ ] Real Strava OAuth with encrypted tokens (BE-08/09), webhooks
- [ ] Deploy to a cloud host (Render, Railway or Fly.io)
- [ ] Mobile app (MO-01…MO-08) and Apple Health (MO-04, BE-07, MO-05)
