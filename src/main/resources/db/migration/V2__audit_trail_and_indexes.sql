-- =====================================================================
-- V2: Denetim izi (audit_logs) ve ek indeksler
--
-- Ödünç, kitap ve üye değişiklikleri veritabanı tetikleyicileriyle audit_logs tablosuna yazılır.
-- Tetikleyiciler uygulama kodundan bağımsızdır: hangi yoldan değişirse değişsin kayıt düşer.
-- Toplu örnek veri yüklenirken günlük şişmesin diye oturumda
--     SET LOCAL library.audit = 'off';
-- verilirse kayıt atlanır.
-- =====================================================================

-- Kullanıcı silinirse günlük satırları kalır, user_id boşalır.
ALTER TABLE audit_logs DROP CONSTRAINT IF EXISTS audit_logs_user_id_fkey;
ALTER TABLE audit_logs
    ADD CONSTRAINT audit_logs_user_id_fkey FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE SET NULL;

CREATE INDEX idx_audit_logs_created ON audit_logs (created_at DESC);
CREATE INDEX idx_loans_copy         ON loans (copy_id);
CREATE INDEX idx_loans_loan_date    ON loans (loan_date);

CREATE FUNCTION audit_enabled() RETURNS boolean AS $$
BEGIN
    RETURN COALESCE(current_setting('library.audit', true), 'on') <> 'off';
END;
$$ LANGUAGE plpgsql STABLE;

-- Ödünç: verme, iade, süre uzatma ve durum değişikliği
CREATE FUNCTION audit_loans() RETURNS trigger AS $$
BEGIN
    IF NOT audit_enabled() THEN
        RETURN NULL;
    END IF;
    IF TG_OP = 'INSERT' THEN
        INSERT INTO audit_logs (user_id, action, entity_name, entity_id, details)
        VALUES (NEW.processed_by, 'LOAN_CREATED', 'loans', NEW.id,
                'member=' || NEW.member_id || ', copy=' || NEW.copy_id || ', due=' || NEW.due_date);
    ELSIF OLD.return_date IS NULL AND NEW.return_date IS NOT NULL THEN
        INSERT INTO audit_logs (user_id, action, entity_name, entity_id, details)
        VALUES (NEW.processed_by, 'LOAN_RETURNED', 'loans', NEW.id,
                'member=' || NEW.member_id || ', copy=' || NEW.copy_id || ', returned=' || NEW.return_date);
    ELSIF NEW.due_date <> OLD.due_date THEN
        INSERT INTO audit_logs (user_id, action, entity_name, entity_id, details)
        VALUES (NEW.processed_by, 'LOAN_RENEWED', 'loans', NEW.id,
                'old_due=' || OLD.due_date || ', new_due=' || NEW.due_date);
    ELSIF NEW.status <> OLD.status THEN
        INSERT INTO audit_logs (user_id, action, entity_name, entity_id, details)
        VALUES (NEW.processed_by, 'LOAN_STATUS_CHANGED', 'loans', NEW.id,
                OLD.status || ' -> ' || NEW.status);
    END IF;
    RETURN NULL;
END;
$$ LANGUAGE plpgsql;

-- Kitap: ekleme, önemli alanların değişmesi, silme
CREATE FUNCTION audit_books() RETURNS trigger AS $$
BEGIN
    IF NOT audit_enabled() THEN
        RETURN NULL;
    END IF;
    IF TG_OP = 'INSERT' THEN
        INSERT INTO audit_logs (action, entity_name, entity_id, details)
        VALUES ('BOOK_CREATED', 'books', NEW.id, NEW.title);
    ELSIF TG_OP = 'DELETE' THEN
        INSERT INTO audit_logs (action, entity_name, entity_id, details)
        VALUES ('BOOK_DELETED', 'books', OLD.id, OLD.title);
    ELSIF NEW.title IS DISTINCT FROM OLD.title
          OR NEW.isbn IS DISTINCT FROM OLD.isbn
          OR NEW.publisher_id IS DISTINCT FROM OLD.publisher_id
          OR NEW.publish_year IS DISTINCT FROM OLD.publish_year THEN
        INSERT INTO audit_logs (action, entity_name, entity_id, details)
        VALUES ('BOOK_UPDATED', 'books', NEW.id, NEW.title);
    END IF;
    RETURN NULL;
END;
$$ LANGUAGE plpgsql;

-- Üye: kayıt, bilgi değişikliği, pasifleştirme/etkinleştirme
CREATE FUNCTION audit_members() RETURNS trigger AS $$
BEGIN
    IF NOT audit_enabled() THEN
        RETURN NULL;
    END IF;
    IF TG_OP = 'INSERT' THEN
        INSERT INTO audit_logs (action, entity_name, entity_id, details)
        VALUES ('MEMBER_CREATED', 'members', NEW.id, NEW.member_no || ' ' || NEW.full_name);
    ELSIF NEW.active IS DISTINCT FROM OLD.active THEN
        INSERT INTO audit_logs (action, entity_name, entity_id, details)
        VALUES (CASE WHEN NEW.active THEN 'MEMBER_ACTIVATED' ELSE 'MEMBER_DEACTIVATED' END,
                'members', NEW.id, NEW.member_no || ' ' || NEW.full_name);
    ELSIF NEW.full_name IS DISTINCT FROM OLD.full_name
          OR NEW.email IS DISTINCT FROM OLD.email
          OR NEW.phone IS DISTINCT FROM OLD.phone
          OR NEW.membership_type IS DISTINCT FROM OLD.membership_type THEN
        INSERT INTO audit_logs (action, entity_name, entity_id, details)
        VALUES ('MEMBER_UPDATED', 'members', NEW.id, NEW.member_no || ' ' || NEW.full_name);
    END IF;
    RETURN NULL;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_loans_audit   AFTER INSERT OR UPDATE ON loans   FOR EACH ROW EXECUTE FUNCTION audit_loans();
CREATE TRIGGER trg_books_audit   AFTER INSERT OR UPDATE OR DELETE ON books FOR EACH ROW EXECUTE FUNCTION audit_books();
CREATE TRIGGER trg_members_audit AFTER INSERT OR UPDATE ON members FOR EACH ROW EXECUTE FUNCTION audit_members();
