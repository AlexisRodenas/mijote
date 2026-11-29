-- Users and their preferences -------------------------------------------------

create table app_user (
    id            bigint generated always as identity primary key,
    email         varchar(254) not null unique,
    password_hash varchar(255) not null,
    display_name  varchar(80)  not null,
    role          varchar(20)  not null default 'USER',
    created_at    timestamptz  not null default now()
);

-- Ingredients ------------------------------------------------------------------

create table ingredient (
    id              bigint generated always as identity primary key,
    name            varchar(80)  not null unique,
    aisle           varchar(20)  not null,
    category        varchar(20)  not null,
    dimension       varchar(10)  not null,  -- MASS, VOLUME or COUNT: unit used to compare quantities
    grams_per_piece numeric(10, 2),          -- to convert pieces <-> grams (1 onion = 110 g)
    grams_per_ml    numeric(10, 3),          -- to convert millilitres <-> grams (density)
    staple          boolean      not null default false  -- salt, pepper, oil: never on the shopping list
);

create table ingredient_allergen (
    ingredient_id bigint      not null references ingredient (id) on delete cascade,
    allergen      varchar(20) not null,
    primary key (ingredient_id, allergen)
);

create table user_preferences (
    user_id           bigint      primary key references app_user (id) on delete cascade,
    household_size    int         not null default 2 check (household_size between 1 and 12),
    diet              varchar(20) not null default 'OMNIVORE',
    max_total_minutes int         check (max_total_minutes > 0),
    prefer_stock      boolean     not null default true,
    meals_per_week    int         not null default 7 check (meals_per_week between 1 and 14)
);

create table user_excluded_ingredient (
    user_id       bigint not null references user_preferences (user_id) on delete cascade,
    ingredient_id bigint not null references ingredient (id) on delete cascade,
    primary key (user_id, ingredient_id)
);

create table user_allergen (
    user_id  bigint      not null references user_preferences (user_id) on delete cascade,
    allergen varchar(20) not null,
    primary key (user_id, allergen)
);

-- Recipes ----------------------------------------------------------------------

create table recipe (
    id           bigint generated always as identity primary key,
    author_id    bigint        references app_user (id) on delete set null,  -- null: recipe from the Mijote team
    title        varchar(120)  not null,
    description  varchar(1000),
    servings     int           not null check (servings between 1 and 20),
    prep_minutes int           not null default 0 check (prep_minutes >= 0),
    cook_minutes int           not null default 0 check (cook_minutes >= 0),
    difficulty   varchar(10)   not null default 'EASY',
    cost         varchar(10)   not null default 'CHEAP',
    visibility   varchar(10)   not null default 'PUBLIC',
    created_at   timestamptz   not null default now(),
    updated_at   timestamptz   not null default now()
);

create index recipe_title_idx on recipe (lower(title));

create table recipe_ingredient (
    id            bigint generated always as identity primary key,
    recipe_id     bigint         not null references recipe (id) on delete cascade,
    ingredient_id bigint         not null references ingredient (id),
    quantity      numeric(10, 2) not null check (quantity > 0),
    unit          varchar(10)    not null,
    optional      boolean        not null default false,
    position      int            not null
);

create index recipe_ingredient_recipe_idx on recipe_ingredient (recipe_id);

create table recipe_step (
    recipe_id bigint        not null references recipe (id) on delete cascade,
    position  int           not null,
    text      varchar(2000) not null,
    primary key (recipe_id, position)
);

create table recipe_tag (
    recipe_id bigint      not null references recipe (id) on delete cascade,
    tag       varchar(40) not null,
    primary key (recipe_id, tag)
);

create table recipe_rating (
    recipe_id  bigint      not null references recipe (id) on delete cascade,
    user_id    bigint      not null references app_user (id) on delete cascade,
    stars      smallint    not null check (stars between 1 and 5),
    comment    varchar(1000),
    created_at timestamptz not null default now(),
    primary key (recipe_id, user_id)
);

-- Pantry -------------------------------------------------------------------------

create table pantry_item (
    id            bigint generated always as identity primary key,
    user_id       bigint         not null references app_user (id) on delete cascade,
    ingredient_id bigint         not null references ingredient (id),
    quantity      numeric(10, 2) not null check (quantity >= 0),
    unit          varchar(10)    not null,
    expires_on    date,
    updated_at    timestamptz    not null default now(),
    unique (user_id, ingredient_id)
);

-- Weekly plans and shopping lists ---------------------------------------------------

create table meal_plan (
    id           bigint generated always as identity primary key,
    user_id      bigint      not null references app_user (id) on delete cascade,
    week_start   date        not null,
    prefer_stock boolean     not null,
    created_at   timestamptz not null default now(),
    unique (user_id, week_start)
);

create table planned_meal (
    id        bigint generated always as identity primary key,
    plan_id   bigint      not null references meal_plan (id) on delete cascade,
    day       date        not null,
    slot      varchar(10) not null,
    recipe_id bigint      not null references recipe (id),
    servings  int         not null check (servings > 0),
    unique (plan_id, day, slot)
);

create table shopping_item (
    id            bigint generated always as identity primary key,
    plan_id       bigint         not null references meal_plan (id) on delete cascade,
    ingredient_id bigint         not null references ingredient (id),
    quantity      numeric(10, 2) not null check (quantity > 0),
    unit          varchar(10)    not null,
    checked       boolean        not null default false,
    unique (plan_id, ingredient_id)
);
