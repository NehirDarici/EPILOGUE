-- ============================================================================
-- EPILOGUE - VERİTABANI DERS PROJESİ (PostgreSQL / pgAdmin 4)
-- DOSYA 1: VERİTABANI ŞEMASI VE NORMALİZASYON (1NF, 2NF, 3NF)
-- ============================================================================
--
-- NORMALİZASYON AÇIKLAMASI (Rapor ve Sunum İçin):
--
-- 1. Ham Veri (Unnormalized Form - UNF):
--    - Ham kitap veri setinde (data.csv); 'authors' sütununda birden fazla yazar
--      noktalı virgülle birleştirilmiş halde ("Charles Osborne;Agatha Christie")
--      ve 'categories' sütununda tür isimleri tekrarlı metin olarak bulunmaktaydı.
--    - Ayrıca taslak kullanıcı yapısında Users(user_id, username, password, comments, quotations)
--      şeklinde çok değerli (multi-valued) yorum ve alıntı alanları yer almaktaydı.
--
-- 2. Birinci Normal Form (1NF - First Normal Form):
--    - Her hücre yalnızca atomik (bölünemez) tek bir değer içermelidir.
--    - Kitapların birden fazla yazarı 'authors' ve 'book_authors' tablolarına bölünerek
--      tekrarlayan/çoklu yazar grupları atomik hale getirildi.
--    - Kullanıcıların birden fazla yorumu ('epilogues' tablosu), alıntısı ('quotes' tablosu)
--      ve kitaplık durumları ('user_books' tablosu) ayrı tablolara ayrıştırıldı.
--
-- 3. İkinci Normal Form (2NF - Second Normal Form):
--    - 1NF sağlanmalı ve anahtar olmayan tüm nitelikler birincil anahtarın (Primary Key)
--      tamamına tam fonksiyonel bağımlı olmalıdır (Kısmi bağımlılık olmamalıdır).
--    - Çoka-çok ilişki tablosu olan 'book_authors(book_id, author_id)' içinde yazarın adı
--      veya kitabın başlığı tutulmayıp, yazar bilgileri 'authors(author_id, author_name)',
--      kitap bilgileri 'books(book_id, ...)' tablosunda tutulmuştur.
--
-- 4. Üçüncü Normal Form (3NF - Third Normal Form):
--    - 2NF sağlanmalı ve anahtar olmayan hiçbir nitelik başka bir anahtar olmayan
--      niteliğe geçişli (transitive) bağımlı olmamalıdır.
--    - Kitap tablosunda kategori adı yerine 'category_id' (Foreign Key) tutularak
--      kategori bilgileri 'categories(category_id, category_name)' tablosuna ayrılmıştır.
--    - Kullanıcılar tablosunda rol yetkileri ve rol açıklamaları yerine 'role_id' (Foreign Key)
--      tutularak kullanıcı tipleri 'roles(role_id, role_code, role_name, ...)' tablosuna
--      ayrılmıştır.
-- ============================================================================

SET client_encoding = 'UTF8';

-- Mevcut nesneleri güvenli sırayla temizle (Yeniden çalıştırılabilir yapı)
DROP VIEW IF EXISTS v_book_details CASCADE;
DROP TABLE IF EXISTS audit_logs CASCADE;
DROP TABLE IF EXISTS recent_views CASCADE;
DROP TABLE IF EXISTS quote_likes CASCADE;
DROP TABLE IF EXISTS quotes CASCADE;
DROP TABLE IF EXISTS epilogues CASCADE;
DROP TABLE IF EXISTS user_books CASCADE;
DROP TABLE IF EXISTS book_authors CASCADE;
DROP TABLE IF EXISTS books CASCADE;
DROP TABLE IF EXISTS authors CASCADE;
DROP TABLE IF EXISTS categories CASCADE;
DROP TABLE IF EXISTS users CASCADE;
DROP TABLE IF EXISTS roles CASCADE;

-- ============================================================================
-- 1. ROLES (Kullanıcı Tipleri Tablosu - 3NF)
-- İster: "En az 2 adet kullanıcı tipinizin bulunması gerekmektedir."
-- Uygulamada 3 farklı kullanıcı tipi bulunmaktadır:
--   1) OKUR         : Standart Okur (Kitaplık, TBR, Favori, Epilogue, Alıntı, Flashcard)
--   2) ONAYLI_YAZAR : Onaylı Yazar & Edebiyat Eleştirmeni (Ek olarak kendi kitabını/eserleri
--                     ekleyip düzenleyebilir ve incelemelerinde özel Yazar/Eleştirmen rozeti taşır)
--   3) BAS_KURATOR  : Baş Kütüphaneci / Admin (Tüm kitap, yazar, kategori, kullanıcı ve
--                     Epilogue/alıntı kayıtları üzerinde tam CRUD + Trigger log denetimi)
-- ============================================================================
CREATE TABLE roles (
    role_id SERIAL PRIMARY KEY,
    role_code VARCHAR(30) UNIQUE NOT NULL,
    role_name VARCHAR(80) NOT NULL,
    can_manage_books BOOLEAN NOT NULL DEFAULT FALSE,
    can_manage_users BOOLEAN NOT NULL DEFAULT FALSE,
    description TEXT
);

-- ============================================================================
-- 2. USERS (Kullanıcılar Tablosu - 3NF)
-- ============================================================================
CREATE TABLE users (
    user_id SERIAL PRIMARY KEY,
    username VARCHAR(50) UNIQUE NOT NULL,
    email VARCHAR(120) UNIQUE NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    role_id INT NOT NULL REFERENCES roles(role_id) ON UPDATE CASCADE,
    avatar_type VARCHAR(40) NOT NULL DEFAULT 'PIXEL_BOOKWORM',
    is_public BOOLEAN NOT NULL DEFAULT TRUE,
    bio VARCHAR(300) DEFAULT 'Epilogue kütüphanesi okuru.',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- ============================================================================
-- 3. CATEGORIES (Kitap Türleri Tablosu - 3NF)
-- ============================================================================
CREATE TABLE categories (
    category_id SERIAL PRIMARY KEY,
    category_name VARCHAR(150) UNIQUE NOT NULL
);

-- ============================================================================
-- 4. AUTHORS (Yazarlar Tablosu - 3NF)
-- ============================================================================
CREATE TABLE authors (
    author_id SERIAL PRIMARY KEY,
    author_name VARCHAR(250) UNIQUE NOT NULL
);

-- ============================================================================
-- 5. BOOKS (Kitaplar Tablosu - 3NF)
-- ============================================================================
CREATE TABLE books (
    book_id SERIAL PRIMARY KEY,
    isbn13 VARCHAR(20) UNIQUE,
    isbn10 VARCHAR(20),
    title VARCHAR(500) NOT NULL,
    subtitle VARCHAR(500),
    category_id INT REFERENCES categories(category_id) ON DELETE SET NULL,
    thumbnail_url TEXT,
    description TEXT,
    published_year INT,
    num_pages INT NOT NULL DEFAULT 0,
    base_rating NUMERIC(3,2) NOT NULL DEFAULT 0.00,
    base_ratings_count INT NOT NULL DEFAULT 0,
    average_rating NUMERIC(3,2) NOT NULL DEFAULT 0.00,
    ratings_count INT NOT NULL DEFAULT 0,
    added_by_user_id INT REFERENCES users(user_id) ON DELETE SET NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- ============================================================================
-- 6. BOOK_AUTHORS (Kitap - Yazar Çoka-Çok İlişki Tablosu - 1NF & 2NF)
-- ============================================================================
CREATE TABLE book_authors (
    book_id INT NOT NULL REFERENCES books(book_id) ON DELETE CASCADE,
    author_id INT NOT NULL REFERENCES authors(author_id) ON DELETE CASCADE,
    author_order INT NOT NULL DEFAULT 1,
    PRIMARY KEY (book_id, author_id)
);

-- ============================================================================
-- 7. USER_BOOKS (Kitaplığım, TBR ve Favorilerim Tablosu - 3NF)
-- reading_status değerleri:
--   'OKUDUM'         -> Kitaplığım sayfasında (Önceden okudukları)
--   'SU_AN_OKUYORUM' -> Kitaplığım sayfasında (Şu an okudukları)
--   'TBR'            -> TBR (Okumak İstediklerim) sayfasında
--   'YOK'            -> Yalnızca Favorilerim'de olup henüz rafa eklenmemişse
-- ============================================================================
CREATE TABLE user_books (
    user_book_id SERIAL PRIMARY KEY,
    user_id INT NOT NULL REFERENCES users(user_id) ON DELETE CASCADE,
    book_id INT NOT NULL REFERENCES books(book_id) ON DELETE CASCADE,
    reading_status VARCHAR(25) NOT NULL DEFAULT 'YOK'
        CHECK (reading_status IN ('OKUDUM', 'SU_AN_OKUYORUM', 'TBR', 'YOK')),
    is_favorite BOOLEAN NOT NULL DEFAULT FALSE,
    added_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE (user_id, book_id)
);

-- ============================================================================
-- 8. EPILOGUES ('Epilogue' / Yorumlarım ve Puanlar Tablosu - 3NF)
-- İster: "'YORUMLARIM' kısmının adı her yerde 'Epilogue' olarak değiştirilecek."
-- ============================================================================
CREATE TABLE epilogues (
    epilogue_id SERIAL PRIMARY KEY,
    user_id INT NOT NULL REFERENCES users(user_id) ON DELETE CASCADE,
    book_id INT NOT NULL REFERENCES books(book_id) ON DELETE CASCADE,
    rating INT NOT NULL CHECK (rating BETWEEN 1 AND 5),
    epilogue_text TEXT NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE (user_id, book_id)
);

-- ============================================================================
-- 9. QUOTES (Alıntılarım Tablosu - 3NF)
-- ============================================================================
CREATE TABLE quotes (
    quote_id SERIAL PRIMARY KEY,
    user_id INT NOT NULL REFERENCES users(user_id) ON DELETE CASCADE,
    book_id INT NOT NULL REFERENCES books(book_id) ON DELETE CASCADE,
    quote_text TEXT NOT NULL,
    like_count INT NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- ============================================================================
-- 10. QUOTE_LIKES (Alıntı Beğenileri Tablosu - 3NF)
-- Kitap sayfasında "Diğer kullanıcıların kendi sayfalarına eklediği kitap
-- alıntılarının en popüler 3 tanesi"ni belirlemek için kullanılır.
-- ============================================================================
CREATE TABLE quote_likes (
    user_id INT NOT NULL REFERENCES users(user_id) ON DELETE CASCADE,
    quote_id INT NOT NULL REFERENCES quotes(quote_id) ON DELETE CASCADE,
    liked_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (user_id, quote_id)
);

-- ============================================================================
-- 11. RECENT_VIEWS (Son Baktıkların Tablosu - 3NF)
-- Kütüphane ana sayfasındaki "Son Baktıkların" bölümünü besler.
-- ============================================================================
CREATE TABLE recent_views (
    view_id SERIAL PRIMARY KEY,
    user_id INT NOT NULL REFERENCES users(user_id) ON DELETE CASCADE,
    book_id INT NOT NULL REFERENCES books(book_id) ON DELETE CASCADE,
    viewed_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE (user_id, book_id)
);

-- ============================================================================
-- 12. AUDIT_LOGS (Trigger Denetim Kayıtları Tablosu - 3NF)
-- Trigger'ların yaptığı otomatik işlemleri kaydetmek ve arayüzde göstermek için.
-- ============================================================================
CREATE TABLE audit_logs (
    log_id SERIAL PRIMARY KEY,
    table_name VARCHAR(50) NOT NULL,
    operation_type VARCHAR(20) NOT NULL,
    record_summary TEXT NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- ============================================================================
-- PERFORMANS İNDEKSLERİ
-- ============================================================================
CREATE INDEX idx_books_title ON books (LOWER(title));
CREATE INDEX idx_books_category ON books (category_id);
CREATE INDEX idx_books_year ON books (published_year);
CREATE INDEX idx_books_rating ON books (average_rating DESC, ratings_count DESC);
CREATE INDEX idx_authors_name ON authors (LOWER(author_name));
CREATE INDEX idx_categories_name ON categories (LOWER(category_name));
CREATE INDEX idx_user_books_user_status ON user_books (user_id, reading_status);
CREATE INDEX idx_epilogues_book ON epilogues (book_id);
CREATE INDEX idx_epilogues_user ON epilogues (user_id);
CREATE INDEX idx_quotes_book_likes ON quotes (book_id, like_count DESC);
CREATE INDEX idx_quotes_user ON quotes (user_id);
CREATE INDEX idx_recent_views_user_time ON recent_views (user_id, viewed_at DESC);

-- ============================================================================
-- YARDIMCI GÖRÜNÜM (VIEW): v_book_details
-- Normalize edilmiş books, categories ve authors tablolarını birleştirerek
-- kitap detaylarını tek sorguda kolayca okumayı sağlar.
-- ============================================================================
CREATE OR REPLACE VIEW v_book_details AS
SELECT
    b.book_id,
    b.isbn13,
    b.isbn10,
    b.title,
    b.subtitle,
    b.category_id,
    COALESCE(c.category_name, 'Genel Edebiyat') AS category_name,
    COALESCE(
        STRING_AGG(a.author_name, ', ' ORDER BY ba.author_order),
        'Bilinmeyen Yazar'
    ) AS authors_text,
    b.thumbnail_url,
    COALESCE(NULLIF(b.description, ''), 'Bu kitap için henüz bir özet girilmemiştir.') AS description,
    COALESCE(b.published_year, 2000) AS published_year,
    COALESCE(b.num_pages, 0) AS num_pages,
    b.base_rating,
    b.base_ratings_count,
    b.average_rating,
    b.ratings_count,
    b.added_by_user_id,
    b.created_at
FROM books b
LEFT JOIN categories c ON c.category_id = b.category_id
LEFT JOIN book_authors ba ON ba.book_id = b.book_id
LEFT JOIN authors a ON a.author_id = ba.author_id
GROUP BY
    b.book_id,
    b.isbn13,
    b.isbn10,
    b.title,
    b.subtitle,
    b.category_id,
    c.category_name,
    b.thumbnail_url,
    b.description,
    b.published_year,
    b.num_pages,
    b.base_rating,
    b.base_ratings_count,
    b.average_rating,
    b.ratings_count,
    b.added_by_user_id,
    b.created_at;
