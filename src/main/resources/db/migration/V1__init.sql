-- =====================================================================
--  V1__init.sql  -  Kütüphane Otomasyonu ilk şema
--  Bu dosya uygulandıktan sonra DEĞİŞTİRİLMEZ (Flyway checksum doğrular).
--  Sonraki her değişiklik V2__..., V3__... olarak yeni dosyada yapılır.
--  Karar kayıtları: docs/adr/0001-audit-timestamps-on-all-tables.md
-- =====================================================================

-- ---------------------------------------------------------------------
-- 1) Enum tipleri  (Java enum sabit adlarıyla birebir aynı olmalıdır;
--    SchemaScriptTest bu eşleşmeyi otomatik doğrular)
-- ---------------------------------------------------------------------
CREATE TYPE role_enum               AS ENUM ('ADMIN', 'LIBRARIAN', 'MEMBER');
CREATE TYPE membership_enum         AS ENUM ('STUDENT', 'TEACHER', 'STANDARD');
CREATE TYPE copy_status_enum        AS ENUM ('AVAILABLE', 'LOANED', 'RESERVED', 'LOST', 'DAMAGED');
CREATE TYPE loan_status_enum        AS ENUM ('ACTIVE', 'RETURNED', 'OVERDUE', 'LOST');
CREATE TYPE reservation_status_enum AS ENUM ('WAITING', 'READY', 'FULFILLED', 'CANCELLED', 'EXPIRED');
CREATE TYPE fine_status_enum        AS ENUM ('UNPAID', 'PAID', 'WAIVED');

-- ---------------------------------------------------------------------
-- 2) updated_at'i her UPDATE'te otomatik güncelleyen tetikleyici fonksiyonu
--    (DEFAULT NOW() yalnızca INSERT anında çalışır; bkz. ADR-0001)
-- ---------------------------------------------------------------------
CREATE FUNCTION set_updated_at() RETURNS trigger AS $$
BEGIN
    NEW.updated_at = NOW();
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

-- ---------------------------------------------------------------------
-- 3) Tablolar
-- ---------------------------------------------------------------------
CREATE TABLE users (
    id            BIGSERIAL PRIMARY KEY,
    username      VARCHAR(50)  NOT NULL UNIQUE,
    password_hash VARCHAR(100) NOT NULL,
    full_name     VARCHAR(100) NOT NULL,
    role          role_enum    NOT NULL,
    active        BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at    TIMESTAMP    NOT NULL DEFAULT NOW(),
    updated_at    TIMESTAMP    NOT NULL DEFAULT NOW()
);

CREATE TABLE members (
    id              BIGSERIAL PRIMARY KEY,
    member_no       VARCHAR(20)     NOT NULL UNIQUE,
    full_name       VARCHAR(100)    NOT NULL,
    email           VARCHAR(120)    UNIQUE,
    phone           VARCHAR(20),
    membership_type membership_enum NOT NULL DEFAULT 'STANDARD',
    active          BOOLEAN         NOT NULL DEFAULT TRUE,
    registered_at   DATE            NOT NULL DEFAULT CURRENT_DATE,
    created_at      TIMESTAMP       NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMP       NOT NULL DEFAULT NOW()
);

CREATE TABLE publishers (
    id         BIGSERIAL PRIMARY KEY,
    name       VARCHAR(150) NOT NULL UNIQUE,
    created_at TIMESTAMP    NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP    NOT NULL DEFAULT NOW()
);

CREATE TABLE authors (
    id         BIGSERIAL PRIMARY KEY,
    full_name  VARCHAR(150) NOT NULL,
    biography  TEXT,
    created_at TIMESTAMP    NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP    NOT NULL DEFAULT NOW()
);

CREATE TABLE categories (
    id         BIGSERIAL PRIMARY KEY,
    name       VARCHAR(100) NOT NULL UNIQUE,
    created_at TIMESTAMP    NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP    NOT NULL DEFAULT NOW()
);

CREATE TABLE books (
    id           BIGSERIAL PRIMARY KEY,
    isbn         VARCHAR(20) UNIQUE,
    title        VARCHAR(255) NOT NULL,
    publisher_id BIGINT REFERENCES publishers (id),
    publish_year INT CHECK (publish_year BETWEEN 1000 AND 2100),
    language     VARCHAR(30),
    page_count   INT CHECK (page_count > 0),
    description  TEXT,
    created_at   TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at   TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE TABLE book_authors (
    book_id   BIGINT NOT NULL REFERENCES books (id)   ON DELETE CASCADE,
    author_id BIGINT NOT NULL REFERENCES authors (id) ON DELETE RESTRICT,
    PRIMARY KEY (book_id, author_id)
);

CREATE TABLE book_categories (
    book_id     BIGINT NOT NULL REFERENCES books (id)      ON DELETE CASCADE,
    category_id BIGINT NOT NULL REFERENCES categories (id) ON DELETE RESTRICT,
    PRIMARY KEY (book_id, category_id)
);

CREATE TABLE book_copies (
    id             BIGSERIAL PRIMARY KEY,
    book_id        BIGINT           NOT NULL REFERENCES books (id) ON DELETE CASCADE,
    barcode        VARCHAR(30)      NOT NULL UNIQUE,
    shelf_location VARCHAR(30),
    status         copy_status_enum NOT NULL DEFAULT 'AVAILABLE',
    created_at     TIMESTAMP        NOT NULL DEFAULT NOW(),
    updated_at     TIMESTAMP        NOT NULL DEFAULT NOW()
);

CREATE TABLE loans (
    id           BIGSERIAL PRIMARY KEY,
    member_id    BIGINT           NOT NULL REFERENCES members (id),
    copy_id      BIGINT           NOT NULL REFERENCES book_copies (id),
    processed_by BIGINT           NOT NULL REFERENCES users (id),
    loan_date    DATE             NOT NULL DEFAULT CURRENT_DATE,
    due_date     DATE             NOT NULL,
    return_date  DATE,
    renew_count  INT              NOT NULL DEFAULT 0 CHECK (renew_count BETWEEN 0 AND 2),
    status       loan_status_enum NOT NULL DEFAULT 'ACTIVE',
    created_at   TIMESTAMP        NOT NULL DEFAULT NOW(),
    updated_at   TIMESTAMP        NOT NULL DEFAULT NOW(),
    CHECK (due_date >= loan_date),
    CHECK (return_date IS NULL OR return_date >= loan_date)
);

CREATE TABLE reservations (
    id          BIGSERIAL PRIMARY KEY,
    member_id   BIGINT                  NOT NULL REFERENCES members (id),
    book_id     BIGINT                  NOT NULL REFERENCES books (id),
    reserved_at TIMESTAMP               NOT NULL DEFAULT NOW(),
    expires_at  TIMESTAMP,
    status      reservation_status_enum NOT NULL DEFAULT 'WAITING',
    created_at  TIMESTAMP               NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMP               NOT NULL DEFAULT NOW()
);

CREATE TABLE fines (
    id         BIGSERIAL PRIMARY KEY,
    loan_id    BIGINT           NOT NULL UNIQUE REFERENCES loans (id),
    amount     NUMERIC(10, 2)   NOT NULL CHECK (amount >= 0),
    reason     VARCHAR(200),
    status     fine_status_enum NOT NULL DEFAULT 'UNPAID',
    created_at TIMESTAMP        NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP        NOT NULL DEFAULT NOW()
);

-- Aşağıdaki üç tablo "ekleme-yalnızca" (append-only) kayıtlardır; güncellenmez,
-- bu yüzden updated_at taşımazlar.
CREATE TABLE payments (
    id          BIGSERIAL PRIMARY KEY,
    fine_id     BIGINT         NOT NULL REFERENCES fines (id),
    amount      NUMERIC(10, 2) NOT NULL CHECK (amount > 0),
    paid_at     TIMESTAMP      NOT NULL DEFAULT NOW(),
    received_by BIGINT REFERENCES users (id)
);

CREATE TABLE notifications (
    id         BIGSERIAL PRIMARY KEY,
    member_id  BIGINT       NOT NULL REFERENCES members (id),
    message    VARCHAR(300) NOT NULL,
    read       BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP    NOT NULL DEFAULT NOW()
);

CREATE TABLE audit_logs (
    id          BIGSERIAL PRIMARY KEY,
    user_id     BIGINT REFERENCES users (id),
    action      VARCHAR(50) NOT NULL,
    entity_name VARCHAR(50) NOT NULL,
    entity_id   BIGINT,
    details     TEXT,
    created_at  TIMESTAMP   NOT NULL DEFAULT NOW()
);

-- ---------------------------------------------------------------------
-- 4) İndeksler ve veritabanı seviyesinde iş kuralları
-- ---------------------------------------------------------------------
-- Bir nüsha aynı anda yalnızca bir aktif ödünçte olabilir
CREATE UNIQUE INDEX uq_active_loan_per_copy
    ON loans (copy_id) WHERE return_date IS NULL;

-- Bir üye aynı kitap için aynı anda yalnızca bir aktif rezervasyon yapabilir
CREATE UNIQUE INDEX uq_active_reservation_per_member_book
    ON reservations (member_id, book_id) WHERE status IN ('WAITING', 'READY');

CREATE INDEX idx_books_title_fts   ON books USING gin (to_tsvector('simple', title));
CREATE INDEX idx_books_publisher   ON books (publisher_id);
CREATE INDEX idx_copies_book       ON book_copies (book_id);
CREATE INDEX idx_loans_member      ON loans (member_id);
CREATE INDEX idx_loans_due         ON loans (due_date) WHERE return_date IS NULL;
CREATE INDEX idx_reservations_book ON reservations (book_id, status);
CREATE INDEX idx_notifications_member ON notifications (member_id, read);
CREATE INDEX idx_audit_logs_entity ON audit_logs (entity_name, entity_id);

-- ---------------------------------------------------------------------
-- 5) updated_at tetikleyicileri (BaseEntity'den türeyen 10 tablo)
-- ---------------------------------------------------------------------
CREATE TRIGGER trg_users_updated_at        BEFORE UPDATE ON users        FOR EACH ROW EXECUTE FUNCTION set_updated_at();
CREATE TRIGGER trg_members_updated_at      BEFORE UPDATE ON members      FOR EACH ROW EXECUTE FUNCTION set_updated_at();
CREATE TRIGGER trg_publishers_updated_at   BEFORE UPDATE ON publishers   FOR EACH ROW EXECUTE FUNCTION set_updated_at();
CREATE TRIGGER trg_authors_updated_at      BEFORE UPDATE ON authors      FOR EACH ROW EXECUTE FUNCTION set_updated_at();
CREATE TRIGGER trg_categories_updated_at   BEFORE UPDATE ON categories   FOR EACH ROW EXECUTE FUNCTION set_updated_at();
CREATE TRIGGER trg_books_updated_at        BEFORE UPDATE ON books        FOR EACH ROW EXECUTE FUNCTION set_updated_at();
CREATE TRIGGER trg_book_copies_updated_at  BEFORE UPDATE ON book_copies  FOR EACH ROW EXECUTE FUNCTION set_updated_at();
CREATE TRIGGER trg_loans_updated_at        BEFORE UPDATE ON loans        FOR EACH ROW EXECUTE FUNCTION set_updated_at();
CREATE TRIGGER trg_reservations_updated_at BEFORE UPDATE ON reservations FOR EACH ROW EXECUTE FUNCTION set_updated_at();
CREATE TRIGGER trg_fines_updated_at        BEFORE UPDATE ON fines        FOR EACH ROW EXECUTE FUNCTION set_updated_at();
