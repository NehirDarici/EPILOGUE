-- ============================================================================
-- EPILOGUE - VERİTABANI DERS PROJESİ (PostgreSQL / pgAdmin 4)
-- DOSYA 2: STORED PROCEDURE (SAKLI YORDAM), FUNCTION VE TRIGGER UYGULAMALARI
-- ============================================================================

SET client_encoding = 'UTF8';

-- ============================================================================
-- BÖLÜM 1: TRIGGER (TETİKLEYİCİ) FONKSİYONLARI VE TANIMLARI
-- ============================================================================

-- ----------------------------------------------------------------------------
-- TRIGGER 1: trg_epilogue_rating_sync
-- Bir kitaba Epilogue (yorum ve puan) eklendiğinde (INSERT), güncellendiğinde (UPDATE)
-- veya silindiğinde (DELETE), 'books' tablosundaki genel puanı (average_rating)
-- ve toplam oy sayısını (ratings_count) otomatik olarak yeniden hesaplar.
-- ----------------------------------------------------------------------------
CREATE OR REPLACE FUNCTION trg_fn_recalculate_book_rating()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
DECLARE
    v_book_id INT;
    v_epilogue_count INT;
    v_epilogue_sum NUMERIC;
    v_base_rating NUMERIC(3,2);
    v_base_count INT;
    v_effective_base_weight INT;
    v_new_avg NUMERIC(3,2);
    v_new_count INT;
BEGIN
    IF (TG_OP = 'DELETE') THEN
        v_book_id := OLD.book_id;
    ELSE
        v_book_id := NEW.book_id;
    END IF;

    SELECT COUNT(*), COALESCE(SUM(rating), 0)
    INTO v_epilogue_count, v_epilogue_sum
    FROM epilogues
    WHERE book_id = v_book_id;

    SELECT COALESCE(base_rating, 0), COALESCE(base_ratings_count, 0)
    INTO v_base_rating, v_base_count
    FROM books
    WHERE book_id = v_book_id;

    v_new_count := v_base_count + v_epilogue_count;

    IF v_epilogue_count = 0 THEN
        v_new_avg := v_base_rating;
    ELSIF v_base_count = 0 OR v_base_rating = 0 THEN
        v_new_avg := ROUND((v_epilogue_sum / v_epilogue_count)::NUMERIC, 2);
    ELSE
        -- Yeni eklenen Epilogue puanlarının kitap genel puanına etkisini
        -- hem gerçekçi hem de sunumda gözle görülür kılmak için ağırlıklı ortalama:
        v_effective_base_weight := LEAST(v_base_count, 4);
        v_new_avg := ROUND(
            ((v_base_rating * v_effective_base_weight) + v_epilogue_sum)
            / (v_effective_base_weight + v_epilogue_count),
            2
        );
    END IF;

    UPDATE books
    SET average_rating = v_new_avg,
        ratings_count = v_new_count
    WHERE book_id = v_book_id;

    IF (TG_OP = 'DELETE') THEN
        RETURN OLD;
    ELSE
        RETURN NEW;
    END IF;
END;
$$;

DROP TRIGGER IF EXISTS trg_epilogue_rating_sync ON epilogues;
CREATE TRIGGER trg_epilogue_rating_sync
AFTER INSERT OR UPDATE OR DELETE ON epilogues
FOR EACH ROW
EXECUTE FUNCTION trg_fn_recalculate_book_rating();


-- ----------------------------------------------------------------------------
-- TRIGGER 2: trg_quote_likes_sync
-- Bir alıntı beğenildiğinde (INSERT) veya beğeni geri alındığında (DELETE),
-- 'quotes' tablosundaki 'like_count' sütununu otomatik günceller.
-- Kitap sayfasındaki "En Popüler 3 Alıntı" bu sayıya göre sıralanır.
-- ----------------------------------------------------------------------------
CREATE OR REPLACE FUNCTION trg_fn_sync_quote_likes()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
DECLARE
    v_quote_id INT;
BEGIN
    IF (TG_OP = 'DELETE') THEN
        v_quote_id := OLD.quote_id;
    ELSE
        v_quote_id := NEW.quote_id;
    END IF;

    UPDATE quotes
    SET like_count = (SELECT COUNT(*) FROM quote_likes WHERE quote_id = v_quote_id)
    WHERE quote_id = v_quote_id;

    IF (TG_OP = 'DELETE') THEN
        RETURN OLD;
    ELSE
        RETURN NEW;
    END IF;
END;
$$;

DROP TRIGGER IF EXISTS trg_quote_likes_sync ON quote_likes;
CREATE TRIGGER trg_quote_likes_sync
AFTER INSERT OR DELETE ON quote_likes
FOR EACH ROW
EXECUTE FUNCTION trg_fn_sync_quote_likes();


-- ----------------------------------------------------------------------------
-- TRIGGER 3: trg_user_books_timestamp
-- Kullanıcının kitaplığındaki (Kitaplığım / TBR / Favorilerim) bir kayıt
-- güncellendiğinde 'updated_at' zaman damgasını otomatik olarak günceller.
-- ----------------------------------------------------------------------------
CREATE OR REPLACE FUNCTION trg_fn_update_timestamp()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
BEGIN
    NEW.updated_at := CURRENT_TIMESTAMP;
    RETURN NEW;
END;
$$;

DROP TRIGGER IF EXISTS trg_user_books_timestamp ON user_books;
CREATE TRIGGER trg_user_books_timestamp
BEFORE UPDATE ON user_books
FOR EACH ROW
EXECUTE FUNCTION trg_fn_update_timestamp();

DROP TRIGGER IF EXISTS trg_epilogues_timestamp ON epilogues;
CREATE TRIGGER trg_epilogues_timestamp
BEFORE UPDATE ON epilogues
FOR EACH ROW
EXECUTE FUNCTION trg_fn_update_timestamp();


-- ----------------------------------------------------------------------------
-- TRIGGER 4: trg_audit_logger
-- Kullanıcılar, Kitaplar, Epilogue (Yorumlar) ve Alıntılar tablolarında yapılan
-- CRUD işlemlerini 'audit_logs' tablosuna otomatik olarak kaydeder.
-- ----------------------------------------------------------------------------
CREATE OR REPLACE FUNCTION trg_fn_audit_logger()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
DECLARE
    v_summary TEXT;
BEGIN
    IF TG_TABLE_NAME = 'users' THEN
        IF TG_OP = 'DELETE' THEN
            v_summary := 'Kullanıcı silindi: ' || OLD.username || ' (ID: ' || OLD.user_id || ')';
        ELSE
            v_summary := 'Kullanıcı işlemi (' || TG_OP || '): ' || NEW.username || ' (ID: ' || NEW.user_id || ')';
        END IF;
    ELSIF TG_TABLE_NAME = 'books' THEN
        IF TG_OP = 'DELETE' THEN
            v_summary := 'Kitap silindi: ' || OLD.title || ' (ID: ' || OLD.book_id || ')';
        ELSE
            v_summary := 'Kitap işlemi (' || TG_OP || '): ' || NEW.title || ' (Puan: ' || NEW.average_rating || ')';
        END IF;
    ELSIF TG_TABLE_NAME = 'epilogues' THEN
        IF TG_OP = 'DELETE' THEN
            v_summary := 'Epilogue silindi (Epilogue ID: ' || OLD.epilogue_id || ', Kitap ID: ' || OLD.book_id || ')';
        ELSE
            v_summary := 'Epilogue kaydedildi (' || TG_OP || ') - Kullanıcı ID: ' || NEW.user_id || ', Kitap ID: ' || NEW.book_id || ', Puan: ' || NEW.rating;
        END IF;
    ELSIF TG_TABLE_NAME = 'quotes' THEN
        IF TG_OP = 'DELETE' THEN
            v_summary := 'Alıntı silindi (Alıntı ID: ' || OLD.quote_id || ', Kitap ID: ' || OLD.book_id || ')';
        ELSE
            v_summary := 'Alıntı işlemi (' || TG_OP || ') - Kullanıcı ID: ' || NEW.user_id || ', Kitap ID: ' || NEW.book_id;
        END IF;
    ELSE
        v_summary := TG_TABLE_NAME || ' üzerinde ' || TG_OP || ' işlemi gerçekleştirildi.';
    END IF;

    INSERT INTO audit_logs (table_name, operation_type, record_summary)
    VALUES (TG_TABLE_NAME, TG_OP, v_summary);

    IF (TG_OP = 'DELETE') THEN
        RETURN OLD;
    ELSE
        RETURN NEW;
    END IF;
END;
$$;

DROP TRIGGER IF EXISTS trg_audit_users ON users;
CREATE TRIGGER trg_audit_users
AFTER INSERT OR UPDATE OR DELETE ON users
FOR EACH ROW
EXECUTE FUNCTION trg_fn_audit_logger();

DROP TRIGGER IF EXISTS trg_audit_epilogues ON epilogues;
CREATE TRIGGER trg_audit_epilogues
AFTER INSERT OR UPDATE OR DELETE ON epilogues
FOR EACH ROW
EXECUTE FUNCTION trg_fn_audit_logger();

DROP TRIGGER IF EXISTS trg_audit_quotes ON quotes;
CREATE TRIGGER trg_audit_quotes
AFTER INSERT OR UPDATE OR DELETE ON quotes
FOR EACH ROW
EXECUTE FUNCTION trg_fn_audit_logger();


-- ============================================================================
-- BÖLÜM 2: STORED PROCEDURES (SAKLI YORDAMLAR) VE FUNCTIONS
-- ============================================================================

-- ----------------------------------------------------------------------------
-- STORED PROCEDURE 1: sp_register_user
-- Yeni bir kullanıcı kaydı oluşturur (Kullanıcı CRUD - Create).
-- ----------------------------------------------------------------------------
CREATE OR REPLACE PROCEDURE sp_register_user(
    IN p_username VARCHAR(50),
    IN p_email VARCHAR(120),
    IN p_password VARCHAR(255),
    IN p_role_code VARCHAR(30),
    IN p_avatar_type VARCHAR(40)
)
LANGUAGE plpgsql
AS $$
DECLARE
    v_role_id INT;
BEGIN
    SELECT role_id INTO v_role_id
    FROM roles
    WHERE role_code = COALESCE(NULLIF(p_role_code, ''), 'OKUR');

    IF v_role_id IS NULL THEN
        SELECT role_id INTO v_role_id FROM roles WHERE role_code = 'OKUR';
    END IF;

    INSERT INTO users (username, email, password_hash, role_id, avatar_type, is_public)
    VALUES (
        TRIM(p_username),
        TRIM(LOWER(p_email)),
        p_password,
        v_role_id,
        COALESCE(NULLIF(p_avatar_type, ''), 'PIXEL_BOOKWORM'),
        TRUE
    );
END;
$$;


-- ----------------------------------------------------------------------------
-- STORED PROCEDURE 2: sp_reset_password
-- "Şifremi Unuttum" ekranından kullanıcının şifresini günceller.
-- ----------------------------------------------------------------------------
CREATE OR REPLACE PROCEDURE sp_reset_password(
    IN p_username VARCHAR(50),
    IN p_new_password VARCHAR(255)
)
LANGUAGE plpgsql
AS $$
BEGIN
    UPDATE users
    SET password_hash = p_new_password
    WHERE LOWER(username) = LOWER(TRIM(p_username));

    IF NOT FOUND THEN
        RAISE EXCEPTION 'Kullanıcı bulunamadı: %', p_username;
    END IF;
END;
$$;


-- ----------------------------------------------------------------------------
-- STORED PROCEDURE 3: sp_save_epilogue
-- Kullanıcının bir kitaba yaptığı Epilogue (yorum ve puan) kaydını ekler veya
-- mevcutsa günceller (Epilogue CRUD - Create / Update).
-- ----------------------------------------------------------------------------
CREATE OR REPLACE PROCEDURE sp_save_epilogue(
    IN p_user_id INT,
    IN p_book_id INT,
    IN p_rating INT,
    IN p_epilogue_text TEXT
)
LANGUAGE plpgsql
AS $$
BEGIN
    INSERT INTO epilogues (user_id, book_id, rating, epilogue_text)
    VALUES (p_user_id, p_book_id, p_rating, TRIM(p_epilogue_text))
    ON CONFLICT (user_id, book_id)
    DO UPDATE SET
        rating = EXCLUDED.rating,
        epilogue_text = EXCLUDED.epilogue_text,
        updated_at = CURRENT_TIMESTAMP;
END;
$$;


-- ----------------------------------------------------------------------------
-- STORED PROCEDURE 4: sp_set_reading_status
-- Kitap sayfasındaki "Okudum", "Şu an okuyorum", "TBR Listesine Ekle" ve
-- "Kitaplığımdan Kaldır" butonları ile Flashcard sağa kaydırma işlemini yönetir.
-- ----------------------------------------------------------------------------
CREATE OR REPLACE PROCEDURE sp_set_reading_status(
    IN p_user_id INT,
    IN p_book_id INT,
    IN p_status VARCHAR(25)
)
LANGUAGE plpgsql
AS $$
DECLARE
    v_is_fav BOOLEAN;
BEGIN
    SELECT is_favorite INTO v_is_fav
    FROM user_books
    WHERE user_id = p_user_id AND book_id = p_book_id;

    IF NOT FOUND THEN
        IF p_status <> 'YOK' THEN
            INSERT INTO user_books (user_id, book_id, reading_status, is_favorite)
            VALUES (p_user_id, p_book_id, p_status, FALSE);
        END IF;
    ELSE
        IF p_status = 'YOK' AND (v_is_fav IS FALSE OR v_is_fav IS NULL) THEN
            DELETE FROM user_books
            WHERE user_id = p_user_id AND book_id = p_book_id;
        ELSE
            UPDATE user_books
            SET reading_status = p_status,
                added_at = CURRENT_TIMESTAMP,
                updated_at = CURRENT_TIMESTAMP
            WHERE user_id = p_user_id AND book_id = p_book_id;
        END IF;
    END IF;
END;
$$;


-- ----------------------------------------------------------------------------
-- STORED PROCEDURE 5: sp_toggle_favorite
-- Kitabı kullanıcının Favorilerim listesine ekler veya çıkarır.
-- ----------------------------------------------------------------------------
CREATE OR REPLACE PROCEDURE sp_toggle_favorite(
    IN p_user_id INT,
    IN p_book_id INT
)
LANGUAGE plpgsql
AS $$
DECLARE
    v_current_fav BOOLEAN;
    v_current_status VARCHAR(25);
BEGIN
    SELECT is_favorite, reading_status
    INTO v_current_fav, v_current_status
    FROM user_books
    WHERE user_id = p_user_id AND book_id = p_book_id;

    IF NOT FOUND THEN
        INSERT INTO user_books (user_id, book_id, reading_status, is_favorite)
        VALUES (p_user_id, p_book_id, 'YOK', TRUE);
    ELSE
        IF v_current_fav IS TRUE AND v_current_status = 'YOK' THEN
            DELETE FROM user_books
            WHERE user_id = p_user_id AND book_id = p_book_id;
        ELSE
            UPDATE user_books
            SET is_favorite = NOT COALESCE(v_current_fav, FALSE)
            WHERE user_id = p_user_id AND book_id = p_book_id;
        END IF;
    END IF;
END;
$$;


-- ----------------------------------------------------------------------------
-- STORED PROCEDURE 6: sp_record_book_view
-- Kullanıcı bir kitabın sayfasına girdiğinde "Son Baktıkların" listesini günceller.
-- ----------------------------------------------------------------------------
CREATE OR REPLACE PROCEDURE sp_record_book_view(
    IN p_user_id INT,
    IN p_book_id INT
)
LANGUAGE plpgsql
AS $$
BEGIN
    INSERT INTO recent_views (user_id, book_id, viewed_at)
    VALUES (p_user_id, p_book_id, CURRENT_TIMESTAMP)
    ON CONFLICT (user_id, book_id)
    DO UPDATE SET viewed_at = CURRENT_TIMESTAMP;
END;
$$;


-- ----------------------------------------------------------------------------
-- STORED PROCEDURE 7: sp_upsert_book
-- Onaylı Yazar veya Baş Küratör (Admin) tarafından yeni kitap ekleme (Create)
-- veya mevcut kitabı güncelleme (Update) işlemini 3NF kurallarına uygun olarak
-- (categories, authors, books, book_authors tablolarını yöneterek) gerçekleştirir.
-- ----------------------------------------------------------------------------
CREATE OR REPLACE PROCEDURE sp_upsert_book(
    IN p_book_id INT,
    IN p_isbn13 VARCHAR(20),
    IN p_title VARCHAR(500),
    IN p_subtitle VARCHAR(500),
    IN p_authors_csv TEXT,
    IN p_category_name VARCHAR(150),
    IN p_published_year INT,
    IN p_num_pages INT,
    IN p_thumbnail_url TEXT,
    IN p_description TEXT,
    IN p_user_id INT
)
LANGUAGE plpgsql
AS $$
DECLARE
    v_category_id INT;
    v_target_book_id INT;
    v_author_part TEXT;
    v_author_id INT;
    v_order INT := 1;
    v_owner_id INT;
    v_can_manage_all BOOLEAN := FALSE;
BEGIN
    SELECT r.can_manage_users INTO v_can_manage_all
    FROM users u JOIN roles r ON r.role_id = u.role_id
    WHERE u.user_id = p_user_id;

    -- 1. Kategori 3NF tablosunda yoksa ekle, varsa ID'sini al
    INSERT INTO categories (category_name)
    VALUES (COALESCE(NULLIF(TRIM(p_category_name), ''), 'Fiction'))
    ON CONFLICT (category_name) DO NOTHING;

    SELECT category_id INTO v_category_id
    FROM categories
    WHERE category_name = COALESCE(NULLIF(TRIM(p_category_name), ''), 'Fiction');

    -- 2. Kitap ekle veya güncelle
    IF p_book_id IS NULL OR p_book_id <= 0 THEN
        INSERT INTO books (
            isbn13, title, subtitle, category_id, thumbnail_url,
            description, published_year, num_pages,
            base_rating, base_ratings_count, average_rating, ratings_count, added_by_user_id
        )
        VALUES (
            NULLIF(TRIM(p_isbn13), ''),
            TRIM(p_title),
            NULLIF(TRIM(p_subtitle), ''),
            v_category_id,
            NULLIF(TRIM(p_thumbnail_url), ''),
            TRIM(p_description),
            p_published_year,
            COALESCE(p_num_pages, 200),
            4.20, 1, 4.20, 1, p_user_id
        )
        RETURNING book_id INTO v_target_book_id;
    ELSE
        SELECT added_by_user_id INTO v_owner_id FROM books WHERE book_id = p_book_id;
        IF COALESCE(v_can_manage_all, FALSE) = FALSE AND COALESCE(v_owner_id, -1) <> p_user_id THEN
            RAISE EXCEPTION 'Yetki Hatasi: Yazarlar yalnizca kendi kitaplarini guncelleyebilir!';
        END IF;

        UPDATE books
        SET isbn13 = COALESCE(NULLIF(TRIM(p_isbn13), ''), isbn13),
            title = TRIM(p_title),
            subtitle = NULLIF(TRIM(p_subtitle), ''),
            category_id = v_category_id,
            thumbnail_url = NULLIF(TRIM(p_thumbnail_url), ''),
            description = TRIM(p_description),
            published_year = p_published_year,
            num_pages = COALESCE(p_num_pages, num_pages)
        WHERE book_id = p_book_id;

        v_target_book_id := p_book_id;
        DELETE FROM book_authors WHERE book_id = v_target_book_id;
    END IF;

    -- 3. Yazarları (virgül veya noktalı virgülle ayrılmış) 3NF authors ve book_authors tablolarına işle
    FOR v_author_part IN
        SELECT TRIM(unnest(string_to_array(REPLACE(COALESCE(p_authors_csv, 'Bilinmeyen Yazar'), ';', ','), ',')))
    LOOP
        IF v_author_part <> '' THEN
            INSERT INTO authors (author_name)
            VALUES (v_author_part)
            ON CONFLICT (author_name) DO NOTHING;

            SELECT author_id INTO v_author_id
            FROM authors
            WHERE author_name = v_author_part;

            INSERT INTO book_authors (book_id, author_id, author_order)
            VALUES (v_target_book_id, v_author_id, v_order)
            ON CONFLICT (book_id, author_id) DO NOTHING;

            v_order := v_order + 1;
        END IF;
    END LOOP;
END;
$$;


-- ----------------------------------------------------------------------------
-- STORED FUNCTION 1: fn_get_todays_recommendations
-- Tasarım Defteri İsteri:
-- "Bugünün Önerileri => 'Kitaplığım'a eklenen son 5 kitap türüne göre
--  önceden okumadığı popüler kitapları öner."
-- ----------------------------------------------------------------------------
CREATE OR REPLACE FUNCTION fn_get_todays_recommendations(
    p_user_id INT,
    p_limit INT DEFAULT 5
)
RETURNS TABLE (
    book_id INT,
    title VARCHAR,
    authors_text TEXT,
    category_name VARCHAR,
    published_year INT,
    num_pages INT,
    average_rating NUMERIC,
    ratings_count INT,
    thumbnail_url TEXT,
    description TEXT
)
LANGUAGE plpgsql
AS $$
DECLARE
    v_has_shelf_categories BOOLEAN;
BEGIN
    -- Kullanıcının Kitaplığım'a (OKUDUM veya SU_AN_OKUYORUM) eklediği son 5 kitabın türü var mı kontrol et
    SELECT EXISTS (
        SELECT 1
        FROM user_books ub
        JOIN books b ON b.book_id = ub.book_id
        WHERE ub.user_id = p_user_id
          AND ub.reading_status IN ('OKUDUM', 'SU_AN_OKUYORUM')
          AND b.category_id IS NOT NULL
    ) INTO v_has_shelf_categories;

    IF v_has_shelf_categories THEN
        RETURN QUERY
        WITH last_5_shelf_books AS (
            SELECT b.category_id
            FROM user_books ub
            JOIN books b ON b.book_id = ub.book_id
            WHERE ub.user_id = p_user_id
              AND ub.reading_status IN ('OKUDUM', 'SU_AN_OKUYORUM')
              AND b.category_id IS NOT NULL
            ORDER BY ub.updated_at DESC
            LIMIT 5
        )
        SELECT
            v.book_id,
            v.title,
            v.authors_text,
            v.category_name,
            v.published_year,
            v.num_pages,
            v.average_rating,
            v.ratings_count,
            v.thumbnail_url,
            v.description
        FROM v_book_details v
        WHERE v.category_id IN (SELECT DISTINCT l5.category_id FROM last_5_shelf_books l5)
          AND NOT EXISTS (
              SELECT 1 FROM user_books ub2
              WHERE ub2.user_id = p_user_id
                AND ub2.book_id = v.book_id
                AND ub2.reading_status IN ('OKUDUM', 'SU_AN_OKUYORUM')
          )
        ORDER BY v.ratings_count DESC, v.average_rating DESC
        LIMIT p_limit;
    ELSE
        -- Kullanıcının kitaplığında henüz kitap yoksa en popüler okunmamış kitapları öner
        RETURN QUERY
        SELECT
            v.book_id,
            v.title,
            v.authors_text,
            v.category_name,
            v.published_year,
            v.num_pages,
            v.average_rating,
            v.ratings_count,
            v.thumbnail_url,
            v.description
        FROM v_book_details v
        WHERE NOT EXISTS (
            SELECT 1 FROM user_books ub2
            WHERE ub2.user_id = p_user_id
              AND ub2.book_id = v.book_id
              AND ub2.reading_status IN ('OKUDUM', 'SU_AN_OKUYORUM')
        )
        ORDER BY v.ratings_count DESC, v.average_rating DESC
        LIMIT p_limit;
    END IF;
END;
$$;


-- ----------------------------------------------------------------------------
-- STORED FUNCTION 2: fn_get_flashcard_recommendations
-- Tasarım Defteri İsteri:
-- "Öneri'dir => Tür, Yazar, Sene Aralığı filtrelerinde kullanıcının seçimlerine
--  göre öneri yap. Önerileri flashcard olarak getir."
-- ----------------------------------------------------------------------------
CREATE OR REPLACE FUNCTION fn_get_flashcard_recommendations(
    p_user_id INT,
    p_category_name VARCHAR DEFAULT NULL,
    p_author_query VARCHAR DEFAULT NULL,
    p_year_min INT DEFAULT 0,
    p_year_max INT DEFAULT 9999,
    p_limit INT DEFAULT 40
)
RETURNS TABLE (
    book_id INT,
    title VARCHAR,
    authors_text TEXT,
    category_name VARCHAR,
    published_year INT,
    num_pages INT,
    average_rating NUMERIC,
    ratings_count INT,
    thumbnail_url TEXT,
    description TEXT
)
LANGUAGE plpgsql
AS $$
BEGIN
    RETURN QUERY
    SELECT
        v.book_id,
        v.title,
        v.authors_text,
        v.category_name,
        v.published_year,
        v.num_pages,
        v.average_rating,
        v.ratings_count,
        v.thumbnail_url,
        v.description
    FROM v_book_details v
    WHERE (p_category_name IS NULL OR p_category_name = '' OR p_category_name = 'Tümü'
           OR LOWER(v.category_name) = LOWER(p_category_name))
      AND (p_author_query IS NULL OR p_author_query = '' OR p_author_query = 'Tümü'
           OR LOWER(v.authors_text) LIKE '%' || LOWER(TRIM(p_author_query)) || '%')
      AND (v.published_year BETWEEN COALESCE(p_year_min, 0) AND COALESCE(p_year_max, 9999))
      AND NOT EXISTS (
          SELECT 1 FROM user_books ub
          WHERE ub.user_id = p_user_id
            AND ub.book_id = v.book_id
            AND ub.reading_status IN ('OKUDUM', 'SU_AN_OKUYORUM', 'TBR')
      )
    ORDER BY v.average_rating DESC, v.ratings_count DESC
    LIMIT p_limit;
END;
$$;
