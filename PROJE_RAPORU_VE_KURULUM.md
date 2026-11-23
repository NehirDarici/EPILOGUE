# EPILOGUE — Sosyal Kütüphane ve Kitap İnceleme Platformu
**Veritabanı Ders Projesi (Java Swing + PostgreSQL / pgAdmin 4)**

---

## 1. Proje Özeti ve Tasarım Özellikleri
- **Uygulama Adı:** `EPILOGUE` (Goodreads ilhamlı sosyal kütüphane, kitap takip, flashcard öneri ve inceleme platformu)
- **Renk Paleti & Görsel Stil:** Yeşil (`#1B4332`, `#2D6A4F`, `#40916C`, `#D8F3DC`) ve Beyaz (`#FFFFFF`) renk paleti.
- **Avatarlar:** Java 2D ile piksel piksel çizilen **8 farklı Pixel Art Avatar** (`PIXEL_ELF`, `PIXEL_MAGE`, `PIXEL_OWL`, `PIXEL_CAT`, `PIXEL_KNIGHT`, `PIXEL_BOOKWORM`, `PIXEL_COFFEE`, `PIXEL_DETECTIVE`).
- **Terminoloji:** Kullanıcı yorum ve puanlama bölümünün adı uygulamanın ve veritabanının her yerinde **`Epilogue`** olarak adlandırılmıştır.

---

## 2. Veritabanı Ders İsterlerinin Karşılanması

### A. Kullanıcı Tipleri (En Az 2 Kullanıcı Tipi İsteri)
Projede **`roles`** tablosunda tanımlı **3 farklı kullanıcı tipi** bulunmaktadır:
1. **`OKUR` (Standart Okur):**
   - Kitapları inceleyebilir, **Bugünün Önerileri** ve **Öneri'dir (Flashcard)** sistemini kullanabilir, **Kitaplığım** (`Okudum` / `Şu An Okuyorum`), **TBR**, **Favorilerim** listelerini yönetebilir, kitaplara **Epilogue** (yorum & puan) ve **Alıntılarım** ekleyebilir, diğer `Public` okurların `Kitaplığım` profillerini görüntüleyebilir.
2. **`ONAYLI_YAZAR` (Onaylı Yazar & Edebiyat Eleştirmeni):**
   - Okur yetkilerine ek olarak isminin yanında **`[✦ Onaylı Yazar & Eleştirmen]`** rozeti taşır, kitap sayfalarındaki Epilogue incelemeleri yeşil vurguyla üstte listelenir ve sol menüdeki **`🛠️ Kitap Yönetimi (CRUD)`** ekranına erişerek sisteme yeni kitap ekleyebilir veya mevcut kitapları güncelleyebilir.
3. **`BAS_KURATOR` (Baş Kütüphaneci / Sistem Yöneticisi - Admin):**
   - Tüm yetkilere ek olarak **`🛡️ Baş Küratör & DB Paneli`** ekranına erişir; tüm **Kullanıcılar**, **Kitaplar**, **Epilogue** incelemeleri ve **Alıntılar** üzerinde tam **CRUD** yetkisine sahiptir ve **Trigger Denetim Kayıtları (`audit_logs`)** ile **3NF Normalizasyon İstatistikleri** ekranını görüntüler.

| Demo Kullanıcı Adı | Şifre | Kullanıcı Tipi (Rol) | Profil Gizliliği |
| :--- | :--- | :--- | :--- |
| `nehir` | `Epilogue1!` | `OKUR` (Standart Okur) | `Public` (Herkese Açık) |
| `yazar_eren` | `Epilogue1!` | `ONAYLI_YAZAR` (Onaylı Yazar & Eleştirmen) | `Public` (Herkese Açık) |
| `admin` | `Epilogue1!` | `BAS_KURATOR` (Baş Kütüphaneci / Admin) | `Public` (Herkese Açık) |
| `zeynep` | `Epilogue1!` | `OKUR` (Standart Okur) | `Public` (Search Box test hesabı) |
| `gizli_okur` | `Epilogue1!` | `OKUR` (Standart Okur) | `Private` (Gizli profil test hesabı) |

---

### B. Normalizasyon (1NF, 2NF, 3NF) Uygulaması
Ham `data.csv` kitap veri seti (6.810 kitap) ve taslak kullanıcı şeması **3. Normal Forma (3NF)** normalize edilerek **12 ilişkisel tabloya** ayrıştırılmıştır:
1. **1NF (Birinci Normal Form):**
   - Ham `data.csv` dosyasındaki `authors` sütununda noktalı virgülle birleştirilmiş çoklu yazarlar (`"Charles Osborne;Agatha Christie"`) atomik hale getirilerek `authors` (4.482 tekil yazar) ve `book_authors` (8.377 kitap-yazar eşleşmesi) tablolarına ayrıştırılmıştır.
   - Kullanıcıların birden fazla yorumu (`epilogues`), alıntısı (`quotes`) ve kitaplık kaydı (`user_books`) `users` tablosundan ayrılarak atomik satırlara dönüştürülmüştür.
2. **2NF (İkinci Normal Form):**
   - Çoka-çok (`M:N`) ilişki tabloları olan `book_authors(book_id, author_id)` ve `quote_likes(user_id, quote_id)` tablolarında birincil anahtarın yalnızca bir parçasına bağımlı olan kısmi bağımlılıklar kaldırılmıştır.
3. **3NF (Üçüncü Normal Form):**
   - `books` tablosunda tekrarlayan tür/kategori metinleri `categories(category_id, category_name)` (569 tekil kategori) tablosuna taşınarak geçişli bağımlılık (`book_id -> category_id -> category_name`) giderilmiştir.
   - `users` tablosunda kullanıcı tipi yetkileri `roles(role_id, role_code, role_name, can_manage_books, can_manage_users)` tablosuna ayrılmıştır.

---

### C. En Az 3 Nesne İçin CRUD (Ekleme, Listeleme, Güncelleme, Silme) İşlemleri
Uygulama arayüzünden **5 farklı nesne** üzerinde tam CRUD yapılabilmektedir:
1. **Kullanıcılar (`users`):** Kayıt Ol (`Create`), Kullanıcı Arama & Admin Kullanıcı Tablosu (`Read`), Şifre Sıfırlama / Profil & Pixel Avatar Güncelleme / Rol Güncelleme (`Update`), Kullanıcı Silme (`Delete`).
2. **Kitaplar, Yazarlar ve Türler (`books`, `authors`, `categories`):** Kitap Yönetimi ekranından Yeni Kitap Ekleme (`Create`), Kitap Arama & Detay Görüntüleme (`Read`), Kitap Bilgisi Güncelleme (`Update`), Kitap Silme (`Delete`).
3. **Epilogue (`epilogues`):** Kitaba Epilogue & Puan Ekleme (`Create`), Kitap sayfasında ve `Epilogue` sayfasında Listeleme (`Read`), Epilogue metni ve puanı Düzenleme (`Update`), Epilogue Silme (`Delete`).
4. **Alıntılarım (`quotes`):** Kitap seçip manuel Alıntı Ekleme (`Create`), `Alıntılarım` sayfasında ve Kitap sayfasında En Popüler 3 Alıntı olarak Listeleme (`Read`), Alıntı Düzenleme ve Beğenme (`Update`), Alıntı Silme (`Delete`).
5. **Kitaplığım / TBR / Favorilerim (`user_books`):** Okudum / Şu An Okuyorum / TBR / Favori Ekleme (`Create`), İlgili sayfalarda Listeleme (`Read`), Okuma Statüsü Değiştirme (`Update`), Kitaplığımdan / TBR'den / Favoriler'den Kaldırma (`Delete`).

---

### D. Stored Procedure (Saklı Yordam) ve Function Uygulamaları (`sql/02_procedures_and_triggers.sql`)
1. **`sp_register_user`**: Yeni kullanıcı kaydı oluşturur.
2. **`sp_reset_password`**: "Şifremi Unuttum" ekranından şifre günceller.
3. **`sp_save_epilogue`**: Kitaba Epilogue (yorum ve puan) ekler veya günceller.
4. **`sp_set_reading_status`**: `Okudum`, `Şu An Okuyorum`, `TBR` ve `Kitaplığımdan Kaldır` işlemlerini yönetir.
5. **`sp_toggle_favorite`**: Kitabı `Favorilerim` listesine ekler veya çıkarır.
6. **`sp_record_book_view`**: Görüntülenen kitabı `Son Baktıkların` (`recent_views`) tablosuna kaydeder.
7. **`sp_upsert_book`**: 3NF kurallarına uygun olarak (`categories`, `authors`, `books`, `book_authors`) yeni kitap ekler veya günceller.
8. **`fn_get_todays_recommendations(p_user_id, p_limit)`**: Kullanıcının `'Kitaplığım'`a eklediği son 5 kitabın türüne göre önceden okumadığı popüler kitapları önerir (**Bugünün Önerileri**).
9. **`fn_get_flashcard_recommendations(...)`**: Tür, Yazar ve Sene Aralığı filtrelerine göre okunmamış kitapları **Öneri'dir (Flashcard)** destesi olarak getirir.

---

### E. Trigger (Tetikleyici) Uygulamaları (`sql/02_procedures_and_triggers.sql`)
1. **`trg_epilogue_rating_sync` (`AFTER INSERT OR UPDATE OR DELETE ON epilogues`):**
   - Bir kitaba Epilogue eklendiğinde, düzenlendiğinde veya silindiğinde `books` tablosundaki `average_rating` (Genel Puan) ve `ratings_count` değerlerini otomatik olarak yeniden hesaplar.
2. **`trg_quote_likes_sync` (`AFTER INSERT OR DELETE ON quote_likes`):**
   - Bir alıntı beğenildiğinde `quotes.like_count` değerini otomatik günceller (Kitap sayfasındaki **En Popüler 3 Alıntı** sıralamasını belirler).
3. **`trg_user_books_timestamp` & `trg_epilogues_timestamp` (`BEFORE UPDATE`):**
   - Kayıt güncellemelerinde `updated_at` zaman damgasını otomatik günceller.
4. **`trg_audit_users`, `trg_audit_epilogues`, `trg_audit_quotes` (`AFTER INSERT OR UPDATE OR DELETE`):**
   - Yapılan CRUD işlemlerini `audit_logs` tablosuna otomatik olarak yazar.

---

## 3. Çalıştırma ve pgAdmin 4 Kurulum Rehberi

### Yöntem 1: Tek Tıkla Otomatik Kurulum ve Çalıştırma (Önerilen)
1. Klasör içindeki **`run_epilogue.bat`** dosyasına çift tıklayın.
2. İlk açılışta PostgreSQL (`postgres` kullanıcısı) şifrenizi soran pencere açılırsa pgAdmin 4 / PostgreSQL şifrenizi girip **"Bağlan ve Veritabanını Otomatik Kur"** butonuna tıklayın.
3. Uygulama otomatik olarak `epilogue_db` veritabanını oluşturacak, tüm SQL dosyalarını (`01`, `02`, `03`, `04`) ve `data.csv`'den dönüştürülen **6.826 kitabı** 3-5 saniye içinde yükleyip Giriş Ekranını açacaktır.

### Yöntem 2: pgAdmin 4 Üzerinden Manuel SQL Çalıştırma
1. **pgAdmin 4** uygulamasını açın, `Databases` üzerinde sağ tıklayıp `Create -> Database...` seçin ve adına **`epilogue_db`** yazıp kaydedin.
2. `epilogue_db` üzerinde sağ tıklayıp **`Query Tool`** açın.
3. `sql/epilogue_pgadmin_full_setup.sql` dosyasını (veya sırasıyla `01_schema_and_normalization.sql`, `02_procedures_and_triggers.sql`, `03_books_dataset.sql`, `04_seed_data.sql` dosyalarını) açıp **Execute (F5)** tuşuna basın.
4. `db.properties` dosyasındaki `db.password` alanına PostgreSQL şifrenizi yazıp `run_epilogue.bat` (veya IDE üzerinden `com.epilogue.Main`) sınıfını çalıştırın.
