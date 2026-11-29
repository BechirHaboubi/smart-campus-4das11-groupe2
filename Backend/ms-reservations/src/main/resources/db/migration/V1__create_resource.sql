CREATE TABLE resource (
                          id             BIGSERIAL PRIMARY KEY,
                          name           VARCHAR(100) NOT NULL,
                          type           VARCHAR(20)  NOT NULL CHECK (type IN ('ROOM', 'EQUIPMENT')),
                          capacity       INTEGER CHECK (capacity > 0),
                          total_quantity INTEGER CHECK (total_quantity > 0),
                          active         BOOLEAN NOT NULL DEFAULT TRUE,
                          CONSTRAINT resource_kind_chk CHECK (
                              (type = 'ROOM'      AND capacity       IS NOT NULL AND total_quantity IS NULL) OR
                              (type = 'EQUIPMENT' AND total_quantity IS NOT NULL AND capacity       IS NULL))
);

CREATE UNIQUE INDEX uq_resource_name_type ON resource (lower(name), type);