CREATE TABLE catalog_movie (
    id UUID PRIMARY KEY,
    title VARCHAR(220) NOT NULL,
    synopsis TEXT,
    language VARCHAR(40) NOT NULL,
    duration_minutes INT NOT NULL CHECK (duration_minutes > 0),
    genres TEXT[] NOT NULL DEFAULT '{}',
    certificate VARCHAR(20),
    poster_url TEXT,
    release_date DATE,
    status VARCHAR(20) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_catalog_movie_title ON catalog_movie (lower(title));

CREATE TABLE catalog_show (
    id UUID PRIMARY KEY,
    movie_id UUID NOT NULL REFERENCES catalog_movie(id),
    theatre_id VARCHAR(100) NOT NULL,
    theatre_name VARCHAR(220) NOT NULL,
    city VARCHAR(100) NOT NULL,
    screen_name VARCHAR(100) NOT NULL,
    starts_at TIMESTAMPTZ NOT NULL,
    ends_at TIMESTAMPTZ NOT NULL,
    format VARCHAR(30) NOT NULL,
    language VARCHAR(40) NOT NULL,
    base_price NUMERIC(12,2) NOT NULL CHECK (base_price >= 0),
    status VARCHAR(20) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CHECK (ends_at > starts_at)
);
CREATE INDEX idx_catalog_show_discovery ON catalog_show (movie_id, lower(city), starts_at);
CREATE INDEX idx_catalog_show_city_time ON catalog_show (lower(city), starts_at);

CREATE TABLE catalog_outbox (
    id UUID PRIMARY KEY,
    aggregate_type VARCHAR(80) NOT NULL,
    aggregate_id VARCHAR(120) NOT NULL,
    event_type VARCHAR(120) NOT NULL,
    payload JSONB NOT NULL,
    occurred_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    published_at TIMESTAMPTZ,
    claimed_until TIMESTAMPTZ,
    attempts INT NOT NULL DEFAULT 0
);
CREATE INDEX idx_catalog_outbox_pending ON catalog_outbox (occurred_at)
    WHERE published_at IS NULL;
