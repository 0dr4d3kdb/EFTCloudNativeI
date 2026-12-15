CREATE TABLE IF NOT EXISTS processed_events_estado (
    event_id VARCHAR(100) PRIMARY KEY,
    processed_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS venta_estado (
    venta_id BIGINT PRIMARY KEY,
    estado VARCHAR(40) NOT NULL,
    area_asignada VARCHAR(40),
    cancelada BOOLEAN NOT NULL DEFAULT FALSE,
    last_event_id VARCHAR(100),
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    payload TEXT
);

