# Interview Prep: Java Backend (Senior, 12 years)

At 12 years, interviewers expect more than "can code an endpoint". They look for **design judgement, depth in Java/Spring, data and concurrency knowledge, and ownership stories**. This sheet lists what is usually asked, ranked by priority.

**How to use it:**
- Tick `[x]` only when you can **explain the item aloud for 2 minutes without notes**, with an example.
- **P1** is asked almost everywhere, so do these first. **P2** comes up often. **P3** is a differentiator; do it if time allows.
- 🟢 **FitG** means the project already gives you a real example. Use it in your answer: "In my project, I…".
- Write down anything you can't explain under **Gaps** at the bottom. That list becomes your study list.

---

## 1. Core Java

### P1
- [ ] `equals`/`hashCode` contract, and what breaks in a `HashMap` if you get it wrong
- [ ] `HashMap` internals: buckets, hashing, collisions, treeification (Java 8+), load factor and resize
- [ ] `ArrayList` vs `LinkedList`, `HashMap` vs `TreeMap` vs `LinkedHashMap`, and the `ConcurrentHashMap` idea
- [ ] Immutability: why `String` is immutable, how to write an immutable class 🟢 FitG (records)
- [ ] Exceptions: checked vs unchecked, custom exceptions, try-with-resources 🟢 FitG (domain exceptions)
- [ ] Java 8+: lambdas, functional interfaces, streams (`map`/`filter`/`collect`/`groupingBy`), `Optional` done right 🟢 FitG
- [ ] Records, sealed classes, pattern matching for `instanceof` and `switch` (Java 17–21) 🟢 FitG (records, `instanceof` pattern)
- [ ] `String` vs `StringBuilder`; the string pool

### P2
- [ ] Generics: wildcards, `? extends` vs `? super` (PECS), type erasure
- [ ] `Comparable` vs `Comparator`
- [ ] Annotations and reflection basics 🟢 FitG (`@ValidTimeZone`)
- [ ] `java.time`: `Instant` vs `LocalDateTime` vs `ZonedDateTime`, time zones and DST 🟢 FitG (strong story)

## 2. Concurrency (often the weakest area, and asked a lot at senior level)

### P1
- [ ] Thread vs Runnable vs Callable; `ExecutorService` and thread pools (types, sizing)
- [ ] `synchronized`, `volatile`, and the happens-before idea
- [ ] Race condition, deadlock (the 4 conditions), and how to avoid each 🟢 FitG (check-then-insert race)
- [ ] `CompletableFuture`: `supplyAsync`, `thenApply`/`thenCompose`/`thenCombine`, `allOf`, exception handling
- [ ] `ConcurrentHashMap`, `AtomicInteger`, `CountDownLatch`, `ReentrantLock` (when to use which)

### P2
- [ ] **Virtual threads (Java 21)**: what they solve, when not to use them (pinning, CPU-bound work). Hot topic in 2026.
- [ ] Producer-consumer with a `BlockingQueue`
- [ ] Thread safety of Spring singleton beans

## 3. JVM

### P2
- [ ] Memory areas: heap vs stack vs metaspace
- [ ] GC basics: generations; G1 vs ZGC at a high level
- [ ] `OutOfMemoryError` vs `StackOverflowError`, and how you'd diagnose a memory leak (heap dump, tools)
- [ ] Class loading at a high level

## 4. Spring Boot / Spring

### P1
- [ ] IoC and DI; constructor vs field injection 🟢 FitG
- [ ] Bean scopes and lifecycle; `@Component` vs `@Bean` 🟢 FitG (`TimeConfig`)
- [ ] How auto-configuration works (starters, conditional beans)
- [ ] `@Transactional`: propagation, rollback rules (checked exceptions!), **self-invocation doesn't work** (proxy), `readOnly` 🟢 FitG (`readOnly` trap)
- [ ] REST controllers, validation, global exception handling 🟢 FitG (ProblemDetail, field errors)
- [ ] Profiles and externalised config (`application.yml`, env vars, secrets) 🟢 FitG (`.env`)
- [ ] Spring Security: filter chain, authentication vs authorization, JWT flow 🟢 FitG (strong story)

### P2
- [ ] AOP and proxies (JDK vs CGLIB), and why `@Transactional` and `@Async` need them
- [ ] Actuator, health checks, metrics
- [ ] `@Async`, `@Scheduled`
- [ ] Caching with `@Cacheable` (and invalidation problems) 🟢 FitG later (BE-11 food search cache)

## 5. JPA / Hibernate and databases

### P1
- [ ] Entity lifecycle (transient, managed, detached); dirty checking 🟢 FitG
- [ ] **The N+1 problem** and fixes (fetch join, `@EntityGraph`, batch size) 🟢 FitG (why `UUID userId`, not `@ManyToOne`)
- [ ] Lazy vs eager loading, `LazyInitializationException`
- [ ] Indexes: B-tree, composite index column order, when an index isn't used 🟢 FitG (`(user_id, eaten_at)`)
- [ ] SQL: joins, `GROUP BY`/`HAVING`, window functions (`ROW_NUMBER`, `RANK`), subqueries. Expect to write one live.
- [ ] ACID; isolation levels and their anomalies (dirty read, non-repeatable read, phantom)
- [ ] Optimistic (`@Version`) vs pessimistic locking

### P2
- [ ] Schema migrations (Flyway) 🟢 FitG
- [ ] Normalisation vs deliberate denormalisation 🟢 FitG (snapshot columns)
- [ ] Pagination: offset vs keyset
- [ ] SQL vs NoSQL: when to use which
- [ ] Connection pooling (HikariCP)

## 6. API design

### P1
- [ ] REST: resources, HTTP methods, **idempotency** (PUT/DELETE vs POST), status codes 🟢 FitG (201/204/400/401/404/409)
- [ ] PUT vs PATCH 🟢 FitG
- [ ] Versioning, pagination, filtering 🟢 FitG (`?date=`, `?from=&to=`)
- [ ] Error format (RFC 9457 ProblemDetail) 🟢 FitG

### P2
- [ ] Idempotency keys for POST (payments), retries 🟢 FitG later (Strava upsert with a `UNIQUE` constraint)
- [ ] Rate limiting (token bucket)
- [ ] REST vs gRPC vs GraphQL, one line each

## 7. Microservices and distributed systems (expected at 12 years)

### P1
- [ ] Monolith vs microservices: the trade-offs, and when **not** to split 🟢 FitG (modular monolith, by design)
- [ ] Service-to-service communication: sync (REST) vs async (messaging)
- [ ] **Kafka basics**: topics, partitions, consumer groups, offsets, ordering, at-least-once delivery
- [ ] Resilience: timeouts, retries with backoff, circuit breaker (Resilience4j), bulkhead
- [ ] Distributed transactions: why 2PC is avoided; **the Saga pattern**; the outbox pattern

### P2
- [ ] API gateway, service discovery
- [ ] Observability: logs, metrics, traces (correlation ids)
- [ ] CAP theorem in practical terms; eventual consistency
- [ ] Caching layers (Redis): cache-aside, TTL, stampede

## 8. System design (one round is almost certain)

### P1: be able to design 3–4 of these end to end
- [ ] URL shortener
- [ ] Rate limiter
- [ ] Notification service
- [ ] A design based on your own project: "Design FitG for 10 million users" 🟢 FitG (you know the domain: feeds, imports, webhooks)
- [ ] A framework to follow: requirements → estimates → API → data model → high-level design → bottlenecks → trade-offs

### P2
- [ ] Low-level design (LLD): parking lot, splitwise, an elevator. Focus on classes, SOLID and design patterns.
- [ ] Design patterns you can explain with your own example: Strategy, Factory, Builder, Singleton, Adapter, Observer 🟢 FitG (`FoodCatalog` port = Adapter/Strategy)
- [ ] SOLID with real examples

## 9. DevOps basics

### P1
- [ ] Docker: image vs container, Dockerfile, multi-stage builds 🟢 FitG (Postgres in Docker; OPS-02)
- [ ] CI/CD pipeline: what runs where and why 🟢 FitG (OPS-01)
- [ ] Git: rebase vs merge, resolving conflicts 🟢 FitG

### P2
- [ ] Kubernetes basics: pod, deployment, service, config/secrets
- [ ] Cloud basics (AWS or Azure): compute, storage, a managed database

## 10. Testing (your advantage: 6 years. Use it.)

### P1
- [ ] The test pyramid: unit vs integration vs end-to-end, and what each costs 🟢 FitG
- [ ] JUnit 5 and Mockito: `@Mock`, `@InjectMocks`, `verify`, argument captors
- [ ] Spring tests: `@SpringBootTest` vs `@WebMvcTest` vs `@DataJpaTest` 🟢 FitG
- [ ] Testcontainers: why a real database beats H2 🟢 FitG
- [ ] Test design: Arrange-Act-Assert, isolation, false positives, controls 🟢 FitG (strong story)

## 11. DSA (coding round)

### P1: patterns, not problem counts
- [ ] Arrays/strings: two pointers, sliding window, prefix sums
- [ ] HashMap counting/grouping problems
- [ ] Stack/queue (monotonic stack), linked list basics
- [ ] Trees: BFS/DFS, BST validation, lowest common ancestor
- [ ] Binary search (including "on the answer")
- [ ] Heap: top-K, merge K sorted lists
- [ ] Graphs: BFS/DFS, topological sort
- [ ] Basic DP: 1D/2D (climbing stairs, coin change, LCS)
- [ ] Always talk about time and space complexity

**Practice:** 1–2 medium problems a day, timed at 30 minutes, **explaining aloud**. You did DSA during the break, so this is about keeping it warm, not learning from scratch.

## 12. Behavioural and story (don't skip it: it decides senior offers)

### P1
- [ ] **A 2-minute "tell me about yourself"**: testing → development → what you build now. Practise it aloud until it's smooth.
- [ ] **The career break, in 2–3 calm, confident sentences.** Suggested shape: *"After a demanding few years, I took a planned break to reset and sharpen my skills. I used it to strengthen DSA and to build a full-stack project with Spring Boot 4, JWT security, Testcontainers and CI; I'm happy to walk you through it."* Don't apologise and don't over-explain. Then move on to the project.
- [ ] **A FitG walkthrough in 5 minutes**: the architecture, then 3 decisions and their trade-offs, then one bug you found and how.
- [ ] **4–5 STAR stories from your 5 years of development**: a production incident, a disagreement, a performance fix, mentoring or helping a teammate, a tough deadline
- [ ] **"Why should we hire you?"**: you build *and* you know how to prove it works (testing depth plus development)
- [ ] Questions to ask them (team, on-call, how decisions are made)

## 13. Logistics

- [ ] Resume: 1–2 pages; recent development work first; FitG with a GitHub link and the live URL
- [ ] GitHub: a clean README, a CI badge, ADRs, readable commit history 🟢 FitG (DOC-01)
- [ ] LinkedIn: headline "Java Backend Engineer | Spring Boot | …", Open to Work on
- [ ] **Apply every day from now**: about 5–10 targeted applications plus 1–2 referral asks
- [ ] Interview tracker: company, stage, date, next step

---

## Gaps (write down anything you can't explain yet)
| Topic | Section | Plan to cover by |
|---|---|---|
|  |  |  |

## Suggested daily split while FitG is in progress
| Block | Time |
|---|---|
| FitG build | about 4 h |
| One P1 topic from this sheet, explained aloud | 45 min |
| A DSA problem, timed | 30–45 min |
| Applications and referrals | 30–45 min |
