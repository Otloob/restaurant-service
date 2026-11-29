CREATE TABLE opening_hours
(
    id            UUID                      NOT NULL,
    restaurant_id UUID                      NOT NULL,
    day_of_week   INTEGER                   NOT NULL,
    opens_at      time(6) WITHOUT TIME ZONE NOT NULL,
    closes_at     time(6) WITHOUT TIME ZONE NOT NULL,
    CONSTRAINT pk_opening_hours PRIMARY KEY (id),
    CONSTRAINT uk_opening_hours_restaurant_slot UNIQUE (restaurant_id, day_of_week, opens_at, closes_at)
);

ALTER TABLE opening_hours
    ADD CONSTRAINT FK_OPENING_HOURS_ON_RESTAURANT FOREIGN KEY (restaurant_id) REFERENCES restaurant (id);
