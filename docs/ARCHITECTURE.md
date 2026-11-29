# FitG — Architecture

Personal fitness tracker: log calories (with a searchable food database), log strength workouts set by set, track activity, and import workouts from Apple Health and Strava.

## 1. System overview

```mermaid
flowchart LR
  subgraph iPhone
    HK[(Apple HealthKit)]
    App[FitG app<br/>Expo / React Native]
    HK -- read on device --> App
  end
  subgraph Backend[Spring Boot API]
    API[REST /api/**]
    DB[(PostgreSQL)]
    API --- DB
  end
  Strava[(Strava API)]
  Food[(Food database API<br/>FatSecret)]
  Wger[(wger exercise DB)]

  App -- "JWT · REST" --> API
  App -- "HealthKit batch sync<br/>POST /api/sync/healthkit" --> API
  API -- "OAuth token exchange<br/>+ activity fetch" --> Strava
  API -- "food search (cached)" --> Food
  Wger -. "one-time import<br/>exercise library" .-> DB
```

### Wearables: Apple Health and Strava act as hubs
FitG does **not** integrate with each tracker brand directly. Apple Watch writes to Apple Health. Garmin, Fitbit (through third-party sync apps), Whoop, Oura, Polar, Wahoo and others sync into Apple Health and/or Strava. Reading those two hubs covers almost every device, with no per-brand integration work and no partner-program approvals (Garmin's, for example, requires business approval).

### The two integrations work differently. This matters.

| | Apple Health | Strava |
|---|---|---|
| Where data lives | **Only on the iPhone.** No server/web API exists. | Strava's cloud, REST API |
| Who talks to it | The **mobile app** (native HealthKit module) | The **backend** |
| Auth | iOS permission prompt | OAuth 2.0 (authorization code) |
| How new data arrives | App queries HealthKit on launch / foreground and pushes the last 7 days to the backend (MVP); anchored deltas in v1.1 | Backfill on connect + a **"Sync now"** button (MVP); Strava **webhooks** in v1.1 |
| Consequence | Needs an Expo **dev build** (not Expo Go), real device for real data | OAuth callback needs a URL Strava can redirect to; webhooks (v1.1) need a **public URL** (cloudflared / ngrok in dev) |

## 2. Tech stack

| Layer | Choice | Why |
|---|---|---|
| Mobile | Expo SDK 58, React Native, JavaScript (JSX), Expo Router | React skills, HealthKit via config plugin, no manual Xcode project |
| HealthKit | `@kingstinct/react-native-healthkit` | Maintained, typed, supports anchored queries, Expo config plugin |
| Mobile data fetching | TanStack Query | Caching, refetch on focus, mutation states — avoids hand-written loading logic |
| Token storage | `expo-secure-store` | Keychain — never AsyncStorage for tokens |
| Backend | Spring Boot 4.2, Java 21, Gradle (Kotlin DSL) | Compiles with `--release 21` on any JDK 21+ |
| Auth | Spring Security **OAuth2 Resource Server** with our own HS256 JWTs | Built-in JWT validation; no hand-rolled filters |
| DB | PostgreSQL 17 + Flyway | Flyway owns schema, `ddl-auto=validate` |
| HTTP to external APIs | Spring `RestClient` | Simple, synchronous; enough for one user |
| Food database | **FatSecret Platform API** (free basic tier, attribution required), called **only from the backend** | Broad international and multi-cuisine coverage. The API key never ships in the app |
| Food search cache | Spring Cache + Caffeine (in-memory, TTL 24h) | Popular searches repeat; protects the API quota |
| Exercise library | **wger** (open-source exercise DB), imported once into our `exercises` table | No runtime dependency; we own the data and can add custom exercises |
| API docs | springdoc-openapi 3 (Swagger UI) | Try every endpoint with a JWT via Authorize |
| Local infra | `backend/compose.yaml` auto-started by `spring-boot-docker-compose` | `./gradlew bootRun` brings up Postgres (host port 5433) |
| Tests | JUnit 5, Testcontainers (Postgres), MockMvc | Real DB in tests, no H2 surprises |
| CI | GitHub Actions: `./gradlew test` on every push | Green badge in the README; catches regressions |

## 3. Backend structure (package-by-feature)

```
com.fitg
├── config/                  SecurityConfig, JwtConfig, CorsConfig, RestClient beans
├── common/                  GlobalExceptionHandler (ProblemDetail), BaseEntity, Clock bean
├── auth/                    AuthController, AuthService, JwtService  (register/login)
├── user/                    UserEntity, UserRepository, MeController
├── nutrition/               FoodEntry, MealType, FoodEntryService, FoodEntryController,
│                            FoodSearchService, FoodSearchController  (search goes through a FoodCatalog port)
├── activity/                Activity, ActivityType, ActivitySource, DailyMetric, ActivityService, ActivityController
├── training/                Exercise, WorkoutSession, WorkoutExercise, ExerciseSet,
│                            ExerciseService, WorkoutService, controllers  (strength logging)
├── dashboard/               DashboardService, DashboardController (read-only aggregation)
└── integration/
    ├── fatsecret/           FatSecretClient implements FoodCatalog (OAuth2 client-credentials, mapping)
    ├── wger/                WgerImporter (one-time exercise library import)
    ├── healthkit/           HealthKitSyncController, HealthKitSyncService, DTOs
    └── strava/              StravaOAuthController, StravaClient, StravaTokenService,
                             StravaImportService, StravaConnection
```
Inside each feature, the code may be split into `controller/ service/ repository/ model/ dto/` sub-packages.

**Rules per feature:** `Controller → Service → Repository`. Controllers take/return **DTOs (Java records)**, never entities. Services own transactions (`@Transactional`). Integration packages map external DTOs → our domain types; the rest of the app never knows FatSecret, wger or Strava exist.

**Ports for external providers.** `nutrition` defines a small `FoodCatalog` interface (`search`, `getById`), and `integration/fatsecret` implements it. Switching to Edamam or USDA later means writing one new class, with no change to the nutrition code.

## 4. Data model

```
users
  id              uuid pk
  email           varchar unique not null
  password_hash   varchar not null
  display_name    varchar
  daily_calorie_goal int
  timezone        varchar not null default 'UTC'     -- "today" is user-local!
  created_at, updated_at

food_entries
  id, user_id fk
  eaten_at        timestamptz not null
  meal_type       varchar  (BREAKFAST|LUNCH|DINNER|SNACK)
  source          varchar not null  (MANUAL|FATSECRET)
  external_food_id varchar null          -- provider's food id, to re-open the food
  name            varchar not null       -- snapshot
  serving_desc    varchar null           -- snapshot, e.g. "1 cup (240 g)"
  servings        numeric(6,2) not null default 1
  calories        int not null check (>= 0)          -- snapshot TOTAL for this entry
  protein_g, carbs_g, fat_g   numeric(6,1) null      -- snapshot totals
  created_at, updated_at

activities
  id, user_id fk
  source          varchar  (MANUAL|APPLE_HEALTH|STRAVA)
  external_id     varchar null           -- HK workout UUID / Strava activity id
  type            varchar  (RUN|WALK|HIKE|RIDE|SWIM|ROWING|ELLIPTICAL|STRENGTH|HIIT|YOGA|SPORTS|OTHER)
  name            varchar
  started_at      timestamptz not null
  duration_sec    int
  distance_m      numeric
  active_calories int
  avg_heart_rate  int
  created_at, updated_at
  UNIQUE (user_id, source, external_id)  -- idempotent upserts

daily_metrics                            -- HealthKit day totals (steps, active energy)
  user_id fk, date date, source varchar
  steps int, active_calories int
  PK (user_id, date, source)

strava_connections
  user_id pk/fk
  athlete_id      bigint unique          -- webhooks identify the user by athlete id
  access_token    varchar (encrypted)
  refresh_token   varchar (encrypted)
  expires_at      timestamptz
  scope           varchar
  last_synced_at  timestamptz

exercises                                -- strength exercise library
  id
  user_id         fk null                -- null = global (imported from wger), set = user's custom exercise
  external_id     varchar null unique    -- wger id
  name            varchar not null
  category        varchar                -- CHEST|BACK|LEGS|SHOULDERS|ARMS|CORE|CARDIO|OTHER
  equipment       varchar null           -- BARBELL|DUMBBELL|MACHINE|BODYWEIGHT|...

workout_sessions                         -- one strength workout
  id, user_id fk
  activity_id     fk null unique         -- the Activity row it belongs to (manual, or an imported Watch workout)
  started_at      timestamptz not null
  notes           varchar null

workout_exercises
  id, session_id fk (on delete cascade), exercise_id fk
  position        int not null           -- order in the session

exercise_sets
  id, workout_exercise_id fk (on delete cascade)
  set_number      int not null
  reps            int not null check (> 0)
  weight_kg       numeric(6,2) null      -- null = bodyweight
  rpe             numeric(3,1) null      -- perceived effort, 1-10
  is_warmup       boolean not null default false
```

## 5. API (v1)

| Method | Path | Notes |
|---|---|---|
| POST | `/api/auth/register` | → `{token}` |
| POST | `/api/auth/login` | → `{token}` |
| GET/PATCH | `/api/me` | profile, calorie goal, timezone |
| GET | `/api/food-entries?date=YYYY-MM-DD` | user-local date |
| POST/PUT/DELETE | `/api/food-entries[/{id}]` | manual entry, or from a search result |
| GET | `/api/foods/search?q=&page=` | proxied to the food database, cached → `[{externalId, name, brand, servings[]}]` |
| GET | `/api/foods/{externalId}` | full serving and nutrition detail |
| GET | `/api/activities?from=&to=` | all sources merged |
| POST | `/api/activities` | manual activity |
| GET | `/api/activity-types` | catalog for pickers (our enum + display names) |
| GET | `/api/exercises?q=&category=` | global library + the user's custom exercises |
| POST | `/api/exercises` | create a custom exercise |
| GET | `/api/workouts?from=&to=` | strength sessions with exercises and sets |
| POST | `/api/workouts` | save a **whole session in one request** (exercises + sets); creates or links the Activity |
| GET/PUT/DELETE | `/api/workouts/{id}` | |
| GET | `/api/dashboard?date=` | `{caloriesIn, activeCaloriesOut, net, goal, steps, activities[]}` |
| POST | `/api/sync/healthkit` | batch `{workouts[], dailyMetrics[]}` — idempotent |
| GET | `/api/integrations/strava/authorize-url` | returns Strava URL with signed `state` |
| GET | `/api/integrations/strava/callback` | **public**; exchanges code, redirects to `fitg://strava?status=ok` |
| DELETE | `/api/integrations/strava` | deauthorize + delete tokens |
| POST | `/api/integrations/strava/sync` | "Sync now": import activities since `last_synced_at` |
| GET | `/api/webhooks/strava` | **v1.1** · **public**; subscription verification (`hub.challenge`) |
| POST | `/api/webhooks/strava` | **v1.1** · **public**; must answer 200 in < 2 s → process async |

Errors: RFC 7807 `ProblemDetail` everywhere.

## 6. Key flows

### Food search and logging
1. The user types "paneer tikka". The app debounces input (300 ms) and calls `GET /api/foods/search?q=paneer%20tikka`.
2. The backend checks the Caffeine cache. On a miss, `FatSecretClient` gets or reuses an OAuth2 client-credentials token, calls the API, and maps the result to our `FoodSearchResult` DTO.
3. The user picks a food, a serving and a quantity. The app computes the totals for the preview.
4. `POST /api/food-entries` with `source=FATSECRET, externalFoodId, name, servingDesc, servings, calories, macros`. **The backend stores a snapshot.** Past logs never change if the provider's data changes or the provider is swapped out.
5. When the API is down or the food isn't found, the user enters it manually (`source=MANUAL`).

### Strength workout logging
1. The app builds the whole session locally: pick exercises from `/api/exercises`, add sets (reps × weight). Nothing is sent per set, so it works with a flaky gym connection.
2. On "Finish": `POST /api/workouts` with the full tree, in **one transaction**.
3. The backend creates an `Activity(type=STRENGTH, source=MANUAL)` for the dashboard, or links the session to an existing Apple Watch strength workout when `activityId` is given (log sets against a Watch workout).

### Strava connect (mobile + stateless backend)
1. App calls `GET /api/integrations/strava/authorize-url` (authenticated).
2. Backend builds the Strava URL; `state` = short-lived signed JWT containing the user id. **This is what links the callback to the user and prevents CSRF.**
3. App opens it with `expo-web-browser` `openAuthSessionAsync(url, "fitg://strava")`.
4. Strava redirects to backend `/callback?code&state` → backend verifies `state`, exchanges code, stores tokens, kicks off a backfill (last 30 days), redirects to `fitg://strava?status=ok`.
5. Browser session closes; app refetches.

### Strava webhook (v1.1)
`POST /api/webhooks/strava` → find connection by `owner_id` (athlete id) → return 200 immediately → `@Async` fetch activity with a fresh token (refresh if `expires_at` < now + 5 min) → upsert `Activity(source=STRAVA, external_id=<id>)`. Handle `aspect_type=delete` and athlete deauthorization (`updates.authorized=false`).

### HealthKit sync
**MVP:** on app start / foreground / pull-to-refresh, query workouts and daily totals for the last 7 days → `POST /api/sync/healthkit`. The backend upsert is idempotent, so resending is safe.

**v1.1 (anchored):** App stores a HealthKit **anchor** per data type (secure store). On app foreground: anchored query → new/deleted workouts since anchor → `POST /api/sync/healthkit` → on 2xx save new anchor. Daily steps/active energy: query last 7 days of statistics and upsert (cheap, self-healing).

## 7. Decisions & known trade-offs

- **Duplicates across sources.** An Apple Watch run synced to Strava appears in *both*. MVP: when merging for the dashboard, treat a STRAVA and an APPLE_HEALTH activity as the same if same type and start times within 2 min. Prefer Strava (richer metadata). Store both rows; dedupe at read time — reversible.
- **"Today" is the user's timezone.** Store `timestamptz` (UTC), convert using `users.timezone` at query time. Biggest source of subtle bugs in fitness apps.
- **Active calories only** for "calories out" (not BMR). Keeps the number honest; BMR can be added later.
- **Token encryption.** Strava tokens encrypted at rest with a JPA `AttributeConverter` (AES-GCM, key from env). Cheap to do now, painful to retrofit.
- **iOS only for HealthKit.** Android (Health Connect) is out of scope; the app still works on Android minus that feature.
- **Strava API limits:** new apps start in single-athlete mode with rate limits (200 req/15 min, 2000/day). That's fine for personal use; never poll in a loop.
- **Food data is snapshotted, not referenced.** A food entry stores its own name, serving and totals. History stays correct if the provider changes its data, removes a food, or is replaced.
- **External food API sits behind the backend.** It keeps the API key secret, allows caching and quota control, and lets the provider be swapped (the `FoodCatalog` port).
- **No food database covers every regional or home-cooked dish.** Manual entry is always available; "recent foods" quick-add reduces retyping.
- **Exercise library is imported, not called live.** wger data is loaded once into our `exercises` table: no runtime dependency, fast search, and custom exercises fit the same table.
- **A strength session is saved atomically.** One request carries the full session, so there are no half-saved workouts and the app works offline until "Finish".
- **MVP scope cuts:** no Strava webhooks (a manual "Sync now" button instead), HealthKit resends the last 7 days without anchors (the upsert is idempotent), no cross-source dedupe on the dashboard. All three are listed as v1.1 tasks.
