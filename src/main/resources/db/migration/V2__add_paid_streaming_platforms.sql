-- ============================================================================
-- CineScope API - Add subscription access model, reference pricing,
-- and remaining paid SVOD platforms (standalone + add-on channels)
-- Compatible with PostgreSQL and H2 (MODE=PostgreSQL)
-- ============================================================================

ALTER TABLE streaming_platforms ADD COLUMN access_type VARCHAR(16) NOT NULL DEFAULT 'STANDALONE';
ALTER TABLE streaming_platforms ADD CONSTRAINT chk_streaming_platforms_access_type CHECK (access_type IN ('STANDALONE', 'ADDON'));
ALTER TABLE streaming_platforms ADD COLUMN parent_platform_id SMALLINT NULL;
ALTER TABLE streaming_platforms ADD CONSTRAINT fk_streaming_platforms_parent FOREIGN KEY (parent_platform_id) REFERENCES streaming_platforms(id);
ALTER TABLE streaming_platforms ADD COLUMN alternative_base_platforms VARCHAR(120) NULL;
ALTER TABLE streaming_platforms ADD COLUMN reference_monthly_price NUMERIC(8,2) NULL;
ALTER TABLE streaming_platforms ADD COLUMN last_price_update DATE NULL;

CREATE INDEX idx_streaming_platforms_access_type ON streaming_platforms (access_type, active);

UPDATE streaming_platforms
SET access_type = 'STANDALONE', reference_monthly_price = 51.90, last_price_update = DATE '2026-12-02'
WHERE id = 1;

UPDATE streaming_platforms
SET access_type = 'STANDALONE', reference_monthly_price = 19.90, last_price_update = DATE '2026-12-02'
WHERE id = 2;

UPDATE streaming_platforms
SET access_type = 'STANDALONE', reference_monthly_price = 49.90, last_price_update = DATE '2026-12-02'
WHERE id = 3;

UPDATE streaming_platforms
SET access_type = 'STANDALONE', reference_monthly_price = 44.90, last_price_update = DATE '2026-12-02'
WHERE id = 4;

-- Standalone paid SVOD platforms (no base subscription required)
-- Note: Apple TV+ uses provider 350 (subscription flatrate), not 2 (Apple TV Store TVOD)
-- Note: Paramount+, MUBI, Crunchyroll and Looke also offer optional Prime/Apple channels,
--       but can be subscribed directly as standalone apps in Brazil.
INSERT INTO streaming_platforms (
    id, code, name, tmdb_provider_ids, monetization_model, active,
    access_type, parent_platform_id, alternative_base_platforms,
    reference_monthly_price, last_price_update
) VALUES
    (5,  'GLOBOPLAY',      'Globoplay',   '307',                  'flatrate', TRUE, 'STANDALONE', NULL, NULL,                             29.90, DATE '2026-12-05'),
    (6,  'APPLE_TV_PLUS',  'Apple TV+',   '350',                  'flatrate', TRUE, 'STANDALONE', NULL, 'Prime Video Channels',           34.90, DATE '2026-12-05'),
    (7,  'PARAMOUNT_PLUS', 'Paramount+',  '531|2303|2616',        'flatrate', TRUE, 'STANDALONE', NULL, 'Prime Video Channels, Apple TV', 34.90, DATE '2026-12-05'),
    (8,  'MUBI',           'MUBI',        '11',                   'flatrate', TRUE, 'STANDALONE', NULL, 'Prime Video Channels',           34.90, DATE '2026-12-05'),
    (9,  'CRUNCHYROLL',    'Crunchyroll', '283',                  'flatrate', TRUE, 'STANDALONE', NULL, 'Prime Video Channels',           19.90, DATE '2026-12-05'),
    (10, 'LOOKE',          'Looke',       '47',                   'flatrate', TRUE, 'STANDALONE', NULL, 'Prime Video Channels',           19.90, DATE '2026-12-05'),

-- Add-on channels in Brazil (require an active base subscription such as Amazon Prime Video)
    (11, 'TELECINE',       'Telecine',    '2156',                 'flatrate', TRUE, 'ADDON',      2,    'Globoplay, Claro tv+',           29.90, DATE '2026-12-05'),
    (12, 'UNIVERSAL_PLUS', 'Universal+',  '1889',                 'flatrate', TRUE, 'ADDON',      2,    'Globoplay, Claro tv+',           29.90, DATE '2026-12-05'),
    (13, 'MGM_PLUS',       'MGM+',        '34|583|636|2141|2142', 'flatrate', TRUE, 'ADDON',      2,    'Apple TV Channels',              19.90, DATE '2026-12-05');
