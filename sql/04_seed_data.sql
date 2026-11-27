-- ============================================================================
-- EPILOGUE - VERİTABANI DERS PROJESİ (PostgreSQL / pgAdmin 4)
-- DOSYA 4: KULLANICI TİPLERİ, ÖRNEK KULLANICILAR, EPILOGUE VE ALINTI VERİLERİ
-- ============================================================================

SET client_encoding = 'UTF8';

-- ----------------------------------------------------------------------------
-- 1. KULLANICI TİPLERİ (ROLES)
-- İster: "En az 2 adet kullanıcı tipinizin bulunması gerekmektedir."
-- ----------------------------------------------------------------------------
INSERT INTO roles (role_id, role_code, role_name, can_manage_books, can_manage_users, description) VALUES
(1, 'OKUR', 'Okur (Standart Kullanıcı)', FALSE, FALSE,
 'Kitaplığı yönetir, TBR ve Favori listeleri oluşturur, kitaplara Epilogue (yorum/puan) ve Alıntı ekler, Flashcard öneri sistemini kullanır.'),
(2, 'ONAYLI_YAZAR', 'Onaylı Yazar & Edebiyat Eleştirmeni', TRUE, FALSE,
 'Okur yetkilerine ek olarak Yazar & Küratör Stüdyosu üzerinden sisteme yeni kitap ekleyebilir, kendi eserlerini güncelleyebilir ve Epilogue incelemelerinde Onaylı Yazar/Eleştirmen rozeti taşır.'),
(3, 'BAS_KURATOR', 'Baş Kütüphaneci (Sistem Yöneticisi / Admin)', TRUE, TRUE,
 'Sistemdeki tüm kitaplar, yazarlar, türler, kullanıcılar, Epilogue yorumları ve alıntılar üzerinde tam CRUD yetkisine ve Trigger denetim kayıtları (Audit Logs) ekranına sahiptir.')
ON CONFLICT (role_id) DO NOTHING;

SELECT setval('roles_role_id_seq', (SELECT COALESCE(MAX(role_id), 1) FROM roles));

-- ----------------------------------------------------------------------------
-- 2. ÖRNEK KULLANICILAR (Şifre kriterlerine uygun örnek şifre: Epilogue1!)
-- Şifre Kriterleri: En az 8 karakter, 1 büyük harf, 1 küçük harf, 1 rakam, 1 özel karakter
-- ----------------------------------------------------------------------------
INSERT INTO users (user_id, username, email, password_hash, role_id, avatar_type, is_public, bio) VALUES
(1, 'nehir', 'nehir@epilogue.app', 'Epilogue1!', 1, 'PIXEL_ELF', TRUE, 'Fantastik edebiyat, gizem ve modern klasikler okuru.'),
(2, 'yazar_eren', 'eren@epilogue.app', 'Epilogue1!', 2, 'PIXEL_MAGE', TRUE, 'Onaylı Yazar & Edebiyat Eleştirmeni. Bilimkurgu ve dünya edebiyatı incelemeleri.'),
(3, 'admin', 'admin@epilogue.app', 'Epilogue1!', 3, 'PIXEL_OWL', TRUE, 'EPILOGUE Baş Kütüphanecisi ve Veritabanı Yöneticisi.'),
(4, 'zeynep', 'zeynep@epilogue.app', 'Epilogue1!', 1, 'PIXEL_CAT', TRUE, 'Polisiye ve Agatha Christie koleksiyoneri. (Public Profil)'),
(5, 'gizli_okur', 'gizli@epilogue.app', 'Epilogue1!', 1, 'PIXEL_KNIGHT', FALSE, 'Kendi halinde gizli kütüphane. (Private Profil)')
ON CONFLICT (user_id) DO NOTHING;

SELECT setval('users_user_id_seq', (SELECT COALESCE(MAX(user_id), 1) FROM users));

-- Yazar (yazar_eren - user_id = 2) kendi kitaplarını güncelleyebilmesi için yalnızca yazar_eren'e ait kitaplar
CALL sp_upsert_book(NULL, '9786050000011', 'Zümrüt Kütüphanenin Sırrı', 'Bir Epilogue Romanı', 'yazar_eren', 'Fantasy fiction', 2024, 340, NULL, 'Asırlık bir kütüphanenin gizli raflarında unutulmuş el yazmalarının peşinde sürükleyici bir serüven.', 2);
CALL sp_upsert_book(NULL, '9786050000028', 'Sonsözün İzinde', NULL, 'yazar_eren', 'Fiction', 2023, 280, NULL, 'Okunan her kitabın insan ruhunda bıraktığı izleri ve yeni başlangıçları anlatan modern bir roman.', 2);
CALL sp_upsert_book(NULL, '9786050000035', 'Geceyarısı Okurları', NULL, 'yazar_eren', 'Detective and mystery stories', 2025, 312, NULL, 'Her gece aynı saatte kütüphanede buluşan gizemli bir okuma kulübünün çözdüğü edebi sırlar.', 2);

-- ----------------------------------------------------------------------------
-- 3. KİTAPLIĞIM, TBR VE FAVORİLERİM ÖRNEK KAYITLARI (user_books)
-- ----------------------------------------------------------------------------
INSERT INTO user_books (user_id, book_id, reading_status, is_favorite) VALUES
-- nehir (user_id = 1) Kitaplığım (OKUDUM ve SU_AN_OKUYORUM), TBR ve Favorilerim
(1, 1, 'OKUDUM', TRUE),
(1, 2, 'OKUDUM', FALSE),
(1, 5, 'OKUDUM', TRUE),
(1, 12, 'SU_AN_OKUYORUM', TRUE),
(1, 16, 'SU_AN_OKUYORUM', FALSE),
(1, 23, 'OKUDUM', FALSE),
(1, 26, 'TBR', FALSE),
(1, 29, 'TBR', TRUE),
(1, 6811, 'OKUDUM', TRUE),
(1, 6813, 'SU_AN_OKUYORUM', TRUE),
(1, 6815, 'TBR', FALSE),
-- yazar_eren (user_id = 2)
(2, 1, 'OKUDUM', TRUE),
(2, 6, 'OKUDUM', TRUE),
(2, 12, 'OKUDUM', FALSE),
(2, 27, 'SU_AN_OKUYORUM', TRUE),
(2, 6811, 'OKUDUM', TRUE),
(2, 6812, 'SU_AN_OKUYORUM', FALSE),
-- admin (user_id = 3)
(3, 2, 'OKUDUM', TRUE),
(3, 7, 'OKUDUM', FALSE),
(3, 14, 'SU_AN_OKUYORUM', TRUE),
(3, 6817, 'TBR', FALSE),
-- zeynep (user_id = 4 - Public profil araması için)
(4, 2, 'OKUDUM', TRUE),
(4, 7, 'OKUDUM', TRUE),
(4, 18, 'SU_AN_OKUYORUM', FALSE),
(4, 26, 'OKUDUM', TRUE),
(4, 6819, 'SU_AN_OKUYORUM', TRUE),
-- gizli_okur (user_id = 5 - Private profil araması için)
(5, 3, 'OKUDUM', TRUE),
(5, 9, 'SU_AN_OKUYORUM', FALSE)
ON CONFLICT (user_id, book_id) DO NOTHING;

-- ----------------------------------------------------------------------------
-- 4. EPILOGUE (YORUMLAR VE PUANLAR) ÖRNEK KAYITLARI
-- Not: Bu INSERT işlemleri trg_epilogue_rating_sync Trigger'ını otomatik tetikler!
-- ----------------------------------------------------------------------------
INSERT INTO epilogues (user_id, book_id, rating, epilogue_text) VALUES
(1, 1, 5, 'Gilead, kuşaklar arası bağları ve dingin bir kasaba atmosferini şiirsel bir dille anlatan unutulmaz bir roman.'),
(2, 1, 4, '[Eleştirmen İncelemesi] Marilynne Robinson''un anlatı ritmi ve karakter derinliği modern Amerikan edebiyatının zirvelerinden biri.'),
(4, 2, 5, 'Agatha Christie''nin tiyatro oyunundan uyarlanan bu eseri tam bir klasik kapalı oda gizemi. Son sayfasına kadar merak uyandırıyor!'),
(1, 2, 4, 'Kurgusu çok akıcı, Clarissa karakterinin iç sesleri oldukça eğlenceliydi.'),
(2, 5, 5, '[Eleştirmen İncelemesi] C.S. Lewis sevgi kavramını dört temel boyutta felsefi ve insani açıdan ustalıkla inceliyor.'),
(1, 12, 5, 'Robin Hobb''un Farseer serisine başlangıç kitabı. FitzChivalry''nin büyüme hikayesi fantastik edebiyat sevenler için eşsiz.'),
(2, 6811, 5, '[Eleştirmen İncelemesi] Andy Weir, Project Hail Mary ile hem bilimsel tutarlılığı hem de dostluk temasını muazzam bir kurguyla birleştirmiş.'),
(1, 6811, 5, 'Son yıllarda okuduğum en sürükleyici bilimkurgu! Rocky karakterini unutmak imkansız.'),
(1, 6813, 5, 'Ejderhalar, akademi atmosferi ve yüksek temposuyla elimden bırakamadığım bir fantastik roman oldu.'),
(4, 26, 5, 'Miss Marple öykülerinin tamamını tek ciltte okumak harika bir deneyimdi.')
ON CONFLICT (user_id, book_id) DO NOTHING;

-- ----------------------------------------------------------------------------
-- 5. ALINTILARIM (QUOTES) VE ALINTI BEĞENİLERİ (QUOTE_LIKES)
-- Kitap sayfasında "En Popüler 3 Alıntı" olarak sıralanır.
-- ----------------------------------------------------------------------------
INSERT INTO quotes (quote_id, user_id, book_id, quote_text) VALUES
(1, 1, 1, 'Yaşamın en küçük ayrıntılarında bile gizli bir güzellik, mizah ve hakikat vardır.'),
(2, 2, 1, 'Bazı mektuplar yalnızca gelecekte okunmak üzere, kalbin en sessiz köşesinden yazılır.'),
(3, 4, 1, 'Hatıralar, insanın zamanla kurduğu en zarif köprüdür.'),
(4, 3, 1, 'Affetmek, geçmişi değiştirmese de geleceğin kapısını aralar.'),
(5, 4, 2, 'Bir kütüphanede beklenmedik bir sırla karşılaşmak, her dedektiflik öyküsünün kalbidir.'),
(6, 1, 2, 'Gerçek her zaman göz önündedir; önemli olan doğru soruyu sormaktır.'),
(7, 1, 12, 'Bir suikastçının en büyük silahı hançeri değil, sabrı ve gözlem gücüdür.'),
(8, 2, 5, 'Dostluk, iki insanın aynı hakikati birlikte keşfetmesiyle başlar.'),
(9, 1, 6811, 'Bilim, bilinmeyenin karanlığında yakılan en parlak fenerdir.'),
(10, 2, 6811, 'Umut olduğu sürece en imkansız yörünge bile hesaplanabilir.'),
(11, 4, 6811, 'Kainatın öbür ucunda bile olsan, yalnız olmadığını bilmek her şeyi değiştirir.'),
(12, 1, 6813, 'Bir ejderha binicisi korkusunu yok etmez, onu kanatlarının rüzgarına dönüştürür.')
ON CONFLICT (quote_id) DO NOTHING;

SELECT setval('quotes_quote_id_seq', (SELECT COALESCE(MAX(quote_id), 1) FROM quotes));

-- Alıntı beğenileri (trg_quote_likes_sync Trigger'ını tetikleyerek like_count değerlerini günceller)
INSERT INTO quote_likes (user_id, quote_id) VALUES
(1, 1), (2, 1), (3, 1), (4, 1),
(1, 2), (3, 2), (4, 2),
(1, 3), (2, 3),
(2, 4),
(1, 5), (2, 5), (3, 5),
(4, 6), (2, 6),
(1, 7), (2, 7), (3, 7),
(1, 9), (2, 9), (3, 9), (4, 9),
(1, 10), (3, 10), (4, 10),
(1, 11), (2, 11),
(1, 12), (2, 12), (4, 12)
ON CONFLICT (user_id, quote_id) DO NOTHING;

-- ----------------------------------------------------------------------------
-- 6. SON BAKTIKLARIN (RECENT_VIEWS)
-- ----------------------------------------------------------------------------
INSERT INTO recent_views (user_id, book_id, viewed_at) VALUES
(1, 6811, CURRENT_TIMESTAMP - INTERVAL '5 minutes'),
(1, 6813, CURRENT_TIMESTAMP - INTERVAL '15 minutes'),
(1, 12, CURRENT_TIMESTAMP - INTERVAL '30 minutes'),
(1, 2, CURRENT_TIMESTAMP - INTERVAL '1 hour'),
(1, 1, CURRENT_TIMESTAMP - INTERVAL '2 hours'),
(2, 6811, CURRENT_TIMESTAMP - INTERVAL '10 minutes'),
(2, 5, CURRENT_TIMESTAMP - INTERVAL '25 minutes'),
(3, 2, CURRENT_TIMESTAMP - INTERVAL '20 minutes')
ON CONFLICT (user_id, book_id) DO NOTHING;
