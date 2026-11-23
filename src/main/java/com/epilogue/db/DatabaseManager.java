package com.epilogue.db;

import com.epilogue.model.Models.*;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.*;
import java.util.*;
import java.util.function.Consumer;

public class DatabaseManager {

    private static final String DEFAULT_PROJECT_DIR = "C:\\Users\\nehir\\OneDrive\\Masaüstü\\EPILOGUE";

    private String host = "localhost";
    private String port = "5432";
    private String dbName = "EPILOGUE";
    private String user = "postgres";
    private String password = "postgres";

    public DatabaseManager() {
        loadProperties();
    }

    public Path resolveProjectFile(String relativePath) {
        Path p1 = Paths.get(relativePath);
        if (Files.exists(p1)) return p1.toAbsolutePath();
        Path p2 = Paths.get(DEFAULT_PROJECT_DIR, relativePath);
        return p2;
    }

    public void loadProperties() {
        Path propPath = resolveProjectFile("db.properties");
        if (Files.exists(propPath)) {
            Properties props = new Properties();
            try (InputStream in = Files.newInputStream(propPath)) {
                props.load(new InputStreamReader(in, StandardCharsets.UTF_8));
                host = props.getProperty("db.host", host).trim();
                port = props.getProperty("db.port", port).trim();
                dbName = props.getProperty("db.name", dbName).trim();
                user = props.getProperty("db.user", user).trim();
                password = props.getProperty("db.password", password);
            } catch (Exception ignored) {
            }
        }
    }

    public void saveProperties(String newHost, String newPort, String newDbName, String newUser, String newPassword) {
        this.host = newHost.trim();
        this.port = newPort.trim();
        this.dbName = newDbName.trim();
        this.user = newUser.trim();
        this.password = newPassword;

        Path propPath = resolveProjectFile("db.properties");
        Properties props = new Properties();
        props.setProperty("db.host", this.host);
        props.setProperty("db.port", this.port);
        props.setProperty("db.name", this.dbName);
        props.setProperty("db.user", this.user);
        props.setProperty("db.password", this.password);
        try (OutputStream out = Files.newOutputStream(propPath)) {
            props.store(new OutputStreamWriter(out, StandardCharsets.UTF_8), "EPILOGUE PostgreSQL Connection Settings");
        } catch (Exception ignored) {
        }
    }

    public String getHost() { return host; }
    public String getPort() { return port; }
    public String getDbName() { return dbName; }
    public String getUser() { return user; }
    public String getPassword() { return password; }

    public Connection getConnection() throws SQLException {
        String url = "jdbc:postgresql://" + host + ":" + port + "/" + dbName;
        return DriverManager.getConnection(url, user, password);
    }

    public Connection getServerConnection() throws SQLException {
        String url = "jdbc:postgresql://" + host + ":" + port + "/postgres";
        return DriverManager.getConnection(url, user, password);
    }

    public boolean canConnectToServer() {
        try (Connection conn = getServerConnection()) {
            return conn != null && !conn.isClosed();
        } catch (SQLException e) {
            try (Connection conn2 = getConnection()) {
                return conn2 != null && !conn2.isClosed();
            } catch (SQLException e2) {
                return false;
            }
        }
    }

    public boolean isDatabaseInitialized() {
        try (Connection conn = getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM books")) {
            if (rs.next()) {
                return rs.getInt(1) > 100;
            }
        } catch (SQLException e) {
            return false;
        }
        return false;
    }

    // Veritabanı (epilogue_db) yoksa oluşturur ve SQL dosyalarını (Şema, Stored Procedure, Trigger, 6800+ Kitap Dataseti, Seed Data) çalıştırır
    public void ensureDatabaseAndSchemaSetup(Consumer<String> progressCallback) throws Exception {
        if (progressCallback != null) progressCallback.accept("PostgreSQL sunucusuna bağlanılıyor...");

        boolean dbExists = false;
        try (Connection serverConn = getServerConnection();
             PreparedStatement ps = serverConn.prepareStatement("SELECT 1 FROM pg_database WHERE datname = ?")) {
            ps.setString(1, dbName);
            try (ResultSet rs = ps.executeQuery()) {
                dbExists = rs.next();
            }
            if (!dbExists) {
                if (progressCallback != null) progressCallback.accept("'" + dbName + "' veritabanı oluşturuluyor...");
                try (Statement st = serverConn.createStatement()) {
                    st.executeUpdate("CREATE DATABASE \"" + dbName + "\" ENCODING 'UTF8'");
                }
            }
        }

        if (isDatabaseInitialized()) {
            if (progressCallback != null) progressCallback.accept("Veritabanı ve kitap veri seti hazır!");
            return;
        }

        String[] scripts = {
                "sql/01_schema_and_normalization.sql",
                "sql/02_procedures_and_triggers.sql",
                "sql/03_books_dataset.sql",
                "sql/04_seed_data.sql"
        };

        try (Connection conn = getConnection()) {
            conn.setAutoCommit(true);
            for (String scriptRel : scripts) {
                Path scriptPath = resolveProjectFile(scriptRel);
                if (!Files.exists(scriptPath)) {
                    throw new FileNotFoundException("SQL dosyası bulunamadı: " + scriptPath.toAbsolutePath());
                }
                if (progressCallback != null) {
                    progressCallback.accept("Çalıştırılıyor: " + scriptRel + " ...");
                }
                executeSqlFile(conn, scriptPath);
            }
        }

        if (progressCallback != null) {
            progressCallback.accept("Kurulum tamamlandı! 6800+ kitap, Stored Procedure ve Trigger'lar yüklendi.");
        }
    }

    // Dollar-quote ($$) ve tek tırnak ('') duyarlı SQL betik çalıştırıcı
    public void executeSqlFile(Connection conn, Path sqlFile) throws Exception {
        String content = new String(Files.readAllBytes(sqlFile), StandardCharsets.UTF_8);
        List<String> statements = splitSqlStatements(content);
        try (Statement st = conn.createStatement()) {
            for (String sql : statements) {
                String trimmed = sql.trim();
                if (!trimmed.isEmpty()) {
                    st.execute(trimmed);
                }
            }
        }
    }

    private List<String> splitSqlStatements(String script) {
        List<String> result = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inSingleQuote = false;
        boolean inDollarQuote = false;
        boolean inLineComment = false;
        int len = script.length();

        for (int i = 0; i < len; i++) {
            char c = script.charAt(i);
            char next = (i + 1 < len) ? script.charAt(i + 1) : '\0';

            if (inLineComment) {
                if (c == '\n') {
                    inLineComment = false;
                    current.append(c);
                }
                continue;
            }

            if (!inSingleQuote && !inDollarQuote && c == '-' && next == '-') {
                inLineComment = true;
                i++;
                continue;
            }

            if (!inSingleQuote && c == '$' && next == '$') {
                inDollarQuote = !inDollarQuote;
                current.append("$$");
                i++;
                continue;
            }

            if (!inDollarQuote && c == '\'') {
                current.append(c);
                if (inSingleQuote && next == '\'') {
                    current.append(next);
                    i++;
                } else {
                    inSingleQuote = !inSingleQuote;
                }
                continue;
            }

            if (!inSingleQuote && !inDollarQuote && c == ';') {
                String stmt = current.toString().trim();
                if (!stmt.isEmpty()) {
                    result.add(stmt);
                }
                current.setLength(0);
            } else {
                current.append(c);
            }
        }

        String tail = current.toString().trim();
        if (!tail.isEmpty()) {
            result.add(tail);
        }
        return result;
    }

    // =========================================================================
    // 1. KULLANICI GİRİŞİ, KAYIT, ŞİFRE SIFIRLAMA VE KULLANICI CRUD İŞLEMLERİ
    // =========================================================================

    private User mapUser(ResultSet rs) throws SQLException {
        User u = new User();
        u.userId = rs.getInt("user_id");
        u.username = rs.getString("username");
        u.email = rs.getString("email");
        u.roleId = rs.getInt("role_id");
        u.roleCode = rs.getString("role_code");
        u.roleName = rs.getString("role_name");
        u.canManageBooks = rs.getBoolean("can_manage_books");
        u.canManageUsers = rs.getBoolean("can_manage_users");
        u.avatarType = rs.getString("avatar_type");
        u.isPublic = rs.getBoolean("is_public");
        u.bio = rs.getString("bio");
        u.createdAt = rs.getTimestamp("created_at");
        return u;
    }

    public User authenticate(String username, String password) throws SQLException {
        String sql = "SELECT u.*, r.role_code, r.role_name, r.can_manage_books, r.can_manage_users " +
                     "FROM users u JOIN roles r ON r.role_id = u.role_id " +
                     "WHERE LOWER(u.username) = LOWER(?) AND u.password_hash = ?";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username != null ? username.trim() : "");
            ps.setString(2, password != null ? password : "");
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapUser(rs);
                }
            }
        }
        return null;
    }

    // Stored Procedure Çağrısı: CALL sp_register_user(?, ?, ?, ?, ?)
    public void registerUser(String username, String email, String password, String roleCode, String avatarType) throws SQLException {
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement("CALL sp_register_user(?, ?, ?, ?, ?)")) {
            ps.setString(1, username.trim());
            ps.setString(2, email.trim());
            ps.setString(3, password);
            ps.setString(4, roleCode);
            ps.setString(5, avatarType);
            ps.execute();
        }
    }

    // Stored Procedure Çağrısı: CALL sp_reset_password(?, ?)
    public void resetPassword(String username, String newPassword) throws SQLException {
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement("CALL sp_reset_password(?, ?)")) {
            ps.setString(1, username.trim());
            ps.setString(2, newPassword);
            ps.execute();
        }
    }

    // Kullanıcı Profil Güncelleme (Kullanıcı CRUD - Update)
    public void updateUserProfile(int userId, String email, String avatarType, boolean isPublic, String bio) throws SQLException {
        String sql = "UPDATE users SET email = ?, avatar_type = ?, is_public = ?, bio = ? WHERE user_id = ?";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, email.trim());
            ps.setString(2, avatarType);
            ps.setBoolean(3, isPublic);
            ps.setString(4, bio);
            ps.setInt(5, userId);
            ps.executeUpdate();
        }
    }

    public void updateUserPrivacy(int userId, boolean isPublic) throws SQLException {
        String sql = "UPDATE users SET is_public = ? WHERE user_id = ?";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setBoolean(1, isPublic);
            ps.setInt(2, userId);
            ps.executeUpdate();
        }
    }

    // Baş Küratör (Admin) için tüm kullanıcıları listeleme (Kullanıcı CRUD - Read)
    public List<User> getAllUsers() throws SQLException {
        List<User> list = new ArrayList<>();
        String sql = "SELECT u.*, r.role_code, r.role_name, r.can_manage_books, r.can_manage_users " +
                     "FROM users u JOIN roles r ON r.role_id = u.role_id ORDER BY u.user_id ASC";
        try (Connection conn = getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                list.add(mapUser(rs));
            }
        }
        return list;
    }

    // Search Box için Username arama (Tasarım Defteri Sayfa 4: "Username aratıldığında o kişinin 'Kitaplığım' sayfası gözükür. O kullanıcının sayfası publicse")
    public List<User> searchUsersByUsername(String query) throws SQLException {
        List<User> list = new ArrayList<>();
        String sql = "SELECT u.*, r.role_code, r.role_name, r.can_manage_books, r.can_manage_users " +
                     "FROM users u JOIN roles r ON r.role_id = u.role_id " +
                     "WHERE LOWER(u.username) LIKE ? ORDER BY u.username ASC LIMIT 20";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, "%" + query.trim().toLowerCase() + "%");
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapUser(rs));
                }
            }
        }
        return list;
    }

    // Admin tarafından kullanıcı rolü ve gizliliği güncelleme (Kullanıcı CRUD - Update)
    public void adminUpdateUser(int userId, String username, String email, String roleCode, String avatarType, boolean isPublic) throws SQLException {
        String sql = "UPDATE users SET username = ?, email = ?, " +
                     "role_id = (SELECT role_id FROM roles WHERE role_code = ?), " +
                     "avatar_type = ?, is_public = ? WHERE user_id = ?";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username.trim());
            ps.setString(2, email.trim());
            ps.setString(3, roleCode);
            ps.setString(4, avatarType);
            ps.setBoolean(5, isPublic);
            ps.setInt(6, userId);
            ps.executeUpdate();
        }
    }

    // Kullanıcı Silme (Kullanıcı CRUD - Delete)
    public void deleteUser(int userId) throws SQLException {
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement("DELETE FROM users WHERE user_id = ?")) {
            ps.setInt(1, userId);
            ps.executeUpdate();
        }
    }

    // =========================================================================
    // 2. KİTAPLAR, ÖNERİLER, FLASHCARD VE KİTAP CRUD İŞLEMLERİ
    // =========================================================================

    private Book mapBookFromView(ResultSet rs) throws SQLException {
        Book b = new Book();
        b.bookId = rs.getInt("book_id");
        b.title = rs.getString("title");
        b.authorsText = rs.getString("authors_text");
        b.categoryName = rs.getString("category_name");
        b.publishedYear = rs.getInt("published_year");
        b.numPages = rs.getInt("num_pages");
        b.averageRating = rs.getDouble("average_rating");
        b.ratingsCount = rs.getInt("ratings_count");
        b.thumbnailUrl = rs.getString("thumbnail_url");
        b.description = rs.getString("description");
        try {
            b.isbn13 = rs.getString("isbn13");
            b.subtitle = rs.getString("subtitle");
        } catch (SQLException ignored) {
        }
        try {
            String st = rs.getString("reading_status");
            if (st != null) b.readingStatus = st;
            b.isFavorite = rs.getBoolean("is_favorite");
        } catch (SQLException ignored) {
        }
        return b;
    }

    // Stored Function Çağrısı: SELECT * FROM fn_get_todays_recommendations(?, ?)
    // "Bugünün Önerileri => 'Kitaplığım'a eklenen son 5 kitap türüne göre önceden okumadığı popüler kitapları öner."
    public List<Book> getTodaysRecommendations(int userId, int limit) throws SQLException {
        List<Book> list = new ArrayList<>();
        String sql = "SELECT * FROM fn_get_todays_recommendations(?, ?)";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setInt(2, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapBookFromView(rs));
                }
            }
        }
        return list;
    }

    // "Son Baktıkların" listesi
    public List<Book> getRecentViews(int userId, int limit) throws SQLException {
        List<Book> list = new ArrayList<>();
        String sql = "SELECT v.*, COALESCE(ub.reading_status, 'YOK') AS reading_status, COALESCE(ub.is_favorite, FALSE) AS is_favorite " +
                     "FROM recent_views rv " +
                     "JOIN v_book_details v ON v.book_id = rv.book_id " +
                     "LEFT JOIN user_books ub ON ub.book_id = v.book_id AND ub.user_id = ? " +
                     "WHERE rv.user_id = ? " +
                     "ORDER BY rv.viewed_at DESC LIMIT ?";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setInt(2, userId);
            ps.setInt(3, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapBookFromView(rs));
                }
            }
        }
        return list;
    }

    // Stored Procedure Çağrısı: CALL sp_record_book_view(?, ?)
    public void recordBookView(int userId, int bookId) throws SQLException {
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement("CALL sp_record_book_view(?, ?)")) {
            ps.setInt(1, userId);
            ps.setInt(2, bookId);
            ps.execute();
        }
    }

    // Stored Function Çağrısı: SELECT * FROM fn_get_flashcard_recommendations(?, ?, ?, ?, ?, ?)
    // "Öneri'dir => Tür, Yazar, Sene Aralığı filtrelerinde kullanıcının seçimlerine göre öneri yap."
    public List<Book> getFlashcardRecommendations(int userId, String categoryName, String authorQuery, int yearMin, int yearMax) throws SQLException {
        List<Book> list = new ArrayList<>();
        String sql = "SELECT * FROM fn_get_flashcard_recommendations(?, ?, ?, ?, ?, 60)";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setString(2, (categoryName == null || categoryName.equals("Tümü")) ? "" : categoryName);
            ps.setString(3, (authorQuery == null) ? "" : authorQuery.trim());
            ps.setInt(4, yearMin);
            ps.setInt(5, yearMax);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapBookFromView(rs));
                }
            }
        }
        return list;
    }

    // Tekil Kitap Detayı Getir
    public Book getBookById(int bookId, int currentUserId) throws SQLException {
        String sql = "SELECT v.*, COALESCE(ub.reading_status, 'YOK') AS reading_status, COALESCE(ub.is_favorite, FALSE) AS is_favorite " +
                     "FROM v_book_details v " +
                     "LEFT JOIN user_books ub ON ub.book_id = v.book_id AND ub.user_id = ? " +
                     "WHERE v.book_id = ?";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, currentUserId);
            ps.setInt(2, bookId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapBookFromView(rs);
                }
            }
        }
        return null;
    }

    // Search Box: Kitap adı, tür veya yazar adına göre arama
    public List<Book> searchBooks(String query, int currentUserId, int limit) throws SQLException {
        List<Book> list = new ArrayList<>();
        String q = "%" + (query != null ? query.trim().toLowerCase() : "") + "%";
        String sql = "SELECT v.*, COALESCE(ub.reading_status, 'YOK') AS reading_status, COALESCE(ub.is_favorite, FALSE) AS is_favorite " +
                     "FROM v_book_details v " +
                     "LEFT JOIN user_books ub ON ub.book_id = v.book_id AND ub.user_id = ? " +
                     "WHERE LOWER(v.title) LIKE ? OR LOWER(v.authors_text) LIKE ? OR LOWER(v.category_name) LIKE ? " +
                     "ORDER BY v.ratings_count DESC, v.average_rating DESC LIMIT ?";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, currentUserId);
            ps.setString(2, q);
            ps.setString(3, q);
            ps.setString(4, q);
            ps.setInt(5, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapBookFromView(rs));
                }
            }
        }
        return list;
    }

    // En popüler kitap türlerini (Categories) getir
    public List<String> getTopCategories(int limit) throws SQLException {
        List<String> list = new ArrayList<>();
        String sql = "SELECT c.category_name, COUNT(b.book_id) AS cnt " +
                     "FROM categories c LEFT JOIN books b ON b.category_id = c.category_id " +
                     "GROUP BY c.category_id, c.category_name " +
                     "ORDER BY cnt DESC, c.category_name ASC LIMIT ?";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(rs.getString("category_name"));
                }
            }
        }
        return list;
    }

    // Kitap Ekleme & Güncelleme (Kitap CRUD - Create & Update -> Stored Procedure: CALL sp_upsert_book)
    public void upsertBook(Integer bookId, String isbn13, String title, String subtitle,
                           String authorsCsv, String categoryName, int publishedYear,
                           int numPages, String thumbnailUrl, String description, int userId) throws SQLException {
        String sql = "CALL sp_upsert_book(?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            if (bookId == null || bookId <= 0) {
                ps.setNull(1, Types.INTEGER);
            } else {
                ps.setInt(1, bookId);
            }
            ps.setString(2, isbn13);
            ps.setString(3, title);
            ps.setString(4, subtitle);
            ps.setString(5, authorsCsv);
            ps.setString(6, categoryName);
            ps.setInt(7, publishedYear);
            ps.setInt(8, numPages);
            ps.setString(9, thumbnailUrl);
            ps.setString(10, description);
            ps.setInt(11, userId);
            ps.execute();
        }
    }

    // Kitap Silme (Kitap CRUD - Delete)
    public void deleteBook(int bookId) throws SQLException {
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement("DELETE FROM books WHERE book_id = ?")) {
            ps.setInt(1, bookId);
            ps.executeUpdate();
        }
    }

    // =========================================================================
    // 3. KİTAPLIĞIM, TBR VE FAVORİLERİM CRUD İŞLEMLERİ
    // =========================================================================

    // Stored Procedure Çağrısı: CALL sp_set_reading_status(?, ?, ?)
    public void setReadingStatus(int userId, int bookId, String status) throws SQLException {
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement("CALL sp_set_reading_status(?, ?, ?)")) {
            ps.setInt(1, userId);
            ps.setInt(2, bookId);
            ps.setString(3, status);
            ps.execute();
        }
    }

    // Stored Procedure Çağrısı: CALL sp_toggle_favorite(?, ?)
    public void toggleFavorite(int userId, int bookId) throws SQLException {
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement("CALL sp_toggle_favorite(?, ?)")) {
            ps.setInt(1, userId);
            ps.setInt(2, bookId);
            ps.execute();
        }
    }

    // KİTAPLIĞIM: Kullanıcının "Şu an okudukları" (SU_AN_OKUYORUM) ve "Önceden okudukları" (OKUDUM) kitaplar
    public List<Book> getUserKitaplikBooks(int userId) throws SQLException {
        List<Book> list = new ArrayList<>();
        String sql = "SELECT v.*, ub.reading_status, ub.is_favorite " +
                     "FROM user_books ub " +
                     "JOIN v_book_details v ON v.book_id = ub.book_id " +
                     "WHERE ub.user_id = ? AND ub.reading_status IN ('SU_AN_OKUYORUM', 'OKUDUM') " +
                     "ORDER BY CASE WHEN ub.reading_status = 'SU_AN_OKUYORUM' THEN 0 ELSE 1 END, ub.updated_at DESC";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapBookFromView(rs));
                }
            }
        }
        return list;
    }

    // TBR (Okumak İstediklerim) kitapları
    public List<Book> getUserTbrBooks(int userId) throws SQLException {
        List<Book> list = new ArrayList<>();
        String sql = "SELECT v.*, ub.reading_status, ub.is_favorite " +
                     "FROM user_books ub " +
                     "JOIN v_book_details v ON v.book_id = ub.book_id " +
                     "WHERE ub.user_id = ? AND ub.reading_status = 'TBR' " +
                     "ORDER BY ub.updated_at DESC";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapBookFromView(rs));
                }
            }
        }
        return list;
    }

    // FAVORİLERİM kitapları
    public List<Book> getUserFavoriteBooks(int userId) throws SQLException {
        List<Book> list = new ArrayList<>();
        String sql = "SELECT v.*, ub.reading_status, ub.is_favorite " +
                     "FROM user_books ub " +
                     "JOIN v_book_details v ON v.book_id = ub.book_id " +
                     "WHERE ub.user_id = ? AND ub.is_favorite = TRUE " +
                     "ORDER BY ub.updated_at DESC";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapBookFromView(rs));
                }
            }
        }
        return list;
    }

    // =========================================================================
    // 4. EPILOGUE (YORUMLAR VE PUANLAR) CRUD İŞLEMLERİ
    // =========================================================================

    private EpilogueEntry mapEpilogue(ResultSet rs) throws SQLException {
        EpilogueEntry e = new EpilogueEntry();
        e.epilogueId = rs.getInt("epilogue_id");
        e.userId = rs.getInt("user_id");
        e.username = rs.getString("username");
        e.userAvatar = rs.getString("avatar_type");
        e.userRoleCode = rs.getString("role_code");
        e.userRoleName = rs.getString("role_name");
        e.bookId = rs.getInt("book_id");
        e.bookTitle = rs.getString("book_title");
        e.bookAuthors = rs.getString("book_authors");
        e.bookThumbnail = rs.getString("thumbnail_url");
        e.rating = rs.getInt("rating");
        e.epilogueText = rs.getString("epilogue_text");
        e.createdAt = rs.getTimestamp("created_at");
        e.updatedAt = rs.getTimestamp("updated_at");
        return e;
    }

    // Stored Procedure Çağrısı: CALL sp_save_epilogue(?, ?, ?, ?)
    // Not: Bu işlem sonrasında trg_epilogue_rating_sync Trigger'ı otomatik çalışarak kitabın genel puanını günceller!
    public void saveEpilogue(int userId, int bookId, int rating, String epilogueText) throws SQLException {
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement("CALL sp_save_epilogue(?, ?, ?, ?)")) {
            ps.setInt(1, userId);
            ps.setInt(2, bookId);
            ps.setInt(3, rating);
            ps.setString(4, epilogueText);
            ps.execute();
        }
    }

    // Bir kitaba yapılan tüm Epilogue yorumları ve puanları
    public List<EpilogueEntry> getBookEpilogues(int bookId) throws SQLException {
        List<EpilogueEntry> list = new ArrayList<>();
        String sql = "SELECT e.*, u.username, u.avatar_type, r.role_code, r.role_name, " +
                     "v.title AS book_title, v.authors_text AS book_authors, v.thumbnail_url " +
                     "FROM epilogues e " +
                     "JOIN users u ON u.user_id = e.user_id " +
                     "JOIN roles r ON r.role_id = u.role_id " +
                     "JOIN v_book_details v ON v.book_id = e.book_id " +
                     "WHERE e.book_id = ? " +
                     "ORDER BY CASE WHEN r.role_code = 'ONAYLI_YAZAR' THEN 0 ELSE 1 END, e.updated_at DESC";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, bookId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapEpilogue(rs));
                }
            }
        }
        return list;
    }

    // Kullanıcının kendi "Epilogue" sayfasındaki tüm yorumları ve puanları
    public List<EpilogueEntry> getUserEpilogues(int userId) throws SQLException {
        List<EpilogueEntry> list = new ArrayList<>();
        String sql = "SELECT e.*, u.username, u.avatar_type, r.role_code, r.role_name, " +
                     "v.title AS book_title, v.authors_text AS book_authors, v.thumbnail_url " +
                     "FROM epilogues e " +
                     "JOIN users u ON u.user_id = e.user_id " +
                     "JOIN roles r ON r.role_id = u.role_id " +
                     "JOIN v_book_details v ON v.book_id = e.book_id " +
                     "WHERE e.user_id = ? " +
                     "ORDER BY e.updated_at DESC";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapEpilogue(rs));
                }
            }
        }
        return list;
    }

    // Epilogue Silme (Epilogue CRUD - Delete -> trg_epilogue_rating_sync Trigger'ını tetikler!)
    public void deleteEpilogue(int epilogueId) throws SQLException {
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement("DELETE FROM epilogues WHERE epilogue_id = ?")) {
            ps.setInt(1, epilogueId);
            ps.executeUpdate();
        }
    }

    // =========================================================================
    // 5. ALINTILARIM (QUOTES) CRUD VE EN POPÜLER 3 ALINTI İŞLEMLERİ
    // =========================================================================

    private QuoteEntry mapQuote(ResultSet rs) throws SQLException {
        QuoteEntry q = new QuoteEntry();
        q.quoteId = rs.getInt("quote_id");
        q.userId = rs.getInt("user_id");
        q.username = rs.getString("username");
        q.userAvatar = rs.getString("avatar_type");
        q.bookId = rs.getInt("book_id");
        q.bookTitle = rs.getString("book_title");
        q.bookAuthors = rs.getString("book_authors");
        q.quoteText = rs.getString("quote_text");
        q.likeCount = rs.getInt("like_count");
        q.likedByCurrentUser = rs.getBoolean("liked_by_me");
        q.createdAt = rs.getTimestamp("created_at");
        return q;
    }

    // Alıntı Ekle (Alıntı CRUD - Create)
    public void addQuote(int userId, int bookId, String quoteText) throws SQLException {
        String sql = "INSERT INTO quotes (user_id, book_id, quote_text) VALUES (?, ?, ?)";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setInt(2, bookId);
            ps.setString(3, quoteText.trim());
            ps.executeUpdate();
        }
    }

    // Alıntı Güncelle (Alıntı CRUD - Update)
    public void updateQuote(int quoteId, String newQuoteText) throws SQLException {
        String sql = "UPDATE quotes SET quote_text = ? WHERE quote_id = ?";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, newQuoteText.trim());
            ps.setInt(2, quoteId);
            ps.executeUpdate();
        }
    }

    // Alıntı Sil (Alıntı CRUD - Delete)
    public void deleteQuote(int quoteId) throws SQLException {
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement("DELETE FROM quotes WHERE quote_id = ?")) {
            ps.setInt(1, quoteId);
            ps.executeUpdate();
        }
    }

    // Kullanıcının kendi "Alıntılarım" sayfasındaki alıntıları (Alıntı CRUD - Read)
    public List<QuoteEntry> getUserQuotes(int userId, int currentUserId) throws SQLException {
        List<QuoteEntry> list = new ArrayList<>();
        String sql = "SELECT q.*, u.username, u.avatar_type, v.title AS book_title, v.authors_text AS book_authors, " +
                     "EXISTS(SELECT 1 FROM quote_likes ql WHERE ql.quote_id = q.quote_id AND ql.user_id = ?) AS liked_by_me " +
                     "FROM quotes q " +
                     "JOIN users u ON u.user_id = q.user_id " +
                     "JOIN v_book_details v ON v.book_id = q.book_id " +
                     "WHERE q.user_id = ? " +
                     "ORDER BY q.created_at DESC";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, currentUserId);
            ps.setInt(2, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapQuote(rs));
                }
            }
        }
        return list;
    }

    // Kitap sayfasında: "Diğer kullanıcıların kendi sayfalarına eklediği kitap alıntılarının en popüler 3 tanesi"
    public List<QuoteEntry> getTop3QuotesForBook(int bookId, int currentUserId) throws SQLException {
        List<QuoteEntry> list = new ArrayList<>();
        String sql = "SELECT q.*, u.username, u.avatar_type, v.title AS book_title, v.authors_text AS book_authors, " +
                     "EXISTS(SELECT 1 FROM quote_likes ql WHERE ql.quote_id = q.quote_id AND ql.user_id = ?) AS liked_by_me " +
                     "FROM quotes q " +
                     "JOIN users u ON u.user_id = q.user_id " +
                     "JOIN v_book_details v ON v.book_id = q.book_id " +
                     "WHERE q.book_id = ? " +
                     "ORDER BY q.like_count DESC, q.created_at DESC LIMIT 3";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, currentUserId);
            ps.setInt(2, bookId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapQuote(rs));
                }
            }
        }
        return list;
    }

    // Alıntı Beğen / Beğeniyi Geri Al (trg_quote_likes_sync Trigger'ını tetikler!)
    public void toggleQuoteLike(int userId, int quoteId) throws SQLException {
        try (Connection conn = getConnection()) {
            boolean exists;
            try (PreparedStatement check = conn.prepareStatement("SELECT 1 FROM quote_likes WHERE user_id = ? AND quote_id = ?")) {
                check.setInt(1, userId);
                check.setInt(2, quoteId);
                try (ResultSet rs = check.executeQuery()) {
                    exists = rs.next();
                }
            }
            if (exists) {
                try (PreparedStatement del = conn.prepareStatement("DELETE FROM quote_likes WHERE user_id = ? AND quote_id = ?")) {
                    del.setInt(1, userId);
                    del.setInt(2, quoteId);
                    del.executeUpdate();
                }
            } else {
                try (PreparedStatement ins = conn.prepareStatement("INSERT INTO quote_likes (user_id, quote_id) VALUES (?, ?)")) {
                    ins.setInt(1, userId);
                    ins.setInt(2, quoteId);
                    ins.executeUpdate();
                }
            }
        }
    }

    // =========================================================================
    // 6. TRIGGER DENETİM KAYITLARI (AUDIT LOGS) VE VERİTABANI İSTATİSTİKLERİ
    // =========================================================================

    public List<AuditLogEntry> getAuditLogs(int limit) throws SQLException {
        List<AuditLogEntry> list = new ArrayList<>();
        String sql = "SELECT * FROM audit_logs ORDER BY log_id DESC LIMIT ?";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    AuditLogEntry a = new AuditLogEntry();
                    a.logId = rs.getInt("log_id");
                    a.tableName = rs.getString("table_name");
                    a.operationType = rs.getString("operation_type");
                    a.recordSummary = rs.getString("record_summary");
                    a.createdAt = rs.getTimestamp("created_at");
                    list.add(a);
                }
            }
        }
        return list;
    }

    public Map<String, Integer> getDatabaseStats() throws SQLException {
        Map<String, Integer> stats = new LinkedHashMap<>();
        String[] queries = {
                "Toplam Kitap (books);SELECT COUNT(*) FROM books",
                "Normalize Yazarlar (authors - 3NF);SELECT COUNT(*) FROM authors",
                "Normalize Türler (categories - 3NF);SELECT COUNT(*) FROM categories",
                "Kitap-Yazar İlişkisi (book_authors - 2NF);SELECT COUNT(*) FROM book_authors",
                "Kayıtlı Kullanıcılar (users);SELECT COUNT(*) FROM users",
                "Kullanıcı Tipleri (roles - 3NF);SELECT COUNT(*) FROM roles",
                "Epilogue İncelemeleri (epilogues);SELECT COUNT(*) FROM epilogues",
                "Kitap Alıntıları (quotes);SELECT COUNT(*) FROM quotes",
                "Trigger Denetim Logları (audit_logs);SELECT COUNT(*) FROM audit_logs"
        };
        try (Connection conn = getConnection();
             Statement st = conn.createStatement()) {
            for (String q : queries) {
                String[] parts = q.split(";");
                try (ResultSet rs = st.executeQuery(parts[1])) {
                    if (rs.next()) {
                        stats.put(parts[0], rs.getInt(1));
                    }
                }
            }
        }
        return stats;
    }
}
