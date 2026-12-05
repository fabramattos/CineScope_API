-- ============================================================================
-- CineScope API - Initial Relational Schema (PostgreSQL)
-- Tables: streaming_platforms, categories, movies, series,
--         movie_categories, series_categories,
--         streaming_movies, streaming_series, catalog_sync_runs
-- ============================================================================

CREATE TABLE streaming_platforms (
    id                 SMALLINT     PRIMARY KEY,
    code               VARCHAR(32)  NOT NULL UNIQUE,
    name               VARCHAR(80)  NOT NULL,
    tmdb_provider_ids  VARCHAR(64)  NOT NULL,
    monetization_model VARCHAR(24)  NOT NULL CHECK (monetization_model IN ('flatrate', 'free', 'ads')),
    active             BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at         TIMESTAMP WITH TIME ZONE  NOT NULL DEFAULT NOW()
);

CREATE TABLE categories (
    id                  SMALLINT    PRIMARY KEY,
    code                VARCHAR(32) NOT NULL UNIQUE,
    name_pt             VARCHAR(64) NOT NULL,
    tmdb_movie_genre_id INTEGER     NULL,
    tmdb_tv_genre_id    INTEGER     NULL,
    supports_movies     BOOLEAN     NOT NULL,
    supports_series     BOOLEAN     NOT NULL
);

CREATE TABLE movies (
    tmdb_id        BIGINT           PRIMARY KEY,
    title_pt       VARCHAR(300)     NULL,
    title_en       VARCHAR(300)     NULL,
    original_title VARCHAR(300)     NULL,
    release_date   DATE             NULL,
    release_year   SMALLINT         NULL,
    poster_path    VARCHAR(255)     NULL,
    tmdb_rating    NUMERIC(4,2)     NULL,
    tmdb_votes     INTEGER          NOT NULL DEFAULT 0,
    popularity     DOUBLE PRECISION NOT NULL DEFAULT 0,
    updated_at     TIMESTAMP WITH TIME ZONE      NOT NULL DEFAULT NOW()
);

CREATE TABLE series (
    tmdb_id        BIGINT           PRIMARY KEY,
    title_pt       VARCHAR(300)     NULL,
    title_en       VARCHAR(300)     NULL,
    original_title VARCHAR(300)     NULL,
    first_air_date DATE             NULL,
    first_air_year SMALLINT         NULL,
    poster_path    VARCHAR(255)     NULL,
    tmdb_rating    NUMERIC(4,2)     NULL,
    tmdb_votes     INTEGER          NOT NULL DEFAULT 0,
    popularity     DOUBLE PRECISION NOT NULL DEFAULT 0,
    updated_at     TIMESTAMP WITH TIME ZONE      NOT NULL DEFAULT NOW()
);

CREATE TABLE movie_categories (
    movie_id    BIGINT   NOT NULL REFERENCES movies(tmdb_id) ON DELETE CASCADE,
    category_id SMALLINT NOT NULL REFERENCES categories(id),
    PRIMARY KEY (movie_id, category_id)
);

CREATE TABLE series_categories (
    series_id   BIGINT   NOT NULL REFERENCES series(tmdb_id) ON DELETE CASCADE,
    category_id SMALLINT NOT NULL REFERENCES categories(id),
    PRIMARY KEY (series_id, category_id)
);

CREATE TABLE streaming_movies (
    platform_id    SMALLINT    NOT NULL REFERENCES streaming_platforms(id),
    region         CHAR(2)     NOT NULL CHECK (region IN ('BR', 'US')),
    movie_id       BIGINT      NOT NULL REFERENCES movies(tmdb_id) ON DELETE CASCADE,
    last_synced_at TIMESTAMP WITH TIME ZONE NOT NULL,
    PRIMARY KEY (platform_id, region, movie_id)
);

CREATE TABLE streaming_series (
    platform_id    SMALLINT    NOT NULL REFERENCES streaming_platforms(id),
    region         CHAR(2)     NOT NULL CHECK (region IN ('BR', 'US')),
    series_id      BIGINT      NOT NULL REFERENCES series(tmdb_id) ON DELETE CASCADE,
    last_synced_at TIMESTAMP WITH TIME ZONE NOT NULL,
    PRIMARY KEY (platform_id, region, series_id)
);

CREATE TABLE catalog_sync_runs (
    id              BIGSERIAL   PRIMARY KEY,
    platform_id     SMALLINT    NOT NULL REFERENCES streaming_platforms(id),
    region          CHAR(2)     NOT NULL CHECK (region IN ('BR', 'US')),
    media_type      VARCHAR(10) NOT NULL CHECK (media_type IN ('MOVIE', 'SERIES')),
    status          VARCHAR(16) NOT NULL CHECK (status IN ('RUNNING', 'SUCCESS', 'FAILED')),
    pages_fetched   INTEGER     NOT NULL DEFAULT 0,
    titles_upserted INTEGER     NOT NULL DEFAULT 0,
    titles_removed  INTEGER     NOT NULL DEFAULT 0,
    started_at      TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    finished_at     TIMESTAMP WITH TIME ZONE NULL,
    error_message   TEXT        NULL
);

-- Indexes for category filtering, year range queries, and sync cleanup
CREATE INDEX idx_movie_categories_cat_movie   ON movie_categories (category_id, movie_id);
CREATE INDEX idx_series_categories_cat_series ON series_categories (category_id, series_id);
CREATE INDEX idx_movies_release_year          ON movies (release_year);
CREATE INDEX idx_series_first_air_year        ON series (first_air_year);
CREATE INDEX idx_streaming_movies_sync        ON streaming_movies (platform_id, region, last_synced_at);
CREATE INDEX idx_streaming_series_sync        ON streaming_series (platform_id, region, last_synced_at);
CREATE INDEX idx_catalog_sync_runs_lookup     ON catalog_sync_runs (platform_id, region, media_type, started_at DESC);

-- ============================================================================
-- Seed Data: Streaming Platforms & Categories (aligned with Java enums/config)
-- ============================================================================

INSERT INTO streaming_platforms (id, code, name, tmdb_provider_ids, monetization_model, active) VALUES
    (1, 'NETFLIX',     'Netflix',            '8|1796', 'flatrate', TRUE),
    (2, 'PRIME_VIDEO', 'Amazon Prime Video', '119',    'flatrate', TRUE),
    (3, 'DISNEY_PLUS', 'Disney+',            '337',    'flatrate', TRUE),
    (4, 'MAX',         'HBO Max',            '1899',   'flatrate', TRUE);

INSERT INTO categories (id, code, name_pt, tmdb_movie_genre_id, tmdb_tv_genre_id, supports_movies, supports_series) VALUES
    (1,  'ACTION',          'Ação',              28,    10759, TRUE, TRUE),
    (2,  'ADVENTURE',       'Aventura',          12,    10759, TRUE, TRUE),
    (3,  'ANIMATION',       'Animação',          16,    16,    TRUE, TRUE),
    (4,  'COMEDY',          'Comédia',           35,    35,    TRUE, TRUE),
    (5,  'CRIME',           'Crime',             80,    80,    TRUE, TRUE),
    (6,  'DOCUMENTARY',     'Documentário',      99,    99,    TRUE, TRUE),
    (7,  'DRAMA',           'Drama',             18,    18,    TRUE, TRUE),
    (8,  'FAMILY',          'Família',           10751, 10751, TRUE, TRUE),
    (9,  'FANTASY',         'Fantasia',          14,    10765, TRUE, TRUE),
    (10, 'WESTERN',         'Faroeste',          37,    37,    TRUE, TRUE),
    (11, 'SCIENCE_FICTION', 'Ficção Científica', 878,   10765, TRUE, TRUE),
    (12, 'WAR',             'Guerra',            10752, 10768, TRUE, TRUE),
    (13, 'HISTORY',         'História',          36,    NULL,  TRUE, FALSE),
    (14, 'MYSTERY',         'Mistério',          9648,  9648,  TRUE, TRUE),
    (15, 'MUSIC',           'Música',            10402, NULL,  TRUE, FALSE),
    (16, 'ROMANCE',         'Romance',           10749, NULL,  TRUE, FALSE),
    (17, 'THRILLER',        'Suspense',          53,    NULL,  TRUE, FALSE),
    (18, 'HORROR',          'Terror',            27,    NULL,  TRUE, FALSE);
