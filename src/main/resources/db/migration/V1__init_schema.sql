-- Hotel management: initial schema (MySQL 8).
-- Every table carries created_at / updated_at / created_by / updated_by (JPA auditing) and a
-- version column for optimistic locking.
--
-- MySQL notes:
--   * InnoDB only: foreign keys, row locks and transactions need it.
--   * utf8mb4 so emoji and non-Latin names fit.
--   * No TIMESTAMPTZ in MySQL: DATETIME(6) stores UTC (the app writes UTC, see spring.jpa time_zone).
--   * An index on a column whose table uses a soft-delete filter is a normal index; CHECK constraints
--     are enforced since MySQL 8.0.16.

CREATE TABLE app_user (
    id            BIGINT       NOT NULL AUTO_INCREMENT,
    email         VARCHAR(320) NOT NULL,
    password_hash VARCHAR(100) NOT NULL,
    full_name     VARCHAR(120) NOT NULL,
    role          VARCHAR(20)  NOT NULL,
    enabled       BOOLEAN      NOT NULL DEFAULT TRUE,
    deleted       BOOLEAN      NOT NULL DEFAULT FALSE,
    version       BIGINT       NOT NULL DEFAULT 0,
    created_at    DATETIME(6)  NOT NULL,
    updated_at    DATETIME(6)  NOT NULL,
    created_by    VARCHAR(100) NULL,
    updated_by    VARCHAR(100) NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_app_user_email UNIQUE (email),
    CONSTRAINT ck_app_user_role CHECK (role IN ('ADMIN', 'MANAGER', 'RECEPTIONIST', 'HOUSEKEEPING'))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;

CREATE TABLE room (
    id           BIGINT         NOT NULL AUTO_INCREMENT,
    number       VARCHAR(10)    NOT NULL,
    floor        INT            NOT NULL,
    room_type    VARCHAR(20)    NOT NULL,
    status       VARCHAR(20)    NOT NULL,
    nightly_rate DECIMAL(12, 2) NOT NULL,
    notes        VARCHAR(500)   NULL,
    deleted      BOOLEAN        NOT NULL DEFAULT FALSE,
    version      BIGINT         NOT NULL DEFAULT 0,
    created_at   DATETIME(6)    NOT NULL,
    updated_at   DATETIME(6)    NOT NULL,
    created_by   VARCHAR(100)   NULL,
    updated_by   VARCHAR(100)   NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_room_number UNIQUE (number),
    CONSTRAINT ck_room_type CHECK (room_type IN ('SINGLE', 'DOUBLE', 'TWIN', 'SUITE', 'FAMILY')),
    CONSTRAINT ck_room_status CHECK (status IN ('AVAILABLE', 'OCCUPIED', 'OUT_OF_SERVICE')),
    CONSTRAINT ck_room_rate CHECK (nightly_rate > 0),
    CONSTRAINT ck_room_floor CHECK (floor >= 0)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;

CREATE TABLE guest (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    first_name  VARCHAR(80)  NOT NULL,
    last_name   VARCHAR(80)  NOT NULL,
    email       VARCHAR(320) NOT NULL,
    phone       VARCHAR(40)  NULL,
    nationality VARCHAR(80)  NULL,
    id_document VARCHAR(60)  NULL,
    notes       VARCHAR(1000) NULL,
    deleted     BOOLEAN      NOT NULL DEFAULT FALSE,
    version     BIGINT       NOT NULL DEFAULT 0,
    created_at  DATETIME(6)  NOT NULL,
    updated_at  DATETIME(6)  NOT NULL,
    created_by  VARCHAR(100) NULL,
    updated_by  VARCHAR(100) NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_guest_email UNIQUE (email)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;

CREATE TABLE reservation (
    id              BIGINT         NOT NULL AUTO_INCREMENT,
    room_id         BIGINT         NOT NULL,
    guest_id        BIGINT         NOT NULL,
    check_in        DATE           NOT NULL,
    check_out       DATE           NOT NULL,
    guest_count     INT            NOT NULL,
    status          VARCHAR(20)    NOT NULL,
    nightly_rate    DECIMAL(12, 2) NOT NULL,
    total_amount    DECIMAL(12, 2) NOT NULL,
    tax_amount      DECIMAL(12, 2) NOT NULL,
    currency        VARCHAR(3)     NOT NULL,
    hold_expires_at DATETIME(6)    NULL,
    notes           VARCHAR(500)   NULL,
    version         BIGINT         NOT NULL DEFAULT 0,
    created_at      DATETIME(6)    NOT NULL,
    updated_at      DATETIME(6)    NOT NULL,
    created_by      VARCHAR(100)   NULL,
    updated_by      VARCHAR(100)   NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_reservation_room FOREIGN KEY (room_id) REFERENCES room (id),
    CONSTRAINT fk_reservation_guest FOREIGN KEY (guest_id) REFERENCES guest (id),
    CONSTRAINT ck_reservation_dates CHECK (check_out > check_in),
    CONSTRAINT ck_reservation_guests CHECK (guest_count > 0),
    CONSTRAINT ck_reservation_status CHECK (status IN
        ('PENDING', 'CONFIRMED', 'CHECKED_IN', 'CHECKED_OUT', 'CANCELLED', 'NO_SHOW'))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;

-- The overlap query filters by room and date range; this index makes it cheap.
CREATE INDEX ix_reservation_room_dates ON reservation (room_id, check_in, check_out);
CREATE INDEX ix_reservation_guest ON reservation (guest_id);
CREATE INDEX ix_reservation_status_hold ON reservation (status, hold_expires_at);

CREATE TABLE housekeeping_task (
    id            BIGINT       NOT NULL AUTO_INCREMENT,
    room_id       BIGINT       NOT NULL,
    scheduled_for DATE         NOT NULL,
    status        VARCHAR(20)  NOT NULL,
    assigned_to   VARCHAR(100) NULL,
    notes         VARCHAR(500) NULL,
    version       BIGINT       NOT NULL DEFAULT 0,
    created_at    DATETIME(6)  NOT NULL,
    updated_at    DATETIME(6)  NOT NULL,
    created_by    VARCHAR(100) NULL,
    updated_by    VARCHAR(100) NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_housekeeping_room FOREIGN KEY (room_id) REFERENCES room (id),
    CONSTRAINT ck_housekeeping_status CHECK (status IN ('PENDING', 'IN_PROGRESS', 'DONE', 'SKIPPED'))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;

CREATE INDEX ix_housekeeping_date_status ON housekeeping_task (scheduled_for, status);

CREATE TABLE invoice (
    id             BIGINT         NOT NULL AUTO_INCREMENT,
    reservation_id BIGINT         NOT NULL,
    invoice_number VARCHAR(30)    NOT NULL,
    status         VARCHAR(20)    NOT NULL,
    currency       VARCHAR(3)     NOT NULL,
    total_amount   DECIMAL(12, 2) NOT NULL DEFAULT 0,
    paid_amount    DECIMAL(12, 2) NOT NULL DEFAULT 0,
    issued_at      DATETIME(6)    NULL,
    version        BIGINT         NOT NULL DEFAULT 0,
    created_at     DATETIME(6)    NOT NULL,
    updated_at     DATETIME(6)    NOT NULL,
    created_by     VARCHAR(100)   NULL,
    updated_by     VARCHAR(100)   NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_invoice_reservation FOREIGN KEY (reservation_id) REFERENCES reservation (id),
    CONSTRAINT uk_invoice_reservation UNIQUE (reservation_id),
    CONSTRAINT uk_invoice_number UNIQUE (invoice_number),
    CONSTRAINT ck_invoice_status CHECK (status IN ('OPEN', 'PAID', 'VOID')),
    CONSTRAINT ck_invoice_amounts CHECK (total_amount >= 0 AND paid_amount >= 0 AND paid_amount <= total_amount)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;

CREATE TABLE invoice_line (
    id          BIGINT         NOT NULL AUTO_INCREMENT,
    invoice_id  BIGINT         NOT NULL,
    description VARCHAR(200)   NOT NULL,
    quantity    DECIMAL(12, 2) NOT NULL,
    unit_price  DECIMAL(12, 2) NOT NULL,
    line_total  DECIMAL(12, 2) NOT NULL,
    version     BIGINT         NOT NULL DEFAULT 0,
    created_at  DATETIME(6)    NOT NULL,
    updated_at  DATETIME(6)    NOT NULL,
    created_by  VARCHAR(100)   NULL,
    updated_by  VARCHAR(100)   NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_invoice_line_invoice FOREIGN KEY (invoice_id) REFERENCES invoice (id) ON DELETE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;

CREATE INDEX ix_invoice_line_invoice ON invoice_line (invoice_id);

CREATE TABLE payment (
    id         BIGINT         NOT NULL AUTO_INCREMENT,
    invoice_id BIGINT         NOT NULL,
    amount     DECIMAL(12, 2) NOT NULL,
    method     VARCHAR(20)    NOT NULL,
    paid_at    DATETIME(6)    NOT NULL,
    reference  VARCHAR(100)   NULL,
    version    BIGINT         NOT NULL DEFAULT 0,
    created_at DATETIME(6)    NOT NULL,
    updated_at DATETIME(6)    NOT NULL,
    created_by VARCHAR(100)   NULL,
    updated_by VARCHAR(100)   NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_payment_invoice FOREIGN KEY (invoice_id) REFERENCES invoice (id),
    CONSTRAINT ck_payment_amount CHECK (amount > 0),
    CONSTRAINT ck_payment_method CHECK (method IN ('CASH', 'CARD', 'BANK_TRANSFER', 'ONLINE'))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;

CREATE INDEX ix_payment_invoice ON payment (invoice_id);
