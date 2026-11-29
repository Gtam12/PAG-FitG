# FitG: Concepts Learned

One entry per concept, in the order we met it. Read the night before an interview, then explain each one aloud **without looking**.

---

## Day 1 · 2026-11-27 (BE-02, BE-03)

### Java records
`record AuthResponse(String token, Instant expiresAt)` generates private final fields, a constructor, accessors (`token()`, not `getToken()`), `equals`, `hashCode` and `toString`. Immutable, so they suit DTOs. **Not for JPA entities**, which need a no-arg constructor and mutable state for dirty checking.
→ `auth/dto/*`, `user/dto/UserResponse` (static factory `from(entity)`)

### DTO vs. entity
The entity is storage and the DTO is the API contract. Returning the entity would leak `passwordHash` and tie the JSON to the table layout. Record component names become the JSON keys.
→ `user/dto/UserResponse`

### Stateless JWT via the OAuth2 Resource Server
The resource server's filter reads the `Authorization: Bearer` header, the `JwtDecoder` checks the signature and expiry, and the result goes into the `SecurityContext`. No custom filter, and no session table: the token *is* the session. Trade-off: it can't be revoked before expiry without adding state (a denylist, or short tokens plus refresh tokens).
→ `config/SecurityConfig`, `config/JwtConfig`

### HS256 vs. RS256
HS256 uses one shared secret to sign and verify, so whoever can verify can also forge. That's fine when the issuer and the verifier are the same app. RS256 has a private key that signs and a public key that verifies (JWKS), which Auth0 and microservices need. To move to Auth0, delete `JwtService` and set `issuer-uri`; nothing else changes.
→ `auth/service/JwtService`

### `sub` = user UUID, never the email
Ids are stable and meaningless outside the system; emails change and are personal data.

### Injecting `Clock` instead of calling `Instant.now()`
This makes time controllable in tests (a frozen clock lets you assert `expiresAt` exactly).
→ `config/TimeConfig`, `JwtService`

### `@AuthenticationPrincipal Jwt`
Spring injects the already-verified token from the `SecurityContext`. It isn't a request parameter, so springdoc hides it from Swagger. Clients send the header.
→ `user/controller/MeController`

### IDOR (Insecure Direct Object Reference)
The user id comes **only from the token**, never from the URL or body. That's why it's `/api/me` and not `/api/users/{id}`. Every feature queries `WHERE user_id = <sub>`.

### User enumeration and timing-safe login
Unknown email and wrong password return the **same** 401. On an unknown email, BCrypt still runs against a dummy hash, so both paths take about 90 ms; otherwise response time leaks which emails exist. Register's 409 is an accepted trade-off, mitigated with rate limiting.
→ `AuthService.login`

### Check-then-insert race
`existsBy…` gives a friendly error in the common case; the DB unique index guarantees correctness in the rare race. Use `saveAndFlush` so the violation is thrown *inside* the `try` and becomes a 409, not a 500 at commit time.
→ `AuthService.register`

### `Locale.ROOT` in `toLowerCase`
On a Turkish-locale JVM, `"I".toLowerCase()` is `"ı"`. Use `Locale.ROOT` for anything that isn't user-facing text.

### Business exceptions without HTTP knowledge
Services throw domain exceptions (`EmailAlreadyUsedException`), and one `@RestControllerAdvice` maps them to statuses. Error mapping lives in one place and services stay reusable. Never put personal data in exception messages, because they end up in logs.
→ `auth/exception/*`, `common/web/GlobalExceptionHandler`

### ProblemDetail (RFC 9457)
A standard error body (`type`, `title`, `status`, `detail`, `instance`), sent as `application/problem+json`. Enabled with `spring.mvc.problemdetails.enabled`. Every error has the same shape, so the client parses errors in one place.

### Constructor vs. field injection
`private final` + `@RequiredArgsConstructor` gives immutability, Spring-free unit tests (`new Service(mock)`) and fail-fast startup. Lombok only generates parameters for **final** fields; a missing `final` means a null field and an NPE at runtime.
→ the `UserService` bug

### Integration tests with Testcontainers
A real, disposable Postgres in Docker, with the real Flyway migrations. Pin the image (`postgres:17`) for dev/prod parity. It catches wiring bugs that mocks can't (missing `@Valid`, YAML location, filter config).
→ `TestcontainersConfiguration`, `AuthControllerTest`

### Test design: isolation, Arrange-Act-Assert, false positives
Each test creates its own data (`uniqueEmail()`) and never relies on database state. Assert the Arrange step too. A test that would also pass with the bug present is worse than none, so break the code on purpose once to prove the test catches it.
→ `AuthControllerTest`

### PATCH semantics
PUT replaces the whole resource; PATCH changes only the fields sent. Here null means "unchanged", so a field can't be cleared. The full solution is JSON Merge Patch (RFC 7396), which tells absent apart from null.
→ `user/dto/UpdateProfileRequest`

### Custom Bean Validation constraint
`@Constraint(validatedBy = X.class)` turns an annotation into a rule. `@Retention(RUNTIME)` is required. `@Valid` → Hibernate Validator finds the annotation by reflection → `isValid()` → violations → `MethodArgumentNotValidException` → 400. Null counts as valid by convention, so constraints compose. Validators are cached, so keep them stateless.
→ `common/validation/ValidTimeZone`, `TimeZoneValidator`

### Timezone vs. offset
`+05:30` is an offset, not a timezone, and ignores daylight saving. Accept only IANA region IDs (`Europe/Berlin`), which carry DST rules.
→ `TimeZoneValidator`

### Records are values; mutate the entity
Records have no setters. To update: read fields from the request record → call setters on the **entity** → build a **new** response record with `UserResponse.from(entity)`. All mutation happens in one place (the service, on the managed entity). For a "modified copy" of a record, write a `withX(...)` method that returns a new instance.
→ `UserService.updateMe`

### JPA dirty checking
Inside `@Transactional`, a loaded entity is *managed*. At commit Hibernate compares it to a snapshot and issues an `UPDATE` with the changed columns, so no `save()` is needed. Without the transaction, the entity is detached and setter changes are lost. **`readOnly = true` also disables it**: Hibernate skips the flush, so the response (built from the in-memory object) looks right but nothing is saved. Test writes with "PATCH, then GET".
→ `UserService.updateMe`
