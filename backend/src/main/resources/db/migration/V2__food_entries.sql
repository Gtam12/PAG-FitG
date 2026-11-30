

CREATE TABLE food_entries(
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id uuid NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    eaten_at timestamptz NOT NULL,
    meal_type varchar(20) NOT NULL CHECK (meal_type in ('BREAKFAST', 'LUNCH', 'DINNER', 'SNACK')),
    source	varchar(20) NOT NULL DEFAULT 'MANUAL' CHECK (source IN ('MANUAL','FATSECRET')),
    external_food_id varchar(64) null,
    name varchar(200) NOT NULL	,
    serving_desc varchar(100) null	,
    servings numeric(6,2) NOT NULL DEFAULT 1 CHECK (servings > 0),
    calories int NOT NULL CHECK (calories >= 0)	,
    protein_g numeric(6,1) null CHECK (protein_g >= 0),
    carbs_g numeric(6,1) null CHECK (carbs_g >= 0),
    fat_g numeric(6,1) null CHECK (fat_g >= 0),
    created_at timestamptz NOT NULL DEFAULT now(),
    updated_at timestamptz NOT NULL DEFAULT now()
);