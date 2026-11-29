# FitG — Implementation Tasks

**How we work**
1. One branch per task, e.g. `git checkout -b be-04-food`.
2. Build **file by file**: Claude explains each file, you write it, say "done", Claude reviews it. Each file has a check command.
3. When the task's **Done when** checks pass, ask Claude to "review BE-04" for the whole branch.
4. Fix, merge to `master`, tick the box, move on.

**Schedule:** 10 working days × 6 hours, starting 2026-11-27. Hours in brackets are estimates at the file-by-file pace.

| Day | Tasks | Hours | End-of-day check |
|---|---|---|---|
| 1 | BE-02 finish · BE-03 | 5.5 | Register, log in and call `/api/me` in Swagger; clean 400/401/409 errors |
| 2 | BE-04 · BE-05 · BE-06 | 6 | The calorie and activity APIs work in Swagger |
| 3 | BE-11 food search · BE-12 exercise library | 5.5 | Search "paneer tikka" in Swagger; exercises listed |
| 4 | BE-13 strength workouts · OPS-01 CI | 5 | Save a full workout in one request; CI badge green |
| 5 | MO-01 app shell · MO-02 food log | 6 | Log a meal from the simulator |
| 6 | MO-07 food search UI · MO-03 Today screen | 5 | Search for a food and log it; Today shows calories in/out |
| 7 | MO-08 strength logging UI | 5 | Log a full gym session from the app |
| 8 | MO-04 dev build + HealthKit · BE-07 · MO-05 | 6.5 | Watch workouts appear in FitG |
| 9 | BE-08 Strava OAuth (+ token encryption) · BE-09 import | 6 | Strava connected; activities imported |
| 10 | MO-06 · OPS-02 deploy · DOC-01 · end-to-end demo | 6 | App works against the deployed backend |

Day 8 (first Expo dev build) carries the most risk. If it overruns, the deploy on day 10 moves to v1.1, not the integrations.

---

## Phase 0 — Setup

### [x] SETUP-01 · Tooling & first run
Docker Desktop, Postgres via `compose.yaml` (host port **5433**), backend on **8082**, Expo app in the simulator, git repo on GitHub.

---

## Phase 1 — Backend foundation

### [x] BE-01 · Initial schema with Flyway
`V1__users.sql`, `BaseEntity` (UUID id + `Instant` timestamps), `UserEntity`, `UserRepository`.

### [x] BE-02 · Auth: register / login / JWT
- [x] `JwtProperties` (record, validated) · `JwtConfig` (key, encoder, decoder, BCrypt) · `SecurityConfig` (resource server, permit rules)
- [x] DTOs: `RegisterRequest`, `LoginRequest`, `AuthResponse`
- [x] `JwtService` · `AuthService` · exceptions · `AuthController` · `MeController` (GET) · minimal `GlobalExceptionHandler`
- [x] MockMvc tests

**Done when:** register → login → `GET /api/me` with a Bearer token works, and returns 401 without one. Tests cover: register OK, duplicate email (any case) → 409, wrong password and unknown email → the same 401, invalid body → 400.
**Architect notes:** no custom JWT filter (the resource server does it). `sub` = user UUID.

### [x] BE-03 · Profile + error handling
- `PATCH /api/me` (displayName, dailyCalorieGoal, timezone validated by `@ValidTimeZone` against IANA region IDs, so fixed offsets like `+05:30` are rejected).
- `GlobalExceptionHandler` → `ProblemDetail` for 400 (with field errors), 404, 409.

**Done when:** an invalid body returns a 400 ProblemDetail listing the field errors; an invalid timezone is rejected.

---

## Phase 2 — Backend features

### [ ] BE-04 · Food entries CRUD
- `V2__food_entries.sql` **with the snapshot columns** from ARCHITECTURE §4 (`source`, `external_food_id`, `serving_desc`, `servings`), so BE-11 needs no extra migration.
- `GET /api/food-entries?date=` uses the **user's timezone** for the `[start, end)` UTC range.
- Other users' ids → 404, not 403.

**Done when:** tests for create/list/update/delete, plus a timezone test (23:30 local time is listed under the local date).

### [ ] BE-05 · Activities + manual entry + activity types
- `V3__activities.sql` (`activities` + `daily_metrics`, with `UNIQUE (user_id, source, external_id)`).
- `ActivityType` enum with the full list (ARCHITECTURE §4) and display names; `GET /api/activity-types`.
- `GET /api/activities?from&to`, `POST /api/activities` (source=MANUAL).

**Done when:** tests pass; the activity-types endpoint feeds a picker.

### [ ] BE-06 · Dashboard endpoint
- `GET /api/dashboard?date=` → caloriesIn, activeCaloriesOut, net, goal, steps, activities[].

**Done when:** a test with food plus activities on the same local day returns the right totals.

### [ ] BE-11 · Food database search (FatSecret)
- Sign up for the FatSecret Platform API (free basic tier; note the attribution requirement). Keys go in `.env`, never in code.
- `nutrition`: a `FoodCatalog` interface + `FoodSearchService` + `FoodSearchController` (`/api/foods/search`, `/api/foods/{externalId}`).
- `integration/fatsecret`: `FatSecretClient implements FoodCatalog`: OAuth2 client-credentials token (cached until expiry), `RestClient`, mapping to our DTOs.
- Caffeine cache on search (TTL 24h).

**Done when:** searching "paneer tikka" or "chicken biryani" in Swagger returns foods with servings; a repeated search doesn't call FatSecret again (check the log); a test with a mocked `FoodCatalog` covers the controller.
**Architect notes:** the provider is behind an interface; nothing outside `integration/fatsecret` imports FatSecret classes.

### [ ] BE-12 · Exercise library (wger import)
- `V4__exercises.sql`; `Exercise` entity; `GET /api/exercises?q=&category=`; `POST /api/exercises` (custom, owned by the user).
- `WgerImporter`: on startup, if the table has no global exercises, fetch the English exercises from the wger public API and insert them (idempotent by `external_id`). Map wger categories to ours.

**Done when:** after the first start the library has a few hundred exercises; a restart doesn't duplicate them; a search for "bench" finds bench press.

### [ ] BE-13 · Strength workouts
- `V5__workouts.sql` (`workout_sessions`, `workout_exercises`, `exercise_sets`, cascading deletes).
- `POST /api/workouts`: the whole session in one request and one transaction. Creates an `Activity(type=STRENGTH)` or links to `activityId` if given.
- `GET /api/workouts?from&to`, `GET/PUT/DELETE /api/workouts/{id}`.

**Done when:** saving a session with 3 exercises × 3 sets returns it fully; an invalid set (reps 0) rejects the **whole** request (nothing saved); deleting a session removes its sets.

---

## Phase 3 — Mobile app

### [ ] MO-01 · App shell: routing, API client, auth screens
- `npx expo install expo-router expo-secure-store @tanstack/react-query`; move to Expo Router (`src/app/`), delete `App.jsx`, set `main` to `expo-router/entry`.
- Routes: `(auth)/login`, `(auth)/register`, `(tabs)/index` (Today), `(tabs)/food`, `(tabs)/workouts`, `(tabs)/activity`, `(tabs)/settings`.
- `src/api/client.js`: injects the token, base URL from `EXPO_PUBLIC_API_URL` (`http://localhost:8082`), logs out on 401.
- Auth context with the token in SecureStore.

**Done when:** register in the app, kill it, reopen it, still logged in. Logout works.

### [ ] MO-02 · Food log screen
- Today's entries grouped by meal, total vs. goal, date switcher, manual "Add food" form, edit/delete.

**Done when:** you can log a day of real meals comfortably.

### [ ] MO-07 · Food search UI
- Search box (debounced 300 ms) → results → pick serving and quantity → preview totals → save.
- "Recent foods" list for one-tap re-logging; fall back to manual entry when nothing is found.
- Show the FatSecret attribution the terms require.

**Done when:** search for a dish, log 1.5 servings, and the totals are right.

### [ ] MO-03 · Today + Activity screens
- Today: calories in/out, steps, today's activities and workouts.
- Activity tab: history with source badges (Manual / Apple / Strava); add a manual activity with the type picker.

### [ ] MO-08 · Strength logging UI
- Start workout → add exercises (search the library, or create a custom one) → add sets quickly (reps × weight, "copy last set") → Finish → one `POST /api/workouts`.
- Keep the in-progress workout in local state, so a dropped connection doesn't lose sets.
- Workout history and detail screen.

**Done when:** you log a real gym session with 4+ exercises without frustration.

---

## Phase 4 — Apple Health

### [ ] MO-04 · Dev build + HealthKit permissions
- `npx expo install @kingstinct/react-native-healthkit expo-dev-client`; config plugin + usage descriptions in `app.json`; `npx expo run:ios`.
- Settings → "Connect Apple Health" requests read access to workouts, steps, active energy.

**Done when:** the permission sheet appears and `src/health/` can log the last 5 workouts.
**Architect notes:** iOS never says whether *read* access was denied, so the UI says "no data found", not "permission denied". Prepare beforehand: simulator runtime installed, Apple ID signed in to Xcode.

### [ ] BE-07 · HealthKit sync endpoint
- `POST /api/sync/healthkit` with `{ workouts: [...], dailyMetrics: [...] }`; upsert by `(user, APPLE_HEALTH, external_id)`; cap the batch at 500.

**Done when:** posting the same payload twice creates no duplicates (tested).

### [ ] MO-05 · HealthKit sync (MVP: last 7 days)
- `src/health/sync.js`: workouts + daily steps/active energy for the last 7 days → `POST /api/sync/healthkit`. Map HK workout types to our `ActivityType`.
- Trigger on app start, on foreground, and on pull-to-refresh.

**Done when:** a workout recorded on the Watch appears in FitG after reopening the app.

---

## Phase 5 — Strava

### [ ] BE-08 · Strava OAuth connect + token encryption
- Register an app at strava.com/settings/api.
- `V6__strava_connections.sql`; tokens encrypted with an AES-GCM `AttributeConverter` (key from `TOKEN_ENCRYPTION_KEY`).
- `GET /authorize-url` (signed `state`), `GET /callback` (public), `DELETE` (deauthorize); `StravaTokenService` refreshes tokens with under 5 minutes left.

**Done when:** connect works from the app (MO-06) and the tokens in the database are unreadable ciphertext.
**Architect notes:** tokens never go to the mobile app; check the granted `scope` in the callback.

### [ ] BE-09 · Strava import + "Sync now"
- Backfill the last 30 days after connecting (`@Async`, paged); `POST /api/integrations/strava/sync` imports since `last_synced_at`. Upsert `Activity(source=STRAVA)`.

**Done when:** your last 30 days of Strava activities appear; "Sync now" picks up a new one.

### [ ] MO-06 · Connect Strava in the app
- Settings: Connect (`WebBrowser.openAuthSessionAsync`), connected state, "Sync now", Disconnect.

---

## Phase 6 — Ship it

### [ ] OPS-01 · CI pipeline
- `.github/workflows/backend.yml`: on push and PR, set up JDK 21, run `./gradlew test` (Testcontainers works on GitHub's Ubuntu runners). Add the status badge to the README.

### [ ] OPS-02 · Deploy the backend
- Dockerfile (or `./gradlew bootBuildImage`), deploy to Render / Railway / Fly.io with managed Postgres; secrets as environment variables; Swagger off in the `prod` profile.

**Done when:** the app on your phone works against the deployed URL.

### [ ] DOC-01 · Interview-ready docs
- README: what it does, screenshots, architecture diagram, how to run, CI badge.
- `docs/adr/`: 4–6 short Architecture Decision Records (context → decision → consequences), e.g. stateless JWT via the resource server, HealthKit push model, food snapshots behind a port, hubs instead of per-brand integrations, package-by-feature, atomic workout saves.

---

## v1.1 backlog (after the 10 days)
- [ ] **BE-10** Strava webhooks (needs a public URL)
- [ ] HealthKit anchored sync (send only changes, handle deletions)
- [ ] Cross-source dedupe on the dashboard (Watch run also on Strava → show once)
- [ ] Barcode scanning via Open Food Facts
- [ ] Weekly trends charts; strength progress per exercise (estimated 1RM)
- [ ] Strava client integration tests (`MockRestServiceServer` / WireMock)
- [ ] EAS build to TestFlight
