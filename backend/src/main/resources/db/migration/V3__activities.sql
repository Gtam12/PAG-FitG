CREATE TABLE activities (
  id              uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  user_id         uuid NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  source          varchar(20) NOT NULL CHECK (source IN ('MANUAL','APPLE_HEALTH','STRAVA')),
  external_id     varchar(64) NULL,
  type            varchar(20) NOT NULL CHECK (type IN ('RUN','WALK','HIKE','RIDE','SWIM','ROWING','ELLIPTICAL','STRENGTH','HIIT','YOGA','SPORTS','OTHER')),
  name            varchar(200) NOT NULL,
  started_at      timestamptz NOT NULL,
  duration_sec    int NOT NULL CHECK (duration_sec > 0),
  distance_m      numeric(9,1) NULL CHECK (distance_m >= 0),
  active_calories int NULL CHECK (active_calories >= 0),
  avg_heart_rate  int NULL CHECK (avg_heart_rate BETWEEN 20 AND 250),
  created_at      timestamptz NOT NULL DEFAULT now(),
  updated_at      timestamptz NOT NULL DEFAULT now(),
  CONSTRAINT uq_activities_user_source_external UNIQUE (user_id, source, external_id)
);
CREATE INDEX ix_activities_user_started ON activities (user_id, started_at);

CREATE TABLE daily_metrics (
  user_id         uuid NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  date            date NOT NULL,
  source          varchar(20) NOT NULL CHECK (source IN ('APPLE_HEALTH')),
  steps           int NULL CHECK (steps >= 0),
  active_calories int NULL CHECK (active_calories >= 0),
  PRIMARY KEY (user_id, date, source)
);