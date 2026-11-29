CREATE TABLE reservation (
    id                BIGSERIAL PRIMARY KEY,
    requester_id      VARCHAR(100) NOT NULL,
    resource_id       BIGINT       NOT NULL REFERENCES resource(id),
    quantity          INTEGER      NOT NULL CHECK (quantity > 0),
    participant_count INTEGER      CHECK (participant_count > 0),
    start_date_time   TIMESTAMP    NOT NULL,
    end_date_time     TIMESTAMP    NOT NULL,
    status            VARCHAR(20)  NOT NULL CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED', 'CANCELLED')),
    source_type       VARCHAR(20)  NOT NULL CHECK (source_type IN ('MANUAL', 'EVENT')),
    source_reference  VARCHAR(100),
    created_at        TIMESTAMP    NOT NULL,
    updated_at        TIMESTAMP    NOT NULL,
    CONSTRAINT reservation_dates_chk CHECK (end_date_time > start_date_time),
    CONSTRAINT reservation_source_chk CHECK (
        (source_type = 'MANUAL' AND source_reference IS NULL) OR
        (source_type = 'EVENT'  AND source_reference IS NOT NULL)
    )
);

CREATE INDEX idx_reservation_resource ON reservation (resource_id);
CREATE INDEX idx_reservation_status   ON reservation (status);
CREATE INDEX idx_reservation_source   ON reservation (source_type, source_reference);
