import javax.imageio.ImageIO;
import javax.swing.*;
import javax.swing.border.Border;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.net.URI;
import java.net.URL;
import java.net.URLConnection;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.*;
import java.util.*;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

/**
 * EPILOGUE - Sosyal Kütüphane ve Kitap İnceleme Platformu
 * Veritabanı Ders Projesi (Java Swing + PostgreSQL / pgAdmin 4)
 *
 * Tek Dosya Mimari: IDE üzerinden doğrudan bu dosyayı (EpilogueApp.java) açıp
 * Run (Çalıştır) tuşuna basarak tüm projeyi çalıştırabilirsiniz.
 */
public class EpilogueApp {

    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {
        }

        SwingUtilities.invokeLater(() -> {
            DatabaseManager db = new DatabaseManager();

            if (db.canConnectToServer()) {
                if (!db.isDatabaseInitialized()) {
                    runAutoSetupWithSplash(db);
                } else {
                    new LoginFrame(db).setVisible(true);
                }
            } else {
                LoginFrame.showDatabaseSetupDialog(null, db, true);
                new LoginFrame(db).setVisible(true);
            }
        });
    }

    private static void runAutoSetupWithSplash(DatabaseManager db) {
        JDialog splash = new JDialog((Frame) null, "EPILOGUE Veritabanı Hazırlanıyor...", false);
        splash.setSize(460, 210);
        splash.setLocationRelativeTo(null);

        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setBackground(Color.WHITE);
        p.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.PRIMARY_GREEN, 2),
                BorderFactory.createEmptyBorder(20, 24, 20, 24)
        ));

        JLabel lblLogo = new JLabel(" EPILOGUE Veritabanı Kurulumu", PixelArtRenderer.getEpilogueLogoIcon(40), JLabel.LEFT);
        lblLogo.setFont(Theme.FONT_SUBTITLE);
        lblLogo.setForeground(Theme.DARK_FOREST);
        lblLogo.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel lblProgress = new JLabel("Veritabanı ve 6.800+ kitaplık veri seti yükleniyor...");
        lblProgress.setFont(Theme.FONT_BODY);
        lblProgress.setForeground(Theme.PRIMARY_GREEN);
        lblProgress.setAlignmentX(Component.CENTER_ALIGNMENT);

        JProgressBar bar = new JProgressBar();
        bar.setIndeterminate(true);

        p.add(lblLogo);
        p.add(Box.createVerticalStrut(16));
        p.add(lblProgress);
        p.add(Box.createVerticalStrut(14));
        p.add(bar);

        splash.setContentPane(p);
        splash.setVisible(true);

        new Thread(() -> {
            try {
                db.ensureDatabaseAndSchemaSetup(msg ->
                        SwingUtilities.invokeLater(() -> lblProgress.setText(msg))
                );
            } catch (Exception ex) {
                SwingUtilities.invokeLater(() ->
                        JOptionPane.showMessageDialog(splash, "Otomatik kurulum hatası:\n" + ex.getMessage())
                );
            } finally {
                SwingUtilities.invokeLater(() -> {
                    splash.dispose();
                    new LoginFrame(db).setVisible(true);
                });
            }
        }).start();
    }

    // =========================================================================
    // 1. VERİ MODELLERİ (MODELS)
    // =========================================================================

    public static class User {
        public int userId;
        public String username;
        public String email;
        public int roleId;
        public String roleCode;
        public String roleName;
        public boolean canManageBooks;
        public boolean canManageUsers;
        public String avatarType;
        public boolean isPublic;
        public String bio;
        public Timestamp createdAt;

        public String getRoleBadgeText() {
            if ("BAS_KURATOR".equalsIgnoreCase(roleCode)) {
                return "Baş Kütüphaneci (Admin)";
            } else if ("ONAYLI_YAZAR".equalsIgnoreCase(roleCode)) {
                return "Onaylı Yazar & Eleştirmen";
            }
            return "Okur";
        }

        @Override
        public String toString() {
            return username + " (" + getRoleBadgeText() + ")";
        }
    }

    public static class Book {
        public int bookId;
        public String isbn13;
        public String isbn10;
        public String title;
        public String subtitle;
        public int categoryId;
        public String categoryName;
        public String authorsText;
        public String thumbnailUrl;
        public String description;
        public int publishedYear;
        public int numPages;
        public double averageRating;
        public int ratingsCount;
        public Integer addedByUserId;
        public String readingStatus = "YOK"; // OKUDUM, SU_AN_OKUYORUM, TBR, YOK
        public boolean isFavorite = false;

        public String getReadingStatusLabel() {
            if ("OKUDUM".equalsIgnoreCase(readingStatus)) {
                return "[Okudum]";
            } else if ("SU_AN_OKUYORUM".equalsIgnoreCase(readingStatus)) {
                return "[Şu An Okuyorum]";
            } else if ("TBR".equalsIgnoreCase(readingStatus)) {
                return "[TBR]";
            }
            return "";
        }

        public boolean isInKitapligim() {
            return "OKUDUM".equalsIgnoreCase(readingStatus) || "SU_AN_OKUYORUM".equalsIgnoreCase(readingStatus);
        }

        @Override
        public String toString() {
            return title + " - " + (authorsText != null ? authorsText : "") + " (" + publishedYear + ")";
        }
    }

    public static class EpilogueEntry {
        public int epilogueId;
        public int userId;
        public String username;
        public String userAvatar;
        public String userRoleCode;
        public String userRoleName;
        public int bookId;
        public String bookTitle;
        public String bookAuthors;
        public String bookThumbnail;
        public int rating;
        public String epilogueText;
        public Timestamp createdAt;
        public Timestamp updatedAt;

        public String getStarString() {
            StringBuilder sb = new StringBuilder();
            for (int i = 1; i <= 5; i++) {
                sb.append(i <= rating ? "(*) " : "( ) ");
            }
            return sb.toString().trim();
        }
    }

    public static class QuoteEntry {
        public int quoteId;
        public int userId;
        public String username;
        public String userAvatar;
        public int bookId;
        public String bookTitle;
        public String bookAuthors;
        public String quoteText;
        public int likeCount;
        public boolean likedByCurrentUser;
        public Timestamp createdAt;
    }

    public static class AuditLogEntry {
        public int logId;
        public String tableName;
        public String operationType;
        public String recordSummary;
        public Timestamp createdAt;
    }

    // =========================================================================
    // 2. YEŞİL - BEYAZ TEMA VE ÖZEL BİLEŞENLER (THEME)
    // =========================================================================

    public static class Theme {
        public static final Color DARK_FOREST = new Color(27, 67, 50);      // #1B4332
        public static final Color PRIMARY_GREEN = new Color(45, 106, 79);   // #2D6A4F
        public static final Color MEDIUM_GREEN = new Color(64, 145, 108);   // #40916C
        public static final Color ACCENT_GREEN = new Color(82, 183, 136);   // #52B788
        public static final Color SOFT_MINT = new Color(216, 243, 220);     // #D8F3DC
        public static final Color BG_MINT_WHITE = new Color(243, 249, 245); // #F3F9F5
        public static final Color CARD_WHITE = Color.WHITE;                 // #FFFFFF
        public static final Color BORDER_GREEN = new Color(183, 228, 199);  // #B7E4C7
        public static final Color TEXT_DARK = new Color(20, 45, 34);
        public static final Color TEXT_MUTED = new Color(88, 120, 104);
        public static final Color GOLD_STAR = new Color(230, 168, 0);
        public static final Color DANGER_RED = new Color(192, 57, 43);

        public static final Font FONT_TITLE = new Font("Segoe UI", Font.BOLD, 21);
        public static final Font FONT_SUBTITLE = new Font("Segoe UI", Font.BOLD, 16);
        public static final Font FONT_CARD_TITLE = new Font("Segoe UI", Font.BOLD, 14);
        public static final Font FONT_BODY = new Font("Segoe UI", Font.PLAIN, 13);
        public static final Font FONT_BOLD = new Font("Segoe UI", Font.BOLD, 13);
        public static final Font FONT_SMALL = new Font("Segoe UI", Font.PLAIN, 11);
        public static final Font FONT_SMALL_BOLD = new Font("Segoe UI", Font.BOLD, 11);

        public static Border cardBorder() {
            return BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(BORDER_GREEN, 1, true),
                    BorderFactory.createEmptyBorder(12, 14, 12, 14)
            );
        }

        public static Border inputBorder() {
            return BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(MEDIUM_GREEN, 1, true),
                    BorderFactory.createEmptyBorder(7, 10, 7, 10)
            );
        }

        private static class StyledButton extends JButton {
            private final Color normalBg;
            private final Color hoverBg;
            private final Color normalFg;
            private final Color hoverFg;
            private final Color borderCol;
            private boolean hovered = false;

            public StyledButton(String text, Color normalBg, Color hoverBg, Color normalFg, Color hoverFg, Color borderCol) {
                super(text);
                this.normalBg = normalBg;
                this.hoverBg = hoverBg;
                this.normalFg = normalFg;
                this.hoverFg = hoverFg;
                this.borderCol = borderCol;

                setContentAreaFilled(false);
                setFocusPainted(false);
                setBorderPainted(false);
                setOpaque(false);
                setForeground(normalFg);
                setBackground(normalBg);
                setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
                setBorder(BorderFactory.createEmptyBorder(8, 14, 8, 14));

                addMouseListener(new MouseAdapter() {
                    @Override
                    public void mouseEntered(MouseEvent e) {
                        hovered = true;
                        if (isEnabled()) setForeground(StyledButton.this.hoverFg);
                        repaint();
                    }

                    @Override
                    public void mouseExited(MouseEvent e) {
                        hovered = false;
                        setForeground(StyledButton.this.normalFg);
                        repaint();
                    }
                });
            }

            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                if (!isEnabled()) {
                    g2.setColor(new Color(225, 232, 228));
                } else {
                    g2.setColor(hovered ? hoverBg : normalBg);
                }
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 8, 8);
                g2.setColor(isEnabled() ? borderCol : new Color(180, 195, 185));
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 8, 8);
                g2.dispose();
                super.paintComponent(g);
            }
        }

        // Öneri'dir ekranı için Yuvarlak (<) ve (>) Butonu
        public static JButton createCircleArrowButton(String symbol, boolean isRightAction) {
            JButton btn = new JButton(symbol) {
                private boolean hovered = false;
                {
                    setContentAreaFilled(false);
                    setFocusPainted(false);
                    setBorderPainted(false);
                    setOpaque(false);
                    setFont(new Font("Segoe UI", Font.BOLD, 26));
                    setForeground(isRightAction ? PRIMARY_GREEN : DARK_FOREST);
                    setPreferredSize(new Dimension(68, 68));
                    setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
                    addMouseListener(new MouseAdapter() {
                        @Override
                        public void mouseEntered(MouseEvent e) {
                            hovered = true;
                            setForeground(Color.WHITE);
                            repaint();
                        }

                        @Override
                        public void mouseExited(MouseEvent e) {
                            hovered = false;
                            setForeground(isRightAction ? PRIMARY_GREEN : DARK_FOREST);
                            repaint();
                        }
                    });
                }

                @Override
                protected void paintComponent(Graphics g) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    int s = Math.min(getWidth(), getHeight()) - 4;
                    int x = (getWidth() - s) / 2;
                    int y = (getHeight() - s) / 2;
                    g2.setColor(hovered ? (isRightAction ? PRIMARY_GREEN : DARK_FOREST) : Color.WHITE);
                    g2.fillOval(x, y, s, s);
                    g2.setColor(isRightAction ? PRIMARY_GREEN : DARK_FOREST);
                    g2.setStroke(new BasicStroke(2.5f));
                    g2.drawOval(x, y, s, s);
                    g2.dispose();
                    super.paintComponent(g);
                }
            };
            return btn;
        }

        public static JButton createPrimaryButton(String text) {
            StyledButton btn = new StyledButton(text, PRIMARY_GREEN, MEDIUM_GREEN, Color.WHITE, Color.WHITE, DARK_FOREST);
            btn.setFont(FONT_BOLD);
            return btn;
        }

        public static JButton createOutlineButton(String text) {
            StyledButton btn = new StyledButton(text, Color.WHITE, SOFT_MINT, DARK_FOREST, DARK_FOREST, PRIMARY_GREEN);
            btn.setFont(FONT_BOLD);
            return btn;
        }

        public static JButton createDangerButton(String text) {
            StyledButton btn = new StyledButton(text, new Color(253, 237, 236), DANGER_RED, DANGER_RED, Color.WHITE, new Color(215, 140, 130));
            btn.setFont(FONT_SMALL_BOLD);
            btn.setBorder(BorderFactory.createEmptyBorder(6, 12, 6, 12));
            return btn;
        }

        public static class PlaceholderTextField extends JTextField {
            private String placeholder;

            public PlaceholderTextField(int columns, String placeholder) {
                super(columns);
                this.placeholder = placeholder;
                setFont(FONT_BODY);
                setForeground(TEXT_DARK);
                setBackground(Color.WHITE);
                setBorder(inputBorder());
                addFocusListener(new FocusAdapter() {
                    @Override
                    public void focusGained(FocusEvent e) { repaint(); }
                    @Override
                    public void focusLost(FocusEvent e) { repaint(); }
                });
            }

            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                if ((getText() == null || getText().isEmpty()) && placeholder != null && !placeholder.isEmpty()) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                    g2.setColor(TEXT_MUTED);
                    g2.setFont(new Font("Segoe UI", Font.ITALIC, 12));
                    Insets ins = getInsets();
                    FontMetrics fm = g2.getFontMetrics();
                    int y = (getHeight() - fm.getHeight()) / 2 + fm.getAscent();
                    g2.drawString(placeholder, ins.left + 2, y);
                    g2.dispose();
                }
            }
        }

        public static JTextField createTextField(int columns) {
            return new PlaceholderTextField(columns, "");
        }

        public static JTextField createPlaceholderTextField(int columns, String placeholderText) {
            return new PlaceholderTextField(columns, placeholderText);
        }

        public static JPasswordField createPasswordField(int columns) {
            JPasswordField pf = new JPasswordField(columns);
            pf.setFont(FONT_BODY);
            pf.setForeground(TEXT_DARK);
            pf.setBackground(Color.WHITE);
            pf.setBorder(inputBorder());
            return pf;
        }

        public static boolean hasUpperAndLower(String pwd) {
            if (pwd == null) return false;
            boolean hasUpper = false, hasLower = false;
            for (char c : pwd.toCharArray()) {
                if (Character.isUpperCase(c)) hasUpper = true;
                if (Character.isLowerCase(c)) hasLower = true;
            }
            return hasUpper && hasLower;
        }

        public static boolean hasSpecialChar(String pwd) {
            if (pwd == null) return false;
            for (char c : pwd.toCharArray()) {
                if (!Character.isLetterOrDigit(c) && !Character.isWhitespace(c)) return true;
            }
            return false;
        }

        public static boolean hasMinLength8(String pwd) {
            return pwd != null && pwd.length() >= 8;
        }

        public static boolean hasDigit(String pwd) {
            if (pwd == null) return false;
            for (char c : pwd.toCharArray()) {
                if (Character.isDigit(c)) return true;
            }
            return false;
        }

        public static String validatePasswordCriteria(String pwd) {
            if (!hasMinLength8(pwd)) return "Şifre en az 8 karakter uzunluğunda olmalıdır!";
            if (!hasUpperAndLower(pwd)) return "Şifre en az 1 büyük harf ve 1 küçük harf içermelidir!";
            if (!hasDigit(pwd)) return "Şifre en az 1 rakam (0-9) içermelidir!";
            if (!hasSpecialChar(pwd)) return "Şifre en az 1 özel karakter (!, @, #, $, %, ., _ vb.) içermelidir!";
            return null;
        }
    }

    // =========================================================================
    // 3. PIXEL ART AVATAR, İKON VE KİTAP KAPAĞI ÇİZİCİ (PIXEL ART RENDERER)
    // =========================================================================

    public static class PixelArtRenderer {
        public static final String[] AVATAR_TYPES = {
                "PIXEL_ELF", "PIXEL_MAGE", "PIXEL_OWL", "PIXEL_CAT",
                "PIXEL_KNIGHT", "PIXEL_BOOKWORM", "PIXEL_COFFEE", "PIXEL_DETECTIVE"
        };

        public static String getAvatarDisplayName(String type) {
            if (type == null) return "Pixel Kitap Kurdu";
            switch (type) {
                case "PIXEL_ELF": return "Pixel Orman Okuru";
                case "PIXEL_MAGE": return "Pixel Bilge Yazar";
                case "PIXEL_OWL": return "Pixel Kütüphaneci Baykuş";
                case "PIXEL_CAT": return "Pixel Kitapçı Kedisi";
                case "PIXEL_KNIGHT": return "Pixel Zümrüt Şövalye";
                case "PIXEL_COFFEE": return "Pixel Matcha Eleştirmeni";
                case "PIXEL_DETECTIVE": return "Pixel Dedektif Okur";
                default: return "Pixel Kitap Kurdu";
            }
        }

        private static final Map<String, ImageIcon> avatarCache = new ConcurrentHashMap<>();
        private static final Map<String, ImageIcon> iconCache = new ConcurrentHashMap<>();
        private static final Map<String, BufferedImage> coverCache = new ConcurrentHashMap<>();
        private static final ExecutorService coverExecutor = Executors.newFixedThreadPool(6, r -> {
            Thread t = new Thread(r, "BookCoverLoader");
            t.setDaemon(true);
            return t;
        });

        private static final String[] SPRITE_ELF = {
                "....GGGGGGGG....", "...GggggggggG...", "..GggmmggggggG..", "..GgGGGGGGGGgG..",
                ".KSSgSSSSSSgSSK.", ".KSSSSSSSSSSSSK.", "..KSWKWSSWKWSS..", "..KSSSSSSSSSSS..",
                "...KSSSssSSSK...", "...gKSSSSSSKg...", "..gggKKKKKKggg..", ".gggggYYYYggggg.",
                ".ggggGGGGGGgggg.", "..ggGWWWWWWGgg..", "..ggGWWWWWWGgg..", "...KKKKKKKKKK..."
        };

        private static final String[] SPRITE_MAGE = {
                "......GGGG......", ".....GggggG.....", "....GggYYggG....", "...GggggggggG...",
                "..GGGGGGGGGGGG..", ".KKKKKKKKKKKKKK.", "...KSSSSSSSSK...", "...KSWKWSSWKW...",
                "...KSSSSSSSSK...", "...KSSWWWWSSK...", "...KWWWWWWWWK...", "..GGWWWWWWWWGG..",
                ".GGGgWWWWWWgGGG.", ".GGGgYYYYYYgGGG.", "..GGGgWWWWgGGG..", "...KKKKKKKKKK..."
        };

        private static final String[] SPRITE_OWL = {
                "....KK....KK....", "...KGGKKKKGGK...", "..KGggggggggGK..", "..KGWWWWWWWWGK..",
                ".KGWYYKWWKYYWGK.", ".KGWYYKWWKYYWGK.", ".KGWWWWYYWWWWGK.", "..KGGGGYYGGGGK..",
                "..KGgmmggggmmGK.", ".KGggmmggggmmgGK", ".KGggmmmmmmmmgGK", "..KGgmmmmmmmmGK.",
                "..KGgggggggggGK.", "...KKGgggggGKK..", "....KYYK.KYYK...", "....KKK...KKK..."
        };

        private static final String[] SPRITE_CAT = {
                "..KK........KK..", ".KGGK......KGGK.", ".KGmGK....KGmGK.", ".KGGGKKKKKKGGGK.",
                ".KGggggggggggGK.", "KGgWWKggggKWWgGK", "KGgWWKggggKWWgGK", "KGgggggRRgggggGK",
                ".KGggKKggKKggGK.", "..KGggggggggGK..", "..KYYYYYYYYYYK..", ".KGggggggggggGK.",
                ".KGggWWWWWWggGK.", ".KGggWGGGGWggGK.", "..KGgWWWWWWgGK..", "...KKKKKKKKKK..."
        };

        private static final String[] SPRITE_KNIGHT = {
                "....KKKKKKKK....", "...KGGGGGGGGK...", "..KGgmmmmmmgGK..", "..KGggggggggGK..",
                ".KGgKKKKKKKKgGK.", ".KGgKWWggWWKgGK.", ".KGgKKKKKKKKgGK.", ".KGgggGGGGgggGK.",
                "..KGgGGGGGGgGK..", "..KGGGGGGGGGGK..", ".KGGgYYYYYYgGGK.", ".KGGgGGGGGGgGGK.",
                ".KGGgGWWWWGgGGK.", "..KGgGWWWWGgGK..", "...KGGGGGGGGK...", "....KKKKKKKK...."
        };

        private static final String[] SPRITE_BOOKWORM = {
                "....BBBBBBBB....", "...BBBBBBBBBB...", "..BBBBBBBBBBBB..", "..BSSSSSSSSSSB..",
                "..KKKKKKKKKKKK..", "..KWKSSKKSSKWK..", "..KKKKKKKKKKKK..", "..KSSSSSSSSSSK..",
                "...KSSSssSSSK...", "....KKKKKKKK....", "..GGgWWWWWWgGG..", ".GGGgWGGGGWgGGG.",
                ".GGGgWGGGGWgGGG.", ".GGGgWWWWWWgGGG.", "..GGGGGGGGGGGG..", "...KKKKKKKKKK..."
        };

        private static final String[] SPRITE_COFFEE = {
                "....BBBBBBBB....", "...BssssssssB...", "..BSssssssssSB..", "..BSSSSSSSSSSB..",
                "..KSWKWSSWKWSS..", "..KSSSSSSSSSSS..", "...KSSSssSSSK...", "....KKKKKKKK....",
                "..GGGGGGGGGGGG..", ".GGGGgWWWWgGGGG.", ".GGGgWmmmmWgGGG.", ".GGGgWWWWWWgWWK.",
                ".GGGgWWWWWWgG.K.", "..GGGgWWWWgWWK..", "...GGGGGGGGGG...", "....KKKKKKKK...."
        };

        private static final String[] SPRITE_DETECTIVE = {
                "....GGGGGGGG....", "...GggggggggG...", "..GggYYYYYYggG..", ".GGGGGGGGGGGGGG.",
                ".KKKKKKKKKKKKKK.", "..KSSSSSSSSSSK..", "..KKKKKKKKKKKK..", "..KWWKSSSSKWWK..",
                "..KSSSSSSSSSSK..", "...KSSBBBBSSK...", "..GBBKKKKKKBBG..", ".GBBBgYYYYgBBBG.",
                ".GBBBgGGGGgBBBG.", "..GBBgWWWWgBBG..", "..GBBgWWWWgBBG..", "...KKKKKKKKKK..."
        };

        private static String[] getMiniIconSprite(String iconName) {
            switch (iconName) {
                case "HOME":
                    return new String[]{
                            ".....GG.....", "....GggG....", "...GggggG...", "..GggggggG..",
                            ".GGGGGGGGGG.", "..GWWWWWWG..", "..GWGGGGWG..", "..GWGGGGWG..",
                            "..GWWYYWWG..", "..GWWYYWWG..", "..GGGGGGGG..", "............"
                    };
                case "BOOK":
                    return new String[]{
                            ".GGGGGGGGGG.", ".GWWWWWWWWG.", ".GWggggggWG.", ".GWWWWWWWWG.",
                            ".GWggggggWG.", ".GWWWWWWWWG.", ".GWggggggWG.", ".GWWWWWWWWG.",
                            ".GGGGGGGGGG.", ".GWWWWWWWWG.", ".GGGGGGGGGG.", "............"
                    };
                case "PEN":
                    return new String[]{
                            "........GGG.", ".......GggG.", "......GgggG.", ".....GgggG..",
                            "....GgggG...", "...GgggG....", "..GgggG.....", ".GYYgG......",
                            ".GYYG.......", "GKK.........", "GGGGGGGGGGG.", "............"
                    };
                case "BOOKMARK":
                    return new String[]{
                            "..GGGGGGGG..", "..GggggggG..", "..GgYYYYgG..", "..GggggggG..",
                            "..GggggggG..", "..GggggggG..", "..GggggggG..", "..GggggggG..",
                            "..GggGGggG..", "..GgG..GgG..", "..GG....GG..", "............"
                    };
                case "HEART":
                    return new String[]{
                            "............", ".GGG....GGG.", "GgggG..GgggG", "GgmggGGggggG",
                            "GgmggggggggG", "GggggggggggG", ".GggggggggG.", "..GggggggG..",
                            "...GggggG...", "....GggG....", ".....GG.....", "............"
                    };
                case "QUOTE":
                    return new String[]{
                            ".GGGGGGGGGG.", "GWWWWWWWWWWG", "GWKKWWWWKKWG", "GWKKWWWWKKWG",
                            "GWWKWWWWKWWG", "GWWWWWWWWWWG", "GWggggggggWG", "GWWWWWWWWWWG",
                            ".GGGGGGWWGGG", "......GWG...", ".....GG.....", "............"
                    };
                case "CARD":
                    return new String[]{
                            "..GGGGGGGG..", ".GWWWWWWWWG.", ".GWYYYYYYWG.", ".GWWWWWWWWG.",
                            ".GWggggggWG.", ".GWggggggWG.", ".GWWWWWWWWG.", ".GWggggggWG.",
                            ".GWWWWWWWWG.", "..GGGGGGGG..", "............", "............"
                    };
                case "WRENCH":
                    return new String[]{
                            "......GGGG..", ".....GggggG.", ".....GggGGG.", ".....GgggG..",
                            "....GgggG...", "...GgggG....", "..GgggG.....", ".GgggG......",
                            "GgggG.......", "GggG........", ".GG.........", "............"
                    };
                case "SHIELD":
                    return new String[]{
                            ".GGGGGGGGGG.", "GggggggggggG", "GgYYYYYYYYgG", "GgYggggggYgG",
                            "GgYggggggYgG", "GgYggggggYgG", ".GgYggggYgG.", "..GgYggYgG..",
                            "...GgYYgG...", "....GggG....", ".....GG.....", "............"
                    };
                case "USER":
                    return new String[]{
                            "....GGGG....", "...GggggG...", "...GggggG...", "...GggggG...",
                            "....GGGG....", "............", "..GGGGGGGG..", ".GggggggggG.",
                            "GggggggggggG", "GggggggggggG", "GGGGGGGGGGGG", "............"
                    };
                case "SEARCH":
                    return new String[]{
                            "..GGGGGG....", ".GgWWWWgG...", "GgWmmmmWgG..", "GgWmmmmWgG..",
                            "GgWmmmmWgG..", ".GgWWWWgG...", "..GGGGGGgG..", ".......GggG.",
                            "........GggG", ".........GGG", "............", "............"
                    };
                case "MENU":
                    return new String[]{
                            "............", ".WWWWWWWWWW.", ".WWWWWWWWWW.", "............",
                            "............", ".WWWWWWWWWW.", ".WWWWWWWWWW.", "............",
                            "............", ".WWWWWWWWWW.", ".WWWWWWWWWW.", "............"
                    };
                default:
                    return new String[]{
                            ".....YY.....", ".....YY.....", "....YYYY....", ".YYYYYYYYYY.",
                            "..YYYYYYYY..", "...YYYYYY...", "...YYYYYY...", "..YYYYYYYY..",
                            "..YYY..YYY..", ".YY......YY.", "............", "............"
                    };
            }
        }

        public static ImageIcon getMenuPixelIcon(String iconName, int size) {
            String key = iconName + "_" + size;
            return iconCache.computeIfAbsent(key, k -> {
                String[] sprite = getMiniIconSprite(iconName);
                BufferedImage raw = new BufferedImage(12, 12, BufferedImage.TYPE_INT_ARGB);
                for (int y = 0; y < 12; y++) {
                    String row = sprite[y];
                    for (int x = 0; x < 12; x++) {
                        char ch = x < row.length() ? row.charAt(x) : '.';
                        if (ch != '.') {
                            raw.setRGB(x, y, mapPixelColor(ch).getRGB());
                        }
                    }
                }
                BufferedImage scaled = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
                Graphics2D g2 = scaled.createGraphics();
                g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
                g2.drawImage(raw, 0, 0, size, size, null);
                g2.dispose();
                return new ImageIcon(scaled);
            });
        }

        private static String[] getSpriteForType(String type) {
            if (type == null) return SPRITE_BOOKWORM;
            switch (type) {
                case "PIXEL_ELF": return SPRITE_ELF;
                case "PIXEL_MAGE": return SPRITE_MAGE;
                case "PIXEL_OWL": return SPRITE_OWL;
                case "PIXEL_CAT": return SPRITE_CAT;
                case "PIXEL_KNIGHT": return SPRITE_KNIGHT;
                case "PIXEL_COFFEE": return SPRITE_COFFEE;
                case "PIXEL_DETECTIVE": return SPRITE_DETECTIVE;
                default: return SPRITE_BOOKWORM;
            }
        }

        private static Color mapPixelColor(char c) {
            switch (c) {
                case 'K': return new Color(20, 42, 30);
                case 'G': return new Color(27, 67, 50);
                case 'g': return new Color(64, 145, 108);
                case 'm': return new Color(149, 213, 178);
                case 'S': return new Color(252, 224, 196);
                case 's': return new Color(224, 182, 144);
                case 'W': return Color.WHITE;
                case 'Y': return new Color(244, 196, 48);
                case 'B': return new Color(108, 74, 48);
                case 'R': return new Color(224, 112, 96);
                default: return new Color(216, 243, 220);
            }
        }

        public static ImageIcon getPixelAvatarIcon(String avatarType, int size) {
            String key = (avatarType != null ? avatarType : "PIXEL_BOOKWORM") + "_" + size;
            return avatarCache.computeIfAbsent(key, k -> {
                String[] sprite = getSpriteForType(avatarType);
                BufferedImage raw = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
                for (int y = 0; y < 16; y++) {
                    String row = sprite[y];
                    for (int x = 0; x < 16; x++) {
                        char ch = x < row.length() ? row.charAt(x) : '.';
                        raw.setRGB(x, y, mapPixelColor(ch).getRGB());
                    }
                }
                BufferedImage scaled = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
                Graphics2D g2 = scaled.createGraphics();
                g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
                g2.drawImage(raw, 0, 0, size, size, null);
                g2.setColor(Theme.PRIMARY_GREEN);
                g2.setStroke(new BasicStroke(2f));
                g2.drawRect(1, 1, size - 2, size - 2);
                g2.dispose();
                return new ImageIcon(scaled);
            });
        }

        public static ImageIcon getEpilogueLogoIcon(int size) {
            String[] logoSprite = {
                    ".......GG.......", "......GmmG......", ".....GmmmmG.....", "....GGgmmgGG....",
                    "......GggG......", ".KKKKKKggKKKKKK.", "KGWWWWWWWWWWWWGK", "KGWgggWKKWgggWGK",
                    "KGWWWWWKKWWWWWGK", "KGWgggWKKWgggWGK", "KGWWWWWKKWWWWWGK", "KGWgggWKKWgggWGK",
                    "KGWWWWWKKWWWWWGK", "KGGGGGGKKGGGGGGK", ".KKKKKKYYKKKKKK.", "......KKKK......"
            };
            BufferedImage raw = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
            for (int y = 0; y < 16; y++) {
                String row = logoSprite[y];
                for (int x = 0; x < 16; x++) {
                    char ch = row.charAt(x);
                    if (ch != '.') {
                        raw.setRGB(x, y, mapPixelColor(ch).getRGB());
                    }
                }
            }
            BufferedImage scaled = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g2 = scaled.createGraphics();
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            g2.drawImage(raw, 0, 0, size, size, null);
            g2.dispose();
            return new ImageIcon(scaled);
        }

        public static void loadBookCoverIntoLabel(JLabel targetLabel, String title, String author, String category, String thumbnailUrl, int width, int height) {
            Icon fallback = new ImageIcon(renderStylizedCover(title, author, category, width, height));
            targetLabel.setIcon(fallback);

            if (thumbnailUrl == null || thumbnailUrl.trim().isEmpty()) {
                return;
            }
            final String cleanUrl = thumbnailUrl.trim();
            BufferedImage cached = coverCache.get(cleanUrl);
            if (cached != null) {
                targetLabel.setIcon(new ImageIcon(scaleCover(cached, width, height)));
                return;
            }

            coverExecutor.submit(() -> {
                try {
                    URL url = URI.create(cleanUrl).toURL();
                    URLConnection conn = url.openConnection();
                    conn.setConnectTimeout(3000);
                    conn.setReadTimeout(3500);
                    conn.setRequestProperty("User-Agent", "Mozilla/5.0 (EPILOGUE Desktop App)");
                    BufferedImage img = ImageIO.read(conn.getInputStream());
                    if (img != null && img.getWidth() > 10 && img.getHeight() > 10) {
                        coverCache.put(cleanUrl, img);
                        BufferedImage scaled = scaleCover(img, width, height);
                        SwingUtilities.invokeLater(() -> targetLabel.setIcon(new ImageIcon(scaled)));
                    }
                } catch (Exception ignored) {
                }
            });
        }

        private static BufferedImage scaleCover(BufferedImage src, int w, int h) {
            BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g2 = out.createGraphics();
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g2.drawImage(src, 0, 0, w, h, null);
            g2.setColor(Theme.DARK_FOREST);
            g2.drawRect(0, 0, w - 1, h - 1);
            g2.dispose();
            return out;
        }

        public static BufferedImage renderStylizedCover(String title, String author, String category, int w, int h) {
            BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g2 = img.createGraphics();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int hash = Math.abs((title != null ? title.hashCode() : 17));
            Color[] palettes = {
                    new Color(27, 67, 50), new Color(45, 106, 79),
                    new Color(38, 84, 70), new Color(52, 116, 90), new Color(31, 78, 59)
            };
            Color baseColor = palettes[hash % palettes.length];

            g2.setColor(baseColor);
            g2.fillRoundRect(0, 0, w, h, 8, 8);

            g2.setColor(new Color(15, 38, 28));
            g2.fillRect(0, 0, Math.max(8, w / 12), h);

            g2.setColor(Theme.SOFT_MINT);
            g2.drawRect(Math.max(12, w / 9), 8, w - Math.max(20, w / 5), h - 16);

            if (category != null && !category.isEmpty()) {
                g2.setFont(new Font("Segoe UI", Font.PLAIN, Math.max(9, w / 14)));
                g2.setColor(new Color(183, 228, 199));
                String catShort = category.length() > 16 ? category.substring(0, 15) + "." : category;
                g2.drawString(catShort, Math.max(16, w / 7), 22);
            }

            g2.setColor(Color.WHITE);
            g2.setFont(new Font("Segoe UI", Font.BOLD, Math.max(11, w / 10)));
            String safeTitle = (title != null && !title.isEmpty()) ? title : "Epilogue Kitabı";
            FontMetrics fm = g2.getFontMetrics();
            int maxLineW = w - Math.max(28, w / 4);
            int startX = Math.max(16, w / 7);
            int curY = 42;

            String[] words = safeTitle.split("\\s+");
            StringBuilder line = new StringBuilder();
            int linesDrawn = 0;
            for (String word : words) {
                String test = line.length() == 0 ? word : line + " " + word;
                if (fm.stringWidth(test) > maxLineW && line.length() > 0) {
                    g2.drawString(line.toString(), startX, curY);
                    line = new StringBuilder(word);
                    curY += fm.getHeight();
                    linesDrawn++;
                    if (linesDrawn >= 4) break;
                } else {
                    line = new StringBuilder(test);
                }
            }
            if (line.length() > 0 && linesDrawn < 4) {
                String last = line.toString();
                if (fm.stringWidth(last) > maxLineW && last.length() > 10) {
                    last = last.substring(0, 10) + "...";
                }
                g2.drawString(last, startX, curY);
            }

            if (author != null && !author.isEmpty()) {
                g2.setFont(new Font("Segoe UI", Font.ITALIC, Math.max(9, w / 13)));
                g2.setColor(Theme.SOFT_MINT);
                String authShort = author.length() > 16 ? author.substring(0, 15) + "." : author;
                g2.drawString(authShort, startX, h - 14);
            }

            g2.dispose();
            return img;
        }
    }

    // =========================================================================
    // 4. POSTGRESQL VERİTABANI YÖNETİCİSİ (DATABASE MANAGER)
    // =========================================================================

    public static class DatabaseManager {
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
            return Paths.get(DEFAULT_PROJECT_DIR, relativePath);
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

        public void ensureDatabaseAndSchemaSetup(Consumer<String> progressCallback) throws Exception {
            if (progressCallback != null) progressCallback.accept("PostgreSQL sunucusuna bağlanılıyor...");

            boolean dbExists;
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
                if (progressCallback != null) progressCallback.accept("Veritabanı hazır!");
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
                progressCallback.accept("Kurulum tamamlandı!");
            }
        }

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
                    if (!stmt.isEmpty()) result.add(stmt);
                    current.setLength(0);
                } else {
                    current.append(c);
                }
            }
            String tail = current.toString().trim();
            if (!tail.isEmpty()) result.add(tail);
            return result;
        }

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
                    if (rs.next()) return mapUser(rs);
                }
            }
            return null;
        }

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

        public void resetPassword(String username, String newPassword) throws SQLException {
            try (Connection conn = getConnection();
                 PreparedStatement ps = conn.prepareStatement("CALL sp_reset_password(?, ?)")) {
                ps.setString(1, username.trim());
                ps.setString(2, newPassword);
                ps.execute();
            }
        }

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

        public List<User> getAllUsers() throws SQLException {
            List<User> list = new ArrayList<>();
            String sql = "SELECT u.*, r.role_code, r.role_name, r.can_manage_books, r.can_manage_users " +
                         "FROM users u JOIN roles r ON r.role_id = u.role_id ORDER BY u.user_id ASC";
            try (Connection conn = getConnection();
                 Statement st = conn.createStatement();
                 ResultSet rs = st.executeQuery(sql)) {
                while (rs.next()) list.add(mapUser(rs));
            }
            return list;
        }

        public List<User> searchUsersByUsername(String query) throws SQLException {
            List<User> list = new ArrayList<>();
            String sql = "SELECT u.*, r.role_code, r.role_name, r.can_manage_books, r.can_manage_users " +
                         "FROM users u JOIN roles r ON r.role_id = u.role_id " +
                         "WHERE LOWER(u.username) LIKE ? ORDER BY u.username ASC LIMIT 20";
            try (Connection conn = getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, "%" + query.trim().toLowerCase() + "%");
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) list.add(mapUser(rs));
                }
            }
            return list;
        }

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

        public void deleteUser(int userId) throws SQLException {
            try (Connection conn = getConnection();
                 PreparedStatement ps = conn.prepareStatement("DELETE FROM users WHERE user_id = ?")) {
                ps.setInt(1, userId);
                ps.executeUpdate();
            }
        }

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
                int addedBy = rs.getInt("added_by_user_id");
                b.addedByUserId = rs.wasNull() ? null : addedBy;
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

        public List<Book> getTodaysRecommendations(int userId, int limit) throws SQLException {
            List<Book> list = new ArrayList<>();
            String sql = "SELECT * FROM fn_get_todays_recommendations(?, ?)";
            try (Connection conn = getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, userId);
                ps.setInt(2, limit);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) list.add(mapBookFromView(rs));
                }
            }
            return list;
        }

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
                    while (rs.next()) list.add(mapBookFromView(rs));
                }
            }
            return list;
        }

        public void recordBookView(int userId, int bookId) throws SQLException {
            try (Connection conn = getConnection();
                 PreparedStatement ps = conn.prepareStatement("CALL sp_record_book_view(?, ?)")) {
                ps.setInt(1, userId);
                ps.setInt(2, bookId);
                ps.execute();
            }
        }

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
                    while (rs.next()) list.add(mapBookFromView(rs));
                }
            }
            return list;
        }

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
                    if (rs.next()) return mapBookFromView(rs);
                }
            }
            return null;
        }

        public List<Book> searchBooks(String query, int currentUserId, int limit) throws SQLException {
            List<Book> list = new ArrayList<>();
            String q = "%" + (query != null ? query.trim().toLowerCase() : "") + "%";
            String sql = "SELECT v.*, COALESCE(ub.reading_status, 'YOK') AS reading_status, COALESCE(ub.is_favorite, FALSE) AS is_favorite " +
                         "FROM v_book_details v " +
                         "LEFT JOIN user_books ub ON ub.book_id = v.book_id AND ub.user_id = ? " +
                         "WHERE LOWER(v.title) LIKE ? OR LOWER(v.authors_text) LIKE ? OR LOWER(v.category_name) LIKE ? " +
                         "ORDER BY CASE WHEN v.added_by_user_id = ? THEN 0 ELSE 1 END, v.ratings_count DESC, v.average_rating DESC LIMIT ?";
            try (Connection conn = getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, currentUserId);
                ps.setString(2, q);
                ps.setString(3, q);
                ps.setString(4, q);
                ps.setInt(5, currentUserId);
                ps.setInt(6, limit);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) list.add(mapBookFromView(rs));
                }
            }
            return list;
        }

        public List<Book> searchBooksForAuthorManagement(String query, User currentUser, boolean onlyOwnBooks, int limit) throws SQLException {
            List<Book> list = new ArrayList<>();
            String q = "%" + (query != null ? query.trim().toLowerCase() : "") + "%";
            boolean restrictToAuthor = !currentUser.canManageUsers || onlyOwnBooks;
            String sql = "SELECT v.* FROM v_book_details v " +
                         "WHERE (LOWER(v.title) LIKE ? OR LOWER(v.authors_text) LIKE ? OR LOWER(v.category_name) LIKE ?) " +
                         (restrictToAuthor ? "AND (v.added_by_user_id = ? AND LOWER(v.authors_text) = LOWER(?)) " : "") +
                         "ORDER BY CASE WHEN v.added_by_user_id = ? THEN 0 ELSE 1 END, v.book_id DESC LIMIT ?";
            try (Connection conn = getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql)) {
                int idx = 1;
                ps.setString(idx++, q);
                ps.setString(idx++, q);
                ps.setString(idx++, q);
                if (restrictToAuthor) {
                    ps.setInt(idx++, currentUser.userId);
                    ps.setString(idx++, currentUser.username);
                }
                ps.setInt(idx++, currentUser.userId);
                ps.setInt(idx, limit);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) list.add(mapBookFromView(rs));
                }
            }
            return list;
        }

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
                    while (rs.next()) list.add(rs.getString("category_name"));
                }
            }
            return list;
        }

        // Yazar yalnızca kendi kitaplarını güncelleyebilir kontrolü (Hem Java hem Stored Procedure seviyesinde)
        public void upsertBook(Integer bookId, String isbn13, String title, String subtitle,
                               String authorsCsv, String categoryName, int publishedYear,
                               int numPages, String thumbnailUrl, String description, User currentUser) throws SQLException {
            if (bookId != null && bookId > 0 && !currentUser.canManageUsers) {
                Book existing = getBookById(bookId, currentUser.userId);
                if (existing == null || existing.addedByUserId == null || existing.addedByUserId != currentUser.userId) {
                    throw new SQLException("Yetki Hatası: Yazar olarak yalnızca kendi eklediğiniz kitapları güncelleyebilirsiniz!");
                }
            }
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
                ps.setInt(11, currentUser.userId);
                ps.execute();
            }
        }

        public void deleteBook(int bookId, User currentUser) throws SQLException {
            if (!currentUser.canManageUsers) {
                Book existing = getBookById(bookId, currentUser.userId);
                if (existing == null || existing.addedByUserId == null || existing.addedByUserId != currentUser.userId) {
                    throw new SQLException("Yetki Hatası: Yazar olarak yalnızca kendi eklediğiniz kitapları silebilirsiniz!");
                }
            }
            try (Connection conn = getConnection();
                 PreparedStatement ps = conn.prepareStatement("DELETE FROM books WHERE book_id = ?")) {
                ps.setInt(1, bookId);
                ps.executeUpdate();
            }
        }

        public void setReadingStatus(int userId, int bookId, String status) throws SQLException {
            try (Connection conn = getConnection();
                 PreparedStatement ps = conn.prepareStatement("CALL sp_set_reading_status(?, ?, ?)")) {
                ps.setInt(1, userId);
                ps.setInt(2, bookId);
                ps.setString(3, status);
                ps.execute();
            }
        }

        public void toggleFavorite(int userId, int bookId) throws SQLException {
            try (Connection conn = getConnection();
                 PreparedStatement ps = conn.prepareStatement("CALL sp_toggle_favorite(?, ?)")) {
                ps.setInt(1, userId);
                ps.setInt(2, bookId);
                ps.execute();
            }
        }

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
                    while (rs.next()) list.add(mapBookFromView(rs));
                }
            }
            return list;
        }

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
                    while (rs.next()) list.add(mapBookFromView(rs));
                }
            }
            return list;
        }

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
                    while (rs.next()) list.add(mapBookFromView(rs));
                }
            }
            return list;
        }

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
                    while (rs.next()) list.add(mapEpilogue(rs));
                }
            }
            return list;
        }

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
                    while (rs.next()) list.add(mapEpilogue(rs));
                }
            }
            return list;
        }

        public void deleteEpilogue(int epilogueId) throws SQLException {
            try (Connection conn = getConnection();
                 PreparedStatement ps = conn.prepareStatement("DELETE FROM epilogues WHERE epilogue_id = ?")) {
                ps.setInt(1, epilogueId);
                ps.executeUpdate();
            }
        }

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

        public void updateQuote(int quoteId, String newQuoteText) throws SQLException {
            String sql = "UPDATE quotes SET quote_text = ? WHERE quote_id = ?";
            try (Connection conn = getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, newQuoteText.trim());
                ps.setInt(2, quoteId);
                ps.executeUpdate();
            }
        }

        public void deleteQuote(int quoteId) throws SQLException {
            try (Connection conn = getConnection();
                 PreparedStatement ps = conn.prepareStatement("DELETE FROM quotes WHERE quote_id = ?")) {
                ps.setInt(1, quoteId);
                ps.executeUpdate();
            }
        }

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
                    while (rs.next()) list.add(mapQuote(rs));
                }
            }
            return list;
        }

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
                    while (rs.next()) list.add(mapQuote(rs));
                }
            }
            return list;
        }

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
                    "Yazarlar (authors - 3NF);SELECT COUNT(*) FROM authors",
                    "Türler (categories - 3NF);SELECT COUNT(*) FROM categories",
                    "Kitap-Yazar (book_authors - 2NF);SELECT COUNT(*) FROM book_authors",
                    "Kullanıcılar (users);SELECT COUNT(*) FROM users",
                    "Kullanıcı Tipleri (roles - 3NF);SELECT COUNT(*) FROM roles",
                    "Epilogue (epilogues);SELECT COUNT(*) FROM epilogues",
                    "Alıntılar (quotes);SELECT COUNT(*) FROM quotes",
                    "Trigger Logları (audit_logs);SELECT COUNT(*) FROM audit_logs"
            };
            try (Connection conn = getConnection();
                 Statement st = conn.createStatement()) {
                for (String q : queries) {
                    String[] parts = q.split(";");
                    try (ResultSet rs = st.executeQuery(parts[1])) {
                        if (rs.next()) stats.put(parts[0], rs.getInt(1));
                    }
                }
            }
            return stats;
        }
    }

    // =========================================================================
    // 5. KULLANICI GİRİŞ, KAYIT VE ŞİFREMİ UNUTTUM EKRANI (LOGIN FRAME)
    // =========================================================================

    public static class LoginFrame extends JFrame {
        private final DatabaseManager db;
        private final CardLayout cardLayout = new CardLayout();
        private final JPanel rightCardContainer = new JPanel(cardLayout);

        private JTextField txtLoginUser;
        private JPasswordField txtLoginPass;

        public LoginFrame(DatabaseManager db) {
            this.db = db;
            setTitle("EPILOGUE - Sosyal Kütüphane ve Kitap İnceleme Platformu");
            setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            setSize(980, 650);
            setMinimumSize(new Dimension(900, 600));
            setLocationRelativeTo(null);
            initUI();
        }

        private void initUI() {
            JPanel root = new JPanel(new GridLayout(1, 2, 0, 0));

            JPanel leftBrand = new JPanel() {
                @Override
                protected void paintComponent(Graphics g) {
                    super.paintComponent(g);
                    Graphics2D g2 = (Graphics2D) g;
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    GradientPaint gp = new GradientPaint(0, 0, Theme.DARK_FOREST, getWidth(), getHeight(), Theme.PRIMARY_GREEN);
                    g2.setPaint(gp);
                    g2.fillRect(0, 0, getWidth(), getHeight());
                }
            };
            leftBrand.setLayout(new GridBagLayout());
            leftBrand.setBorder(BorderFactory.createEmptyBorder(30, 35, 30, 35));

            JPanel brandContent = new JPanel();
            brandContent.setOpaque(false);
            brandContent.setLayout(new BoxLayout(brandContent, BoxLayout.Y_AXIS));

            JLabel lblLogo = new JLabel(PixelArtRenderer.getEpilogueLogoIcon(96));
            lblLogo.setAlignmentX(Component.CENTER_ALIGNMENT);

            JLabel lblTitle = new JLabel("EPILOGUE");
            lblTitle.setFont(new Font("Segoe UI", Font.BOLD, 36));
            lblTitle.setForeground(Color.WHITE);
            lblTitle.setAlignmentX(Component.CENTER_ALIGNMENT);

            JLabel lblTagline = new JLabel("Her Kitabın Bir Sonsözü Vardır.");
            lblTagline.setFont(new Font("Segoe UI", Font.ITALIC, 15));
            lblTagline.setForeground(Theme.SOFT_MINT);
            lblTagline.setAlignmentX(Component.CENTER_ALIGNMENT);

            JPanel avatarRow = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 0));
            avatarRow.setOpaque(false);
            avatarRow.add(new JLabel(PixelArtRenderer.getPixelAvatarIcon("PIXEL_ELF", 44)));
            avatarRow.add(new JLabel(PixelArtRenderer.getPixelAvatarIcon("PIXEL_MAGE", 44)));
            avatarRow.add(new JLabel(PixelArtRenderer.getPixelAvatarIcon("PIXEL_OWL", 44)));
            avatarRow.add(new JLabel(PixelArtRenderer.getPixelAvatarIcon("PIXEL_CAT", 44)));
            avatarRow.add(new JLabel(PixelArtRenderer.getPixelAvatarIcon("PIXEL_KNIGHT", 44)));

            JButton btnDbSettings = Theme.createOutlineButton("PostgreSQL Bağlantı Ayarları");
            btnDbSettings.setIcon(PixelArtRenderer.getMenuPixelIcon("WRENCH", 18));
            btnDbSettings.setAlignmentX(Component.CENTER_ALIGNMENT);
            btnDbSettings.addActionListener(e -> showDatabaseSetupDialog(this, db, false));

            brandContent.add(lblLogo);
            brandContent.add(Box.createVerticalStrut(14));
            brandContent.add(lblTitle);
            brandContent.add(Box.createVerticalStrut(6));
            brandContent.add(lblTagline);
            brandContent.add(Box.createVerticalStrut(24));
            brandContent.add(avatarRow);
            brandContent.add(Box.createVerticalStrut(28));
            brandContent.add(btnDbSettings);

            leftBrand.add(brandContent);

            rightCardContainer.setBackground(Theme.BG_MINT_WHITE);
            rightCardContainer.add(buildLoginPanel(), "LOGIN");
            rightCardContainer.add(buildRegisterPanel(), "REGISTER");
            rightCardContainer.add(buildForgotPasswordPanel(), "FORGOT");

            root.add(leftBrand);
            root.add(rightCardContainer);
            setContentPane(root);
        }

        private JPanel buildLoginPanel() {
            JPanel outer = new JPanel(new GridBagLayout());
            outer.setBackground(Theme.BG_MINT_WHITE);

            JPanel card = new JPanel();
            card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
            card.setBackground(Color.WHITE);
            card.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(Theme.BORDER_GREEN, 1, true),
                    BorderFactory.createEmptyBorder(26, 30, 26, 30)
            ));
            card.setPreferredSize(new Dimension(420, 520));

            JLabel lblHeader = new JLabel("Giriş Ekranı");
            lblHeader.setFont(Theme.FONT_TITLE);
            lblHeader.setForeground(Theme.DARK_FOREST);
            lblHeader.setAlignmentX(Component.LEFT_ALIGNMENT);

            txtLoginUser = Theme.createPlaceholderTextField(20, "Kullanıcı adı...");
            txtLoginUser.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
            txtLoginUser.setAlignmentX(Component.LEFT_ALIGNMENT);

            txtLoginPass = Theme.createPasswordField(20);
            txtLoginPass.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
            txtLoginPass.setAlignmentX(Component.LEFT_ALIGNMENT);
            txtLoginPass.addActionListener(e -> performLogin());

            JButton btnLogin = Theme.createPrimaryButton("Giriş Yap ->");
            btnLogin.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
            btnLogin.setAlignmentX(Component.LEFT_ALIGNMENT);
            btnLogin.addActionListener(e -> performLogin());

            JPanel navButtons = new JPanel(new GridLayout(1, 2, 10, 0));
            navButtons.setOpaque(false);
            navButtons.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
            navButtons.setAlignmentX(Component.LEFT_ALIGNMENT);

            JButton btnGoRegister = Theme.createOutlineButton("Kayıt Ol");
            btnGoRegister.addActionListener(e -> cardLayout.show(rightCardContainer, "REGISTER"));

            JButton btnGoForgot = Theme.createOutlineButton("Şifremi Unuttum");
            btnGoForgot.addActionListener(e -> cardLayout.show(rightCardContainer, "FORGOT"));

            navButtons.add(btnGoRegister);
            navButtons.add(btnGoForgot);

            JPanel demoPanel = new JPanel(new GridLayout(2, 2, 6, 6));
            demoPanel.setBackground(Theme.BG_MINT_WHITE);
            demoPanel.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createTitledBorder(
                            BorderFactory.createLineBorder(Theme.BORDER_GREEN),
                            "Hızlı Demo Girişi"
                    ),
                    BorderFactory.createEmptyBorder(6, 6, 6, 6)
            ));
            demoPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 105));
            demoPanel.setAlignmentX(Component.LEFT_ALIGNMENT);

            JButton btnDemoReader = Theme.createOutlineButton("Okur: nehir");
            btnDemoReader.setFont(Theme.FONT_SMALL_BOLD);
            btnDemoReader.setIcon(PixelArtRenderer.getPixelAvatarIcon("PIXEL_ELF", 18));
            btnDemoReader.addActionListener(e -> quickLogin("nehir", "Epilogue1!"));

            JButton btnDemoAuthor = Theme.createOutlineButton("Yazar: yazar_eren");
            btnDemoAuthor.setFont(Theme.FONT_SMALL_BOLD);
            btnDemoAuthor.setIcon(PixelArtRenderer.getPixelAvatarIcon("PIXEL_MAGE", 18));
            btnDemoAuthor.addActionListener(e -> quickLogin("yazar_eren", "Epilogue1!"));

            JButton btnDemoAdmin = Theme.createOutlineButton("Küratör: admin");
            btnDemoAdmin.setFont(Theme.FONT_SMALL_BOLD);
            btnDemoAdmin.setIcon(PixelArtRenderer.getPixelAvatarIcon("PIXEL_OWL", 18));
            btnDemoAdmin.addActionListener(e -> quickLogin("admin", "Epilogue1!"));

            JButton btnDemoZeynep = Theme.createOutlineButton("Okur: zeynep");
            btnDemoZeynep.setFont(Theme.FONT_SMALL_BOLD);
            btnDemoZeynep.setIcon(PixelArtRenderer.getPixelAvatarIcon("PIXEL_CAT", 18));
            btnDemoZeynep.addActionListener(e -> quickLogin("zeynep", "Epilogue1!"));

            demoPanel.add(btnDemoReader);
            demoPanel.add(btnDemoAuthor);
            demoPanel.add(btnDemoAdmin);
            demoPanel.add(btnDemoZeynep);

            card.add(lblHeader);
            card.add(Box.createVerticalStrut(18));
            card.add(createFieldLabel("Kullanıcı Adı:"));
            card.add(Box.createVerticalStrut(6));
            card.add(txtLoginUser);
            card.add(Box.createVerticalStrut(14));
            card.add(createFieldLabel("Şifre:"));
            card.add(Box.createVerticalStrut(6));
            card.add(txtLoginPass);
            card.add(Box.createVerticalStrut(18));
            card.add(btnLogin);
            card.add(Box.createVerticalStrut(10));
            card.add(navButtons);
            card.add(Box.createVerticalStrut(20));
            card.add(demoPanel);

            outer.add(card);
            return outer;
        }

        private JPanel buildRegisterPanel() {
            JPanel outer = new JPanel(new GridBagLayout());
            outer.setBackground(Theme.BG_MINT_WHITE);

            JPanel card = new JPanel();
            card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
            card.setBackground(Color.WHITE);
            card.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(Theme.BORDER_GREEN, 1, true),
                    BorderFactory.createEmptyBorder(20, 28, 20, 28)
            ));
            card.setPreferredSize(new Dimension(420, 560));

            JLabel lblHeader = new JLabel("Kayıt Ol");
            lblHeader.setFont(Theme.FONT_SUBTITLE);
            lblHeader.setForeground(Theme.DARK_FOREST);
            lblHeader.setAlignmentX(Component.LEFT_ALIGNMENT);

            JTextField txtRegUser = Theme.createPlaceholderTextField(20, "Kullanıcı adı...");
            txtRegUser.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
            txtRegUser.setAlignmentX(Component.LEFT_ALIGNMENT);

            JTextField txtRegEmail = Theme.createPlaceholderTextField(20, "E-posta...");
            txtRegEmail.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
            txtRegEmail.setAlignmentX(Component.LEFT_ALIGNMENT);

            JPasswordField txtRegPass = Theme.createPasswordField(20);
            txtRegPass.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
            txtRegPass.setAlignmentX(Component.LEFT_ALIGNMENT);

            String[] roleOptions = {
                    "OKUR - Standart Okur",
                    "ONAYLI_YAZAR - Onaylı Yazar & Eleştirmen"
            };
            JComboBox<String> cmbRole = new JComboBox<>(roleOptions);
            cmbRole.setFont(Theme.FONT_BODY);
            cmbRole.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
            cmbRole.setAlignmentX(Component.LEFT_ALIGNMENT);

            JPanel avatarSelectPanel = new JPanel(new BorderLayout(10, 0));
            avatarSelectPanel.setOpaque(false);
            avatarSelectPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 50));
            avatarSelectPanel.setAlignmentX(Component.LEFT_ALIGNMENT);

            JLabel lblAvatarPreview = new JLabel(PixelArtRenderer.getPixelAvatarIcon(PixelArtRenderer.AVATAR_TYPES[0], 42));
            JComboBox<String> cmbAvatar = new JComboBox<>(PixelArtRenderer.AVATAR_TYPES);
            cmbAvatar.setFont(Theme.FONT_BODY);
            cmbAvatar.addActionListener(e ->
                    lblAvatarPreview.setIcon(PixelArtRenderer.getPixelAvatarIcon((String) cmbAvatar.getSelectedItem(), 42))
            );
            avatarSelectPanel.add(lblAvatarPreview, BorderLayout.WEST);
            avatarSelectPanel.add(cmbAvatar, BorderLayout.CENTER);

            JLabel lblCriteria = new JLabel();
            lblCriteria.setFont(Theme.FONT_SMALL);
            lblCriteria.setAlignmentX(Component.LEFT_ALIGNMENT);
            updateCriteriaLabel(lblCriteria, "", null);

            txtRegPass.getDocument().addDocumentListener(new DocumentListener() {
                public void insertUpdate(DocumentEvent e) { refresh(); }
                public void removeUpdate(DocumentEvent e) { refresh(); }
                public void changedUpdate(DocumentEvent e) { refresh(); }
                void refresh() {
                    updateCriteriaLabel(lblCriteria, new String(txtRegPass.getPassword()), null);
                }
            });

            JButton btnRegister = Theme.createPrimaryButton("Kayıt Ol");
            btnRegister.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
            btnRegister.setAlignmentX(Component.LEFT_ALIGNMENT);
            btnRegister.addActionListener(e -> {
                String u = txtRegUser.getText().trim();
                String em = txtRegEmail.getText().trim();
                String pw = new String(txtRegPass.getPassword());
                if (u.isEmpty() || em.isEmpty()) {
                    JOptionPane.showMessageDialog(this, "Kullanıcı adı ve e-posta zorunludur!");
                    return;
                }
                String err = Theme.validatePasswordCriteria(pw);
                if (err != null) {
                    JOptionPane.showMessageDialog(this, err);
                    return;
                }
                String roleCode = cmbRole.getSelectedIndex() == 1 ? "ONAYLI_YAZAR" : "OKUR";
                String avatar = (String) cmbAvatar.getSelectedItem();
                try {
                    db.registerUser(u, em, pw, roleCode, avatar);
                    JOptionPane.showMessageDialog(this, "Kayıt tamamlandı! Giriş yapabilirsiniz.");
                    txtLoginUser.setText(u);
                    txtLoginPass.setText(pw);
                    cardLayout.show(rightCardContainer, "LOGIN");
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(this, "Hata:\n" + ex.getMessage());
                }
            });

            JButton btnBack = Theme.createOutlineButton("<- Geri");
            btnBack.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
            btnBack.setAlignmentX(Component.LEFT_ALIGNMENT);
            btnBack.addActionListener(e -> cardLayout.show(rightCardContainer, "LOGIN"));

            card.add(lblHeader);
            card.add(Box.createVerticalStrut(10));
            card.add(createFieldLabel("Kullanıcı Adı:"));
            card.add(txtRegUser);
            card.add(Box.createVerticalStrut(6));
            card.add(createFieldLabel("E-Posta:"));
            card.add(txtRegEmail);
            card.add(Box.createVerticalStrut(6));
            card.add(createFieldLabel("Kullanıcı Tipi:"));
            card.add(cmbRole);
            card.add(Box.createVerticalStrut(6));
            card.add(createFieldLabel("Pixel Avatar:"));
            card.add(avatarSelectPanel);
            card.add(Box.createVerticalStrut(6));
            card.add(createFieldLabel("Şifre:"));
            card.add(txtRegPass);
            card.add(Box.createVerticalStrut(6));
            card.add(lblCriteria);
            card.add(Box.createVerticalStrut(10));
            card.add(btnRegister);
            card.add(Box.createVerticalStrut(6));
            card.add(btnBack);

            outer.add(card);
            return outer;
        }

        private JPanel buildForgotPasswordPanel() {
            JPanel outer = new JPanel(new GridBagLayout());
            outer.setBackground(Theme.BG_MINT_WHITE);

            JPanel card = new JPanel();
            card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
            card.setBackground(Color.WHITE);
            card.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(Theme.BORDER_GREEN, 1, true),
                    BorderFactory.createEmptyBorder(24, 28, 24, 28)
            ));
            card.setPreferredSize(new Dimension(420, 520));

            JLabel lblHeader = new JLabel("Şifremi Unuttum");
            lblHeader.setFont(Theme.FONT_TITLE);
            lblHeader.setForeground(Theme.DARK_FOREST);
            lblHeader.setAlignmentX(Component.LEFT_ALIGNMENT);

            JTextField txtForgotUser = Theme.createPlaceholderTextField(20, "Kullanıcı adı...");
            txtForgotUser.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
            txtForgotUser.setAlignmentX(Component.LEFT_ALIGNMENT);

            JPasswordField txtNewPass1 = Theme.createPasswordField(20);
            txtNewPass1.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
            txtNewPass1.setAlignmentX(Component.LEFT_ALIGNMENT);

            JPasswordField txtNewPass2 = Theme.createPasswordField(20);
            txtNewPass2.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
            txtNewPass2.setAlignmentX(Component.LEFT_ALIGNMENT);

            JLabel lblCriteria = new JLabel();
            lblCriteria.setFont(Theme.FONT_SMALL);
            lblCriteria.setAlignmentX(Component.LEFT_ALIGNMENT);
            updateCriteriaLabel(lblCriteria, "", "");

            DocumentListener dl = new DocumentListener() {
                public void insertUpdate(DocumentEvent e) { refresh(); }
                public void removeUpdate(DocumentEvent e) { refresh(); }
                public void changedUpdate(DocumentEvent e) { refresh(); }
                void refresh() {
                    updateCriteriaLabel(lblCriteria,
                            new String(txtNewPass1.getPassword()),
                            new String(txtNewPass2.getPassword()));
                }
            };
            txtNewPass1.getDocument().addDocumentListener(dl);
            txtNewPass2.getDocument().addDocumentListener(dl);

            JButton btnReset = Theme.createPrimaryButton("Şifreyi Güncelle");
            btnReset.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
            btnReset.setAlignmentX(Component.LEFT_ALIGNMENT);
            btnReset.addActionListener(e -> {
                String u = txtForgotUser.getText().trim();
                String p1 = new String(txtNewPass1.getPassword());
                String p2 = new String(txtNewPass2.getPassword());

                if (u.isEmpty()) {
                    JOptionPane.showMessageDialog(this, "Kullanıcı adınızı giriniz!");
                    return;
                }
                String err = Theme.validatePasswordCriteria(p1);
                if (err != null) {
                    JOptionPane.showMessageDialog(this, err);
                    return;
                }
                if (!p1.equals(p2)) {
                    JOptionPane.showMessageDialog(this, "Girilen iki şifre eşleşmiyor!");
                    return;
                }
                try {
                    db.resetPassword(u, p1);
                    JOptionPane.showMessageDialog(this, "Şifreniz güncellendi!");
                    txtLoginUser.setText(u);
                    txtLoginPass.setText(p1);
                    cardLayout.show(rightCardContainer, "LOGIN");
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(this, "Hata:\n" + ex.getMessage());
                }
            });

            JButton btnBack = Theme.createOutlineButton("<- Geri");
            btnBack.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
            btnBack.setAlignmentX(Component.LEFT_ALIGNMENT);
            btnBack.addActionListener(e -> cardLayout.show(rightCardContainer, "LOGIN"));

            card.add(lblHeader);
            card.add(Box.createVerticalStrut(14));
            card.add(createFieldLabel("Kullanıcı Adı:"));
            card.add(txtForgotUser);
            card.add(Box.createVerticalStrut(10));
            card.add(createFieldLabel("1. Yeni Şifre:"));
            card.add(txtNewPass1);
            card.add(Box.createVerticalStrut(10));
            card.add(createFieldLabel("2. Yeni Şifre (Tekrar):"));
            card.add(txtNewPass2);
            card.add(Box.createVerticalStrut(10));
            card.add(lblCriteria);
            card.add(Box.createVerticalStrut(14));
            card.add(btnReset);
            card.add(Box.createVerticalStrut(8));
            card.add(btnBack);

            outer.add(card);
            return outer;
        }

        private JLabel createFieldLabel(String text) {
            JLabel l = new JLabel(text);
            l.setFont(Theme.FONT_BOLD);
            l.setForeground(Theme.TEXT_DARK);
            l.setAlignmentX(Component.LEFT_ALIGNMENT);
            return l;
        }

        private void updateCriteriaLabel(JLabel lbl, String p1, String p2) {
            boolean cUpperLower = Theme.hasUpperAndLower(p1);
            boolean cSpecial = Theme.hasSpecialChar(p1);
            boolean cLen = Theme.hasMinLength8(p1);
            boolean cDigit = Theme.hasDigit(p1);

            StringBuilder html = new StringBuilder("<html><div style='background:#F3F9F5; padding:6px; border:1px solid #B7E4C7;'>");
            html.append("<b>Şifre Kriterleri:</b><br>");
            html.append(formatCrit(cUpperLower, "En az 1 büyük, 1 küçük harf")).append("<br>");
            html.append(formatCrit(cSpecial, "En az 1 özel karakter (!@#$ vb.)")).append("<br>");
            html.append(formatCrit(cLen, "En az 8 karakter")).append("<br>");
            html.append(formatCrit(cDigit, "En az 1 rakam"));
            if (p2 != null) {
                boolean match = !p1.isEmpty() && p1.equals(p2);
                html.append("<br>").append(formatCrit(match, "2 şifre birbiriyle eşleşmeli"));
            }
            html.append("</div></html>");
            lbl.setText(html.toString());
        }

        private String formatCrit(boolean ok, String text) {
            String color = ok ? "#2D6A4F" : "#C0392B";
            String mark = ok ? "[OK]" : "[X]";
            return "<span style='color:" + color + "; font-weight:bold;'>" + mark + " " + text + "</span>";
        }

        private void quickLogin(String user, String pass) {
            txtLoginUser.setText(user);
            txtLoginPass.setText(pass);
            performLogin();
        }

        private void performLogin() {
            String u = txtLoginUser.getText().trim();
            String p = new String(txtLoginPass.getPassword());
            if (u.isEmpty() || p.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Lütfen kullanıcı adı ve şifrenizi giriniz.");
                return;
            }
            try {
                User user = db.authenticate(u, p);
                if (user == null) {
                    JOptionPane.showMessageDialog(this, "Geçersiz kullanıcı adı veya şifre!");
                    return;
                }
                MainFrame mainFrame = new MainFrame(db, user);
                mainFrame.setVisible(true);
                this.dispose();
            } catch (Exception ex) {
                int ans = JOptionPane.showConfirmDialog(this,
                        "Veritabanına bağlanılamadı:\n" + ex.getMessage() + "\n\nBağlantı ayarlarını açmak ister misiniz?",
                        "Veritabanı Ayarı", JOptionPane.YES_NO_OPTION);
                if (ans == JOptionPane.YES_OPTION) {
                    showDatabaseSetupDialog(this, db, true);
                }
            }
        }

        public static boolean showDatabaseSetupDialog(Component parent, DatabaseManager db, boolean autoRunSetup) {
            JDialog dlg = new JDialog(parent instanceof Frame ? (Frame) parent : null,
                    "EPILOGUE - PostgreSQL Bağlantı Ayarları", true);
            dlg.setSize(480, 380);
            dlg.setLocationRelativeTo(parent);

            JPanel panel = new JPanel();
            panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
            panel.setBackground(Color.WHITE);
            panel.setBorder(BorderFactory.createEmptyBorder(20, 24, 20, 24));

            JTextField txtHost = Theme.createTextField(15);
            txtHost.setText(db.getHost());
            JTextField txtPort = Theme.createTextField(6);
            txtPort.setText(db.getPort());
            JTextField txtDbName = Theme.createTextField(15);
            txtDbName.setText(db.getDbName());
            JTextField txtUser = Theme.createTextField(15);
            txtUser.setText(db.getUser());
            JPasswordField txtPass = Theme.createPasswordField(15);
            txtPass.setText(db.getPassword());

            JPanel form = new JPanel(new GridLayout(5, 2, 8, 8));
            form.setOpaque(false);
            form.add(new JLabel("Sunucu (Host):"));
            form.add(txtHost);
            form.add(new JLabel("Port:"));
            form.add(txtPort);
            form.add(new JLabel("Veritabanı Adı:"));
            form.add(txtDbName);
            form.add(new JLabel("Kullanıcı (User):"));
            form.add(txtUser);
            form.add(new JLabel("PostgreSQL Şifresi:"));
            form.add(txtPass);

            JLabel lblStatus = new JLabel("Hazır.");
            lblStatus.setFont(Theme.FONT_SMALL_BOLD);
            lblStatus.setForeground(Theme.PRIMARY_GREEN);

            final boolean[] success = {false};

            JButton btnConnectAndSetup = Theme.createPrimaryButton("Bağlan ve Kaydet");
            btnConnectAndSetup.addActionListener(e -> {
                db.saveProperties(
                        txtHost.getText(), txtPort.getText(), txtDbName.getText(),
                        txtUser.getText(), new String(txtPass.getPassword())
                );
                btnConnectAndSetup.setEnabled(false);
                lblStatus.setText("Bağlanılıyor...");
                new Thread(() -> {
                    try {
                        db.ensureDatabaseAndSchemaSetup(msg ->
                                SwingUtilities.invokeLater(() -> lblStatus.setText(msg))
                        );
                        success[0] = true;
                        SwingUtilities.invokeLater(() -> {
                            JOptionPane.showMessageDialog(dlg, "Bağlantı başarılı!");
                            dlg.dispose();
                        });
                    } catch (Exception ex) {
                        SwingUtilities.invokeLater(() -> {
                            btnConnectAndSetup.setEnabled(true);
                            lblStatus.setText("Hata: " + ex.getMessage());
                            JOptionPane.showMessageDialog(dlg, "Bağlantı hatası:\n" + ex.getMessage());
                        });
                    }
                }).start();
            });

            panel.add(form);
            panel.add(Box.createVerticalStrut(14));
            panel.add(lblStatus);
            panel.add(Box.createVerticalStrut(10));
            panel.add(btnConnectAndSetup);

            dlg.setContentPane(panel);
            dlg.setVisible(true);
            return success[0];
        }
    }

    // =========================================================================
    // 6. ANA UYGULAMA EKRANLARI (MAIN FRAME)
    // =========================================================================

    public static class MainFrame extends JFrame {
        private final DatabaseManager db;
        private final User currentUser;

        private final CardLayout pageLayout = new CardLayout();
        private final JPanel pageContainer = new JPanel(pageLayout);
        private JPanel sidebarPanel;
        private boolean sidebarVisible = true;

        private JTextField txtGlobalSearch;
        private JLabel lblTopUserAvatar;
        private JLabel lblTopUsername;
        private JButton btnPrivacyToggle;

        private final JPanel libraryHomePage = new JPanel(new BorderLayout());
        private final JPanel flashcardPage = new JPanel(new BorderLayout());
        private final JPanel bookDetailPage = new JPanel(new BorderLayout());
        private final JPanel kitapligimPage = new JPanel(new BorderLayout());
        private final JPanel epiloguePage = new JPanel(new BorderLayout());
        private final JPanel tbrPage = new JPanel(new BorderLayout());
        private final JPanel favoritesPage = new JPanel(new BorderLayout());
        private final JPanel quotesPage = new JPanel(new BorderLayout());
        private final JPanel searchResultsPage = new JPanel(new BorderLayout());
        private final JPanel otherUserProfilePage = new JPanel(new BorderLayout());
        private final JPanel bookCrudPage = new JPanel(new BorderLayout());
        private final JPanel adminPanelPage = new JPanel(new BorderLayout());

        private List<Book> flashcardDeck = new ArrayList<>();
        private int flashcardIndex = 0;

        private static class ScrollablePanel extends JPanel implements Scrollable {
            public ScrollablePanel() { super(); }
            public ScrollablePanel(LayoutManager layout) { super(layout); }
            @Override public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
            @Override public int getScrollableUnitIncrement(Rectangle visibleRect, int orientation, int direction) { return 18; }
            @Override public int getScrollableBlockIncrement(Rectangle visibleRect, int orientation, int direction) { return 60; }
            @Override public boolean getScrollableTracksViewportWidth() { return true; }
            @Override public boolean getScrollableTracksViewportHeight() { return false; }
        }

        public MainFrame(DatabaseManager db, User currentUser) {
            this.db = db;
            this.currentUser = currentUser;

            setTitle("EPILOGUE - " + currentUser.username + " [" + currentUser.getRoleBadgeText() + "]");
            setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            setSize(1240, 780);
            setMinimumSize(new Dimension(1024, 680));
            setLocationRelativeTo(null);

            initUI();
            showLibraryHomePage();
        }

        private void initUI() {
            JPanel root = new JPanel(new BorderLayout());
            root.setBackground(Theme.BG_MINT_WHITE);

            root.add(buildTopBar(), BorderLayout.NORTH);

            sidebarPanel = buildSidebar();
            root.add(sidebarPanel, BorderLayout.WEST);

            pageContainer.setBackground(Theme.BG_MINT_WHITE);
            pageContainer.add(libraryHomePage, "HOME");
            pageContainer.add(flashcardPage, "FLASHCARD");
            pageContainer.add(bookDetailPage, "BOOK_DETAIL");
            pageContainer.add(kitapligimPage, "KITAPLIGIM");
            pageContainer.add(epiloguePage, "EPILOGUE");
            pageContainer.add(tbrPage, "TBR");
            pageContainer.add(favoritesPage, "FAVORITES");
            pageContainer.add(quotesPage, "QUOTES");
            pageContainer.add(searchResultsPage, "SEARCH");
            pageContainer.add(otherUserProfilePage, "OTHER_USER");
            pageContainer.add(bookCrudPage, "BOOK_CRUD");
            pageContainer.add(adminPanelPage, "ADMIN");

            root.add(pageContainer, BorderLayout.CENTER);
            setContentPane(root);
        }

        private JScrollPane wrapVerticalScroll(JComponent comp) {
            JScrollPane sp = new JScrollPane(comp, JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED, JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
            sp.setBorder(null);
            sp.getVerticalScrollBar().setUnitIncrement(18);
            return sp;
        }

        private static String truncate(String s, int maxLen) {
            if (s == null) return "";
            s = s.trim();
            return s.length() > maxLen ? s.substring(0, maxLen - 2) + ".." : s;
        }

        private JPanel buildTopBar() {
            JPanel top = new JPanel(new BorderLayout(14, 0));
            top.setBackground(Theme.DARK_FOREST);
            top.setBorder(BorderFactory.createEmptyBorder(8, 14, 8, 14));

            JPanel leftBox = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
            leftBox.setOpaque(false);

            JButton btnHamburger = Theme.createPrimaryButton("Menü");
            btnHamburger.setIcon(PixelArtRenderer.getMenuPixelIcon("MENU", 16));
            btnHamburger.addActionListener(e -> {
                sidebarVisible = !sidebarVisible;
                sidebarPanel.setVisible(sidebarVisible);
                revalidate();
            });

            JLabel lblLogo = new JLabel(" EPILOGUE", PixelArtRenderer.getEpilogueLogoIcon(30), JLabel.LEFT);
            lblLogo.setFont(new Font("Segoe UI", Font.BOLD, 19));
            lblLogo.setForeground(Color.WHITE);
            lblLogo.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            lblLogo.addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    showLibraryHomePage();
                }
            });

            leftBox.add(btnHamburger);
            leftBox.add(lblLogo);

            JPanel searchInputRow = new JPanel(new BorderLayout(6, 0));
            searchInputRow.setOpaque(false);
            searchInputRow.setBorder(BorderFactory.createEmptyBorder(2, 10, 2, 10));

            txtGlobalSearch = Theme.createPlaceholderTextField(22, "Kitap adı, tür, yazar veya @kullanıcı adı ara...");
            txtGlobalSearch.addActionListener(e -> performGlobalSearch());

            JButton btnSearch = Theme.createPrimaryButton("Ara");
            btnSearch.setIcon(PixelArtRenderer.getMenuPixelIcon("SEARCH", 15));
            btnSearch.addActionListener(e -> performGlobalSearch());

            searchInputRow.add(txtGlobalSearch, BorderLayout.CENTER);
            searchInputRow.add(btnSearch, BorderLayout.EAST);

            JPanel rightBox = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
            rightBox.setOpaque(false);

            lblTopUserAvatar = new JLabel(PixelArtRenderer.getPixelAvatarIcon(currentUser.avatarType, 34));
            lblTopUserAvatar.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            lblTopUserAvatar.addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    showProfileSettingsDialog();
                }
            });

            lblTopUsername = new JLabel("<html><div style='color:white;'><b>@" + currentUser.username + "</b><br>" +
                    "<span style='color:#D8F3DC; font-size:9px;'>" + currentUser.getRoleBadgeText() + "</span></div></html>");
            lblTopUsername.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            lblTopUsername.addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    showProfileSettingsDialog();
                }
            });

            btnPrivacyToggle = Theme.createOutlineButton(currentUser.isPublic ? "Public" : "Private");
            btnPrivacyToggle.setFont(Theme.FONT_SMALL_BOLD);
            btnPrivacyToggle.addActionListener(e -> {
                try {
                    currentUser.isPublic = !currentUser.isPublic;
                    db.updateUserPrivacy(currentUser.userId, currentUser.isPublic);
                    btnPrivacyToggle.setText(currentUser.isPublic ? "Public" : "Private");
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(this, ex.getMessage());
                }
            });

            JButton btnLogout = Theme.createOutlineButton("Çıkış");
            btnLogout.setFont(Theme.FONT_SMALL_BOLD);
            btnLogout.addActionListener(e -> {
                new LoginFrame(db).setVisible(true);
                this.dispose();
            });

            rightBox.add(lblTopUserAvatar);
            rightBox.add(lblTopUsername);
            rightBox.add(btnPrivacyToggle);
            rightBox.add(btnLogout);

            top.add(leftBox, BorderLayout.WEST);
            top.add(searchInputRow, BorderLayout.CENTER);
            top.add(rightBox, BorderLayout.EAST);
            return top;
        }

        private JPanel buildSidebar() {
            JPanel side = new JPanel();
            side.setLayout(new BoxLayout(side, BoxLayout.Y_AXIS));
            side.setBackground(Color.WHITE);
            side.setPreferredSize(new Dimension(200, 0));
            side.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 0, 1, Theme.BORDER_GREEN),
                    BorderFactory.createEmptyBorder(12, 10, 12, 10)
            ));

            JLabel lblMenuTitle = new JLabel("MENÜ");
            lblMenuTitle.setFont(Theme.FONT_SMALL_BOLD);
            lblMenuTitle.setForeground(Theme.TEXT_MUTED);
            lblMenuTitle.setBorder(BorderFactory.createEmptyBorder(0, 4, 6, 0));
            lblMenuTitle.setAlignmentX(Component.LEFT_ALIGNMENT);
            side.add(lblMenuTitle);

            side.add(createSidebarButton("HOME", "Kütüphane", this::showLibraryHomePage));
            side.add(Box.createVerticalStrut(5));
            side.add(createSidebarButton("BOOK", "Kitaplığım", this::showKitapligimPage));
            side.add(Box.createVerticalStrut(5));
            side.add(createSidebarButton("PEN", "Epilogue", this::showEpiloguePage));
            side.add(Box.createVerticalStrut(5));
            side.add(createSidebarButton("BOOKMARK", "TBR", this::showTbrPage));
            side.add(Box.createVerticalStrut(5));
            side.add(createSidebarButton("HEART", "Favorilerim", this::showFavoritesPage));
            side.add(Box.createVerticalStrut(5));
            side.add(createSidebarButton("QUOTE", "Alıntılarım", this::showQuotesPage));
            side.add(Box.createVerticalStrut(5));
            side.add(createSidebarButton("CARD", "Öneri'dir", this::showFlashcardPage));
            side.add(Box.createVerticalStrut(10));

            if (currentUser.canManageBooks || currentUser.canManageUsers) {
                JLabel lblCrudTitle = new JLabel("YÖNETİM");
                lblCrudTitle.setFont(Theme.FONT_SMALL_BOLD);
                lblCrudTitle.setForeground(Theme.TEXT_MUTED);
                lblCrudTitle.setBorder(BorderFactory.createEmptyBorder(4, 4, 4, 0));
                lblCrudTitle.setAlignmentX(Component.LEFT_ALIGNMENT);
                side.add(lblCrudTitle);
            }

            if (currentUser.canManageBooks) {
                side.add(createSidebarButton("WRENCH", "Kitap Yönetimi", this::showBookCrudPage));
                side.add(Box.createVerticalStrut(5));
            }
            if (currentUser.canManageUsers) {
                side.add(createSidebarButton("SHIELD", "Yönetici Paneli", this::showAdminPanelPage));
                side.add(Box.createVerticalStrut(5));
            }

            side.add(createSidebarButton("USER", "Profilim", this::showProfileSettingsDialog));
            side.add(Box.createVerticalGlue());

            return side;
        }

        private JButton createSidebarButton(String pixelIconName, String title, Runnable action) {
            JButton btn = Theme.createOutlineButton(title);
            btn.setIcon(PixelArtRenderer.getMenuPixelIcon(pixelIconName, 18));
            btn.setIconTextGap(8);
            btn.setHorizontalAlignment(SwingConstants.LEFT);
            btn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
            btn.setAlignmentX(Component.LEFT_ALIGNMENT);
            btn.addActionListener(e -> action.run());
            return btn;
        }

        // =====================================================================
        // SAYFA 1: KÜTÜPHANE SAYFASI
        // =====================================================================

        public void showLibraryHomePage() {
            libraryHomePage.removeAll();
            libraryHomePage.setBackground(Theme.BG_MINT_WHITE);

            ScrollablePanel content = new ScrollablePanel();
            content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
            content.setBackground(Theme.BG_MINT_WHITE);
            content.setBorder(BorderFactory.createEmptyBorder(14, 18, 18, 18));

            JPanel headerRow = new JPanel(new BorderLayout(12, 0));
            headerRow.setBackground(Color.WHITE);
            headerRow.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(Theme.BORDER_GREEN, 1, true),
                    BorderFactory.createEmptyBorder(10, 14, 10, 14)
            ));
            headerRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 68));
            headerRow.setAlignmentX(Component.LEFT_ALIGNMENT);

            JPanel welcomeLeft = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
            welcomeLeft.setOpaque(false);
            welcomeLeft.add(new JLabel(PixelArtRenderer.getPixelAvatarIcon(currentUser.avatarType, 42)));

            JLabel lblWelcome = new JLabel("Hoş geldin, " + currentUser.username + "!");
            lblWelcome.setFont(Theme.FONT_SUBTITLE);
            lblWelcome.setForeground(Theme.DARK_FOREST);
            welcomeLeft.add(lblWelcome);

            JButton btnOneridir = Theme.createPrimaryButton("Öneri'dir ->");
            btnOneridir.setIcon(PixelArtRenderer.getMenuPixelIcon("CARD", 16));
            btnOneridir.addActionListener(e -> showFlashcardPage());

            headerRow.add(welcomeLeft, BorderLayout.WEST);
            headerRow.add(btnOneridir, BorderLayout.EAST);

            content.add(headerRow);
            content.add(Box.createVerticalStrut(14));

            JLabel lblTodayTitle = new JLabel("Bugünün Önerileri", PixelArtRenderer.getMenuPixelIcon("STAR", 18), JLabel.LEFT);
            lblTodayTitle.setFont(Theme.FONT_SUBTITLE);
            lblTodayTitle.setForeground(Theme.DARK_FOREST);
            lblTodayTitle.setAlignmentX(Component.LEFT_ALIGNMENT);

            JPanel todayRow = new JPanel(new GridLayout(1, 5, 10, 0));
            todayRow.setOpaque(false);
            todayRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 235));
            todayRow.setAlignmentX(Component.LEFT_ALIGNMENT);

            try {
                List<Book> recs = db.getTodaysRecommendations(currentUser.userId, 5);
                for (Book b : recs) todayRow.add(createBookCard(b, null));
                for (int i = recs.size(); i < 5; i++) todayRow.add(createEmptySlotCard("Öneri yok"));
            } catch (Exception ex) {
                todayRow.add(new JLabel("Hata: " + ex.getMessage()));
            }

            content.add(lblTodayTitle);
            content.add(Box.createVerticalStrut(8));
            content.add(todayRow);
            content.add(Box.createVerticalStrut(18));

            JLabel lblRecentTitle = new JLabel("Son Baktıkların", PixelArtRenderer.getMenuPixelIcon("BOOK", 18), JLabel.LEFT);
            lblRecentTitle.setFont(Theme.FONT_SUBTITLE);
            lblRecentTitle.setForeground(Theme.DARK_FOREST);
            lblRecentTitle.setAlignmentX(Component.LEFT_ALIGNMENT);

            JPanel recentRow = new JPanel(new GridLayout(1, 5, 10, 0));
            recentRow.setOpaque(false);
            recentRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 235));
            recentRow.setAlignmentX(Component.LEFT_ALIGNMENT);

            try {
                List<Book> recents = db.getRecentViews(currentUser.userId, 5);
                for (Book b : recents) recentRow.add(createBookCard(b, null));
                for (int i = recents.size(); i < 5; i++) recentRow.add(createEmptySlotCard("Henüz incelenmedi"));
            } catch (Exception ex) {
                recentRow.add(new JLabel("Hata: " + ex.getMessage()));
            }

            content.add(lblRecentTitle);
            content.add(Box.createVerticalStrut(8));
            content.add(recentRow);

            libraryHomePage.add(wrapVerticalScroll(content), BorderLayout.CENTER);

            pageLayout.show(pageContainer, "HOME");
            libraryHomePage.revalidate();
            libraryHomePage.repaint();
        }

        private JPanel createBookCard(Book b, JComponent extraBottomControls) {
            JPanel card = new JPanel(new BorderLayout(0, 4));
            card.setBackground(Color.WHITE);
            card.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(Theme.BORDER_GREEN, 1, true),
                    BorderFactory.createEmptyBorder(8, 8, 8, 8)
            ));
            card.setPreferredSize(new Dimension(150, extraBottomControls != null ? 255 : 225));

            JLabel lblCover = new JLabel("", JLabel.CENTER);
            lblCover.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            PixelArtRenderer.loadBookCoverIntoLabel(lblCover, b.title, b.authorsText, b.categoryName, b.thumbnailUrl, 100, 142);
            lblCover.addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    showBookDetailPage(b.bookId);
                }
            });

            JPanel infoBox = new JPanel();
            infoBox.setOpaque(false);
            infoBox.setLayout(new BoxLayout(infoBox, BoxLayout.Y_AXIS));

            JLabel lblTitle = new JLabel(truncate(b.title, 20));
            lblTitle.setFont(Theme.FONT_BOLD);
            lblTitle.setForeground(Theme.DARK_FOREST);
            lblTitle.setAlignmentX(Component.CENTER_ALIGNMENT);
            lblTitle.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            lblTitle.addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    showBookDetailPage(b.bookId);
                }
            });

            JLabel lblAuthor = new JLabel(truncate(b.authorsText, 20));
            lblAuthor.setFont(Theme.FONT_SMALL);
            lblAuthor.setForeground(Theme.TEXT_MUTED);
            lblAuthor.setAlignmentX(Component.CENTER_ALIGNMENT);

            JLabel lblMeta = new JLabel(String.format("%.2f/5 • %s", b.averageRating, truncate(b.categoryName, 14)));
            lblMeta.setFont(Theme.FONT_SMALL_BOLD);
            lblMeta.setForeground(Theme.PRIMARY_GREEN);
            lblMeta.setAlignmentX(Component.CENTER_ALIGNMENT);

            infoBox.add(lblTitle);
            infoBox.add(lblAuthor);
            infoBox.add(lblMeta);

            if (b.readingStatus != null && !"YOK".equals(b.readingStatus)) {
                JLabel lblStatus = new JLabel(b.getReadingStatusLabel());
                lblStatus.setFont(Theme.FONT_SMALL_BOLD);
                lblStatus.setForeground(Theme.MEDIUM_GREEN);
                lblStatus.setAlignmentX(Component.CENTER_ALIGNMENT);
                infoBox.add(lblStatus);
            }

            if (extraBottomControls != null) {
                extraBottomControls.setAlignmentX(Component.CENTER_ALIGNMENT);
                infoBox.add(Box.createVerticalStrut(4));
                infoBox.add(extraBottomControls);
            }

            card.add(lblCover, BorderLayout.CENTER);
            card.add(infoBox, BorderLayout.SOUTH);
            return card;
        }

        private JPanel createEmptySlotCard(String text) {
            JPanel p = new JPanel(new GridBagLayout());
            p.setBackground(new Color(235, 245, 238));
            p.setBorder(BorderFactory.createLineBorder(Theme.BORDER_GREEN, 1, true));
            p.setPreferredSize(new Dimension(150, 225));
            JLabel l = new JLabel(text);
            l.setFont(Theme.FONT_SMALL);
            l.setForeground(Theme.TEXT_MUTED);
            p.add(l);
            return p;
        }

        // =====================================================================
        // SAYFA 2: ÖNERİ'DİR — DİKEY KART + YUVARLAK (<) (>) + MOUSE SÜRÜKLEME
        // =====================================================================

        public void showFlashcardPage() {
            flashcardPage.removeAll();
            flashcardPage.setBackground(Theme.BG_MINT_WHITE);

            JPanel filterBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 10));
            filterBar.setBackground(Color.WHITE);
            filterBar.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.BORDER_GREEN));

            JComboBox<String> cmbCategory = new JComboBox<>();
            cmbCategory.setFont(Theme.FONT_BODY);
            cmbCategory.setPreferredSize(new Dimension(170, 32));
            cmbCategory.addItem("Tümü");
            try {
                for (String cat : db.getTopCategories(80)) cmbCategory.addItem(cat);
            } catch (Exception ignored) {
            }

            JTextField txtAuthorFilter = Theme.createPlaceholderTextField(15, "Yazar adı...");

            String[] yearRanges = {
                    "Tüm Yıllar", "Son 5 Sene", "Son 10 Sene",
                    "2000 ve Sonrası", "1990 - 2000", "1990 Öncesi"
            };
            JComboBox<String> cmbYearRange = new JComboBox<>(yearRanges);
            cmbYearRange.setFont(Theme.FONT_BODY);

            JButton btnFilter = Theme.createPrimaryButton("Filtrele");
            btnFilter.setIcon(PixelArtRenderer.getMenuPixelIcon("CARD", 16));

            JButton btnBackHome = Theme.createOutlineButton("<- Geri");
            btnBackHome.addActionListener(e -> showLibraryHomePage());

            filterBar.add(btnBackHome);
            filterBar.add(new JLabel("Tür:"));
            filterBar.add(cmbCategory);
            filterBar.add(new JLabel("Yazar:"));
            filterBar.add(txtAuthorFilter);
            filterBar.add(new JLabel("Sene:"));
            filterBar.add(cmbYearRange);
            filterBar.add(btnFilter);

            JPanel cardStage = new JPanel(new GridBagLayout());
            cardStage.setBackground(Theme.BG_MINT_WHITE);

            Runnable loadDeck = () -> {
                String cat = (String) cmbCategory.getSelectedItem();
                String auth = txtAuthorFilter.getText().trim();
                int yMin = 0, yMax = 9999;
                int idx = cmbYearRange.getSelectedIndex();
                if (idx == 1) { yMin = 2021; yMax = 2026; }
                else if (idx == 2) { yMin = 2016; yMax = 2026; }
                else if (idx == 3) { yMin = 2000; yMax = 2026; }
                else if (idx == 4) { yMin = 1990; yMax = 2000; }
                else if (idx == 5) { yMin = 0; yMax = 1989; }

                try {
                    flashcardDeck = db.getFlashcardRecommendations(currentUser.userId, cat, auth, yMin, yMax);
                    if (flashcardDeck.isEmpty() && idx == 1) {
                        flashcardDeck = db.getFlashcardRecommendations(currentUser.userId, cat, auth, 2002, 2026);
                    }
                    flashcardIndex = 0;
                    renderCurrentFlashcard(cardStage);
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(this, "Hata: " + ex.getMessage());
                }
            };

            btnFilter.addActionListener(e -> loadDeck.run());
            txtAuthorFilter.addActionListener(e -> loadDeck.run());

            flashcardPage.add(filterBar, BorderLayout.NORTH);
            flashcardPage.add(cardStage, BorderLayout.CENTER);

            loadDeck.run();

            pageLayout.show(pageContainer, "FLASHCARD");
            flashcardPage.revalidate();
            flashcardPage.repaint();
        }

        private void renderCurrentFlashcard(JPanel stage) {
            stage.removeAll();

            if (flashcardDeck == null || flashcardDeck.isEmpty() || flashcardIndex >= flashcardDeck.size()) {
                JPanel emptyCard = new JPanel();
                emptyCard.setBackground(Color.WHITE);
                emptyCard.setBorder(Theme.cardBorder());
                JLabel l = new JLabel("Seçilen filtrelere uygun flashcard kalmadı.");
                l.setFont(Theme.FONT_SUBTITLE);
                l.setForeground(Theme.DARK_FOREST);
                emptyCard.add(l);
                stage.add(emptyCard);
                stage.revalidate();
                stage.repaint();
                return;
            }

            Book b = flashcardDeck.get(flashcardIndex);

            Runnable swipeLeftAction = () -> {
                flashcardIndex++;
                renderCurrentFlashcard(stage);
            };

            Runnable swipeRightAction = () -> {
                try {
                    db.setReadingStatus(currentUser.userId, b.bookId, "TBR");
                    flashcardIndex++;
                    renderCurrentFlashcard(stage);
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(this, "Hata: " + ex.getMessage());
                }
            };

            // Çiziminizdeki düzen: Sol yuvarlak (<)  |  Ortada Dikey Dikdörtgen Kart  |  Sağ yuvarlak (>)
            JPanel stageCanvas = new JPanel(null);
            stageCanvas.setOpaque(false);
            int canvasW = 760;
            int canvasH = 540;
            stageCanvas.setPreferredSize(new Dimension(canvasW, canvasH));

            int cardW = 340;
            int cardH = 500;
            int baseCardX = (canvasW - cardW) / 2;
            int baseCardY = (canvasH - cardH) / 2;

            // Sol Yuvarlak (<) Butonu
            JButton btnLeftCircle = Theme.createCircleArrowButton("<", false);
            btnLeftCircle.setToolTipText("Sola Kaydır: Sonrakine Geç");
            btnLeftCircle.setBounds(baseCardX - 115, (canvasH - 68) / 2, 68, 68);
            btnLeftCircle.addActionListener(e -> swipeLeftAction.run());

            // Sağ Yuvarlak (>) Butonu
            JButton btnRightCircle = Theme.createCircleArrowButton(">", true);
            btnRightCircle.setToolTipText("Sağa Kaydır: TBR'e Ekle");
            btnRightCircle.setBounds(baseCardX + cardW + 47, (canvasH - 68) / 2, 68, 68);
            btnRightCircle.addActionListener(e -> swipeRightAction.run());

            // Ortadaki Dikey Dikdörtgen Flashcard
            JPanel verticalCard = new JPanel();
            verticalCard.setLayout(new BoxLayout(verticalCard, BoxLayout.Y_AXIS));
            verticalCard.setBackground(Color.WHITE);
            verticalCard.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(Theme.DARK_FOREST, 3, false),
                    BorderFactory.createEmptyBorder(14, 18, 14, 18)
            ));
            verticalCard.setBounds(baseCardX, baseCardY, cardW, cardH);
            verticalCard.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

            JLabel lblSwipeBadge = new JLabel((flashcardIndex + 1) + " / " + flashcardDeck.size(), JLabel.CENTER);
            lblSwipeBadge.setFont(Theme.FONT_SMALL_BOLD);
            lblSwipeBadge.setForeground(Theme.TEXT_MUTED);
            lblSwipeBadge.setAlignmentX(Component.CENTER_ALIGNMENT);

            JLabel lblCover = new JLabel("", JLabel.CENTER);
            lblCover.setAlignmentX(Component.CENTER_ALIGNMENT);
            PixelArtRenderer.loadBookCoverIntoLabel(lblCover, b.title, b.authorsText, b.categoryName, b.thumbnailUrl, 135, 190);

            JLabel lblTitle = new JLabel("<html><div style='text-align:center; width:270px;'>" + truncate(b.title, 48) + "</div></html>", JLabel.CENTER);
            lblTitle.setFont(Theme.FONT_SUBTITLE);
            lblTitle.setForeground(Theme.DARK_FOREST);
            lblTitle.setAlignmentX(Component.CENTER_ALIGNMENT);

            JLabel lblAuthorYear = new JLabel(truncate(b.authorsText, 30) + " (" + b.publishedYear + ")", JLabel.CENTER);
            lblAuthorYear.setFont(Theme.FONT_BOLD);
            lblAuthorYear.setForeground(Theme.PRIMARY_GREEN);
            lblAuthorYear.setAlignmentX(Component.CENTER_ALIGNMENT);

            JLabel lblRating = new JLabel(String.format("Puan: %.2f / 5.0  •  %s", b.averageRating, truncate(b.categoryName, 18)), JLabel.CENTER);
            lblRating.setFont(Theme.FONT_SMALL_BOLD);
            lblRating.setForeground(Theme.GOLD_STAR.darker());
            lblRating.setAlignmentX(Component.CENTER_ALIGNMENT);

            String shortSummary = b.description != null ? b.description : "Özet bulunmuyor.";
            if (shortSummary.length() > 260) {
                shortSummary = shortSummary.substring(0, 257) + "...";
            }
            JTextArea txtSummary = new JTextArea(shortSummary);
            txtSummary.setFont(Theme.FONT_SMALL);
            txtSummary.setForeground(Theme.TEXT_DARK);
            txtSummary.setBackground(Theme.BG_MINT_WHITE);
            txtSummary.setLineWrap(true);
            txtSummary.setWrapStyleWord(true);
            txtSummary.setEditable(false);
            txtSummary.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(Theme.BORDER_GREEN),
                    BorderFactory.createEmptyBorder(6, 8, 6, 8)
            ));
            txtSummary.setMaximumSize(new Dimension(300, 125));
            txtSummary.setPreferredSize(new Dimension(300, 125));
            txtSummary.setAlignmentX(Component.CENTER_ALIGNMENT);

            JButton btnOpenDetail = Theme.createOutlineButton("Kitap Sayfasına Git");
            btnOpenDetail.setFont(Theme.FONT_SMALL_BOLD);
            btnOpenDetail.setAlignmentX(Component.CENTER_ALIGNMENT);
            btnOpenDetail.addActionListener(e -> showBookDetailPage(b.bookId));

            verticalCard.add(lblSwipeBadge);
            verticalCard.add(Box.createVerticalStrut(8));
            verticalCard.add(lblCover);
            verticalCard.add(Box.createVerticalStrut(10));
            verticalCard.add(lblTitle);
            verticalCard.add(Box.createVerticalStrut(4));
            verticalCard.add(lblAuthorYear);
            verticalCard.add(Box.createVerticalStrut(3));
            verticalCard.add(lblRating);
            verticalCard.add(Box.createVerticalStrut(8));
            verticalCard.add(txtSummary);
            verticalCard.add(Box.createVerticalStrut(8));
            verticalCard.add(btnOpenDetail);

            // Mouse ile tutarak sağa veya sola canlı sürükleme (Kartın içindeki tüm bileşenlerden çalışır)
            final Point[] pressStagePt = {null};
            MouseAdapter cardDragHandler = new MouseAdapter() {
                @Override
                public void mousePressed(MouseEvent e) {
                    pressStagePt[0] = SwingUtilities.convertPoint(e.getComponent(), e.getPoint(), stageCanvas);
                }

                @Override
                public void mouseDragged(MouseEvent e) {
                    if (pressStagePt[0] == null) return;
                    Point cur = SwingUtilities.convertPoint(e.getComponent(), e.getPoint(), stageCanvas);
                    int dx = cur.x - pressStagePt[0].x;
                    verticalCard.setLocation(baseCardX + dx, baseCardY);
                    if (dx > 45) {
                        lblSwipeBadge.setText("SAĞA KAYDIR -> TBR'E EKLE");
                        lblSwipeBadge.setForeground(Theme.PRIMARY_GREEN);
                        verticalCard.setBorder(BorderFactory.createCompoundBorder(
                                BorderFactory.createLineBorder(Theme.PRIMARY_GREEN, 4, false),
                                BorderFactory.createEmptyBorder(14, 18, 14, 18)
                        ));
                    } else if (dx < -45) {
                        lblSwipeBadge.setText("<- SOLA KAYDIR (SONRAKİNE GEÇ)");
                        lblSwipeBadge.setForeground(Theme.DANGER_RED);
                        verticalCard.setBorder(BorderFactory.createCompoundBorder(
                                BorderFactory.createLineBorder(Theme.DANGER_RED, 4, false),
                                BorderFactory.createEmptyBorder(14, 18, 14, 18)
                        ));
                    } else {
                        lblSwipeBadge.setText((flashcardIndex + 1) + " / " + flashcardDeck.size());
                        lblSwipeBadge.setForeground(Theme.TEXT_MUTED);
                        verticalCard.setBorder(BorderFactory.createCompoundBorder(
                                BorderFactory.createLineBorder(Theme.DARK_FOREST, 3, false),
                                BorderFactory.createEmptyBorder(14, 18, 14, 18)
                        ));
                    }
                    stageCanvas.repaint();
                }

                @Override
                public void mouseReleased(MouseEvent e) {
                    if (pressStagePt[0] == null) return;
                    Point rel = SwingUtilities.convertPoint(e.getComponent(), e.getPoint(), stageCanvas);
                    int dx = rel.x - pressStagePt[0].x;
                    pressStagePt[0] = null;
                    if (dx > 60) {
                        swipeRightAction.run();
                    } else if (dx < -60) {
                        swipeLeftAction.run();
                    } else {
                        verticalCard.setLocation(baseCardX, baseCardY);
                        lblSwipeBadge.setText((flashcardIndex + 1) + " / " + flashcardDeck.size());
                        lblSwipeBadge.setForeground(Theme.TEXT_MUTED);
                        verticalCard.setBorder(BorderFactory.createCompoundBorder(
                                BorderFactory.createLineBorder(Theme.DARK_FOREST, 3, false),
                                BorderFactory.createEmptyBorder(14, 18, 14, 18)
                        ));
                        stageCanvas.repaint();
                    }
                }
            };

            attachDragListeners(verticalCard, cardDragHandler, btnOpenDetail);

            stageCanvas.add(btnLeftCircle);
            stageCanvas.add(verticalCard);
            stageCanvas.add(btnRightCircle);

            stage.add(stageCanvas);
            stage.revalidate();
            stage.repaint();
        }

        private void attachDragListeners(Component comp, MouseAdapter adapter, Component exclude) {
            if (comp == exclude) return;
            comp.addMouseListener(adapter);
            comp.addMouseMotionListener(adapter);
            if (comp instanceof Container) {
                for (Component child : ((Container) comp).getComponents()) {
                    attachDragListeners(child, adapter, exclude);
                }
            }
        }

        // =====================================================================
        // SAYFA 3: KİTAP DETAY SAYFASI
        // =====================================================================

        public void showBookDetailPage(int bookId) {
            bookDetailPage.removeAll();
            bookDetailPage.setBackground(Theme.BG_MINT_WHITE);

            Book b;
            try {
                db.recordBookView(currentUser.userId, bookId);
                b = db.getBookById(bookId, currentUser.userId);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Kitap bilgileri yüklenemedi: " + ex.getMessage());
                return;
            }
            if (b == null) return;

            ScrollablePanel mainContent = new ScrollablePanel();
            mainContent.setLayout(new BoxLayout(mainContent, BoxLayout.Y_AXIS));
            mainContent.setBackground(Theme.BG_MINT_WHITE);
            mainContent.setBorder(BorderFactory.createEmptyBorder(16, 20, 22, 20));

            JPanel topBookCard = new JPanel(new BorderLayout(20, 0));
            topBookCard.setBackground(Color.WHITE);
            topBookCard.setBorder(Theme.cardBorder());
            topBookCard.setAlignmentX(Component.LEFT_ALIGNMENT);

            JPanel leftColumn = new JPanel();
            leftColumn.setOpaque(false);
            leftColumn.setLayout(new BoxLayout(leftColumn, BoxLayout.Y_AXIS));
            leftColumn.setPreferredSize(new Dimension(210, 420));

            JLabel lblCover = new JLabel("", JLabel.CENTER);
            lblCover.setAlignmentX(Component.CENTER_ALIGNMENT);
            PixelArtRenderer.loadBookCoverIntoLabel(lblCover, b.title, b.authorsText, b.categoryName, b.thumbnailUrl, 165, 235);

            JButton btnFav = b.isFavorite
                    ? Theme.createDangerButton("Favorilerden Çıkar")
                    : Theme.createPrimaryButton("Favorilere Ekle");
            btnFav.setIcon(PixelArtRenderer.getMenuPixelIcon("HEART", 15));
            btnFav.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
            btnFav.setAlignmentX(Component.CENTER_ALIGNMENT);
            btnFav.addActionListener(e -> {
                try {
                    db.toggleFavorite(currentUser.userId, b.bookId);
                    showBookDetailPage(b.bookId);
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(this, ex.getMessage());
                }
            });

            JButton btnOkudum = "OKUDUM".equals(b.readingStatus)
                    ? Theme.createPrimaryButton("[Seçili] Okudum")
                    : Theme.createOutlineButton("Okudum");
            btnOkudum.setMaximumSize(new Dimension(Integer.MAX_VALUE, 32));
            btnOkudum.setAlignmentX(Component.CENTER_ALIGNMENT);
            btnOkudum.addActionListener(e -> updateBookStatusAndReload(b.bookId, "OKUDUM"));

            JButton btnOkuyorum = "SU_AN_OKUYORUM".equals(b.readingStatus)
                    ? Theme.createPrimaryButton("[Seçili] Şu An Okuyorum")
                    : Theme.createOutlineButton("Şu An Okuyorum");
            btnOkuyorum.setMaximumSize(new Dimension(Integer.MAX_VALUE, 32));
            btnOkuyorum.setAlignmentX(Component.CENTER_ALIGNMENT);
            btnOkuyorum.addActionListener(e -> updateBookStatusAndReload(b.bookId, "SU_AN_OKUYORUM"));

            JButton btnTbr = "TBR".equals(b.readingStatus)
                    ? Theme.createPrimaryButton("[Seçili] TBR")
                    : Theme.createOutlineButton("TBR Listesine Ekle");
            btnTbr.setMaximumSize(new Dimension(Integer.MAX_VALUE, 32));
            btnTbr.setAlignmentX(Component.CENTER_ALIGNMENT);
            btnTbr.addActionListener(e -> updateBookStatusAndReload(b.bookId, "TBR"));

            leftColumn.add(lblCover);
            leftColumn.add(Box.createVerticalStrut(10));
            leftColumn.add(btnFav);
            leftColumn.add(Box.createVerticalStrut(5));
            leftColumn.add(btnOkudum);
            leftColumn.add(Box.createVerticalStrut(5));
            leftColumn.add(btnOkuyorum);
            leftColumn.add(Box.createVerticalStrut(5));
            leftColumn.add(btnTbr);

            if (b.isInKitapligim() || "TBR".equals(b.readingStatus)) {
                leftColumn.add(Box.createVerticalStrut(5));
                JButton btnRemoveShelf = Theme.createDangerButton("Kitaplığımdan Kaldır");
                btnRemoveShelf.setMaximumSize(new Dimension(Integer.MAX_VALUE, 32));
                btnRemoveShelf.setAlignmentX(Component.CENTER_ALIGNMENT);
                btnRemoveShelf.addActionListener(e -> updateBookStatusAndReload(b.bookId, "YOK"));
                leftColumn.add(btnRemoveShelf);
            }

            JPanel rightInfo = new JPanel();
            rightInfo.setOpaque(false);
            rightInfo.setLayout(new BoxLayout(rightInfo, BoxLayout.Y_AXIS));

            JLabel lblBookTitle = new JLabel(b.title + (b.subtitle != null && !b.subtitle.isEmpty() ? " - " + b.subtitle : ""));
            lblBookTitle.setFont(Theme.FONT_TITLE);
            lblBookTitle.setForeground(Theme.DARK_FOREST);
            lblBookTitle.setAlignmentX(Component.LEFT_ALIGNMENT);

            JLabel lblAuthors = new JLabel("Yazar: " + b.authorsText);
            lblAuthors.setFont(Theme.FONT_SUBTITLE);
            lblAuthors.setForeground(Theme.PRIMARY_GREEN);
            lblAuthors.setAlignmentX(Component.LEFT_ALIGNMENT);

            JPanel badgesRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
            badgesRow.setOpaque(false);
            badgesRow.setAlignmentX(Component.LEFT_ALIGNMENT);
            badgesRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));

            badgesRow.add(createInfoBadge("Tür: " + b.categoryName));
            badgesRow.add(createInfoBadge("Yıl: " + b.publishedYear));
            badgesRow.add(createInfoBadge("Sayfa: " + b.numPages));
            badgesRow.add(createInfoBadge(String.format("Genel Puan: %.2f / 5.00 (%d oy)", b.averageRating, b.ratingsCount)));

            JLabel lblDescHeader = new JLabel("Özet:");
            lblDescHeader.setFont(Theme.FONT_BOLD);
            lblDescHeader.setForeground(Theme.DARK_FOREST);
            lblDescHeader.setAlignmentX(Component.LEFT_ALIGNMENT);

            JTextArea txtDesc = new JTextArea(b.description);
            txtDesc.setFont(Theme.FONT_BODY);
            txtDesc.setForeground(Theme.TEXT_DARK);
            txtDesc.setBackground(Theme.BG_MINT_WHITE);
            txtDesc.setLineWrap(true);
            txtDesc.setWrapStyleWord(true);
            txtDesc.setEditable(false);
            txtDesc.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

            JScrollPane descScroll = new JScrollPane(txtDesc);
            descScroll.setBorder(BorderFactory.createLineBorder(Theme.BORDER_GREEN));
            descScroll.setPreferredSize(new Dimension(400, 165));
            descScroll.setAlignmentX(Component.LEFT_ALIGNMENT);

            rightInfo.add(lblBookTitle);
            rightInfo.add(Box.createVerticalStrut(4));
            rightInfo.add(lblAuthors);
            rightInfo.add(Box.createVerticalStrut(10));
            rightInfo.add(badgesRow);
            rightInfo.add(Box.createVerticalStrut(10));
            rightInfo.add(lblDescHeader);
            rightInfo.add(Box.createVerticalStrut(4));
            rightInfo.add(descScroll);

            topBookCard.add(leftColumn, BorderLayout.WEST);
            topBookCard.add(rightInfo, BorderLayout.CENTER);

            mainContent.add(topBookCard);
            mainContent.add(Box.createVerticalStrut(16));

            JPanel quotesCard = new JPanel();
            quotesCard.setLayout(new BoxLayout(quotesCard, BoxLayout.Y_AXIS));
            quotesCard.setBackground(Color.WHITE);
            quotesCard.setBorder(Theme.cardBorder());
            quotesCard.setAlignmentX(Component.LEFT_ALIGNMENT);

            JPanel quoteHeaderRow = new JPanel(new BorderLayout());
            quoteHeaderRow.setOpaque(false);
            quoteHeaderRow.setAlignmentX(Component.LEFT_ALIGNMENT);

            JLabel lblTopQuotes = new JLabel("En Popüler 3 Alıntı", PixelArtRenderer.getMenuPixelIcon("QUOTE", 18), JLabel.LEFT);
            lblTopQuotes.setFont(Theme.FONT_SUBTITLE);
            lblTopQuotes.setForeground(Theme.DARK_FOREST);

            JButton btnQuickAddQuote = Theme.createOutlineButton("+ Alıntı Ekle");
            btnQuickAddQuote.addActionListener(e -> {
                String qText = JOptionPane.showInputDialog(this, "\"" + b.title + "\" için alıntı yazınız:");
                if (qText != null && !qText.trim().isEmpty()) {
                    try {
                        db.addQuote(currentUser.userId, b.bookId, qText.trim());
                        showBookDetailPage(b.bookId);
                    } catch (Exception ex) {
                        JOptionPane.showMessageDialog(this, ex.getMessage());
                    }
                }
            });

            quoteHeaderRow.add(lblTopQuotes, BorderLayout.WEST);
            quoteHeaderRow.add(btnQuickAddQuote, BorderLayout.EAST);
            quotesCard.add(quoteHeaderRow);
            quotesCard.add(Box.createVerticalStrut(8));

            try {
                List<QuoteEntry> top3Quotes = db.getTop3QuotesForBook(b.bookId, currentUser.userId);
                if (top3Quotes.isEmpty()) {
                    JLabel lblNoQ = new JLabel("Henüz alıntı eklenmemiş.");
                    lblNoQ.setFont(Theme.FONT_BODY);
                    lblNoQ.setForeground(Theme.TEXT_MUTED);
                    lblNoQ.setAlignmentX(Component.LEFT_ALIGNMENT);
                    quotesCard.add(lblNoQ);
                } else {
                    int rank = 1;
                    for (QuoteEntry qe : top3Quotes) {
                        JPanel qRow = new JPanel(new BorderLayout(10, 0));
                        qRow.setBackground(Theme.BG_MINT_WHITE);
                        qRow.setBorder(BorderFactory.createCompoundBorder(
                                BorderFactory.createLineBorder(Theme.BORDER_GREEN),
                                BorderFactory.createEmptyBorder(8, 12, 8, 12)
                        ));
                        qRow.setAlignmentX(Component.LEFT_ALIGNMENT);

                        JLabel lblQText = new JLabel("<html><b>#" + rank + "</b> \"" + qe.quoteText + "\" - <b>" +
                                qe.bookTitle + "</b> <span style='color:#587868;'>(@" + qe.username + ")</span></html>");
                        lblQText.setFont(Theme.FONT_BODY);

                        JButton btnLike = qe.likedByCurrentUser
                                ? Theme.createPrimaryButton("Beğenildi (" + qe.likeCount + ")")
                                : Theme.createOutlineButton("Beğen (" + qe.likeCount + ")");
                        btnLike.setFont(Theme.FONT_SMALL_BOLD);
                        btnLike.addActionListener(e -> {
                            try {
                                db.toggleQuoteLike(currentUser.userId, qe.quoteId);
                                showBookDetailPage(b.bookId);
                            } catch (Exception ex) {
                                JOptionPane.showMessageDialog(this, ex.getMessage());
                            }
                        });

                        qRow.add(lblQText, BorderLayout.CENTER);
                        qRow.add(btnLike, BorderLayout.EAST);
                        quotesCard.add(qRow);
                        quotesCard.add(Box.createVerticalStrut(6));
                        rank++;
                    }
                }
            } catch (Exception ex) {
                quotesCard.add(new JLabel("Hata: " + ex.getMessage()));
            }

            mainContent.add(quotesCard);
            mainContent.add(Box.createVerticalStrut(16));

            JPanel epilogueSection = new JPanel();
            epilogueSection.setLayout(new BoxLayout(epilogueSection, BoxLayout.Y_AXIS));
            epilogueSection.setBackground(Color.WHITE);
            epilogueSection.setBorder(Theme.cardBorder());
            epilogueSection.setAlignmentX(Component.LEFT_ALIGNMENT);

            JLabel lblEpiHeader = new JLabel("Epilogue", PixelArtRenderer.getMenuPixelIcon("PEN", 18), JLabel.LEFT);
            lblEpiHeader.setFont(Theme.FONT_SUBTITLE);
            lblEpiHeader.setForeground(Theme.DARK_FOREST);
            lblEpiHeader.setAlignmentX(Component.LEFT_ALIGNMENT);

            JPanel addEpiForm = new JPanel(new BorderLayout(10, 6));
            addEpiForm.setBackground(Theme.BG_MINT_WHITE);
            addEpiForm.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(Theme.BORDER_GREEN),
                    BorderFactory.createEmptyBorder(10, 12, 10, 12)
            ));
            addEpiForm.setAlignmentX(Component.LEFT_ALIGNMENT);

            JPanel ratingTop = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
            ratingTop.setOpaque(false);
            ratingTop.add(new JLabel("Puan:"));
            String[] stars = {"5 Puan", "4 Puan", "3 Puan", "2 Puan", "1 Puan"};
            JComboBox<String> cmbRating = new JComboBox<>(stars);
            cmbRating.setFont(Theme.FONT_BOLD);
            ratingTop.add(cmbRating);

            JTextArea txtEpiInput = new JTextArea(3, 40);
            txtEpiInput.setFont(Theme.FONT_BODY);
            txtEpiInput.setLineWrap(true);
            txtEpiInput.setWrapStyleWord(true);
            txtEpiInput.setBorder(Theme.inputBorder());

            JButton btnSaveEpilogue = Theme.createPrimaryButton("Epilogue Ekle / Güncelle");
            btnSaveEpilogue.setIcon(PixelArtRenderer.getMenuPixelIcon("PEN", 15));
            btnSaveEpilogue.addActionListener(e -> {
                String comment = txtEpiInput.getText().trim();
                if (comment.isEmpty()) {
                    JOptionPane.showMessageDialog(this, "Lütfen yorum metninizi yazınız!");
                    return;
                }
                int rating = 5 - cmbRating.getSelectedIndex();
                try {
                    db.saveEpilogue(currentUser.userId, b.bookId, rating, comment);
                    showBookDetailPage(b.bookId);
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(this, ex.getMessage());
                }
            });

            addEpiForm.add(ratingTop, BorderLayout.NORTH);
            addEpiForm.add(new JScrollPane(txtEpiInput), BorderLayout.CENTER);
            addEpiForm.add(btnSaveEpilogue, BorderLayout.EAST);

            epilogueSection.add(lblEpiHeader);
            epilogueSection.add(Box.createVerticalStrut(8));
            epilogueSection.add(addEpiForm);
            epilogueSection.add(Box.createVerticalStrut(12));

            try {
                List<EpilogueEntry> epilogues = db.getBookEpilogues(b.bookId);
                if (epilogues.isEmpty()) {
                    JLabel lblEmpty = new JLabel("Henüz Epilogue yazılmamış.");
                    lblEmpty.setFont(Theme.FONT_BODY);
                    lblEmpty.setForeground(Theme.TEXT_MUTED);
                    epilogueSection.add(lblEmpty);
                } else {
                    for (EpilogueEntry ep : epilogues) {
                        if (ep.userId == currentUser.userId) {
                            txtEpiInput.setText(ep.epilogueText);
                            cmbRating.setSelectedIndex(5 - Math.max(1, Math.min(5, ep.rating)));
                        }
                        epilogueSection.add(createEpilogueReviewRow(ep, () -> showBookDetailPage(b.bookId)));
                        epilogueSection.add(Box.createVerticalStrut(6));
                    }
                }
            } catch (Exception ex) {
                epilogueSection.add(new JLabel("Hata: " + ex.getMessage()));
            }

            mainContent.add(epilogueSection);
            bookDetailPage.add(wrapVerticalScroll(mainContent), BorderLayout.CENTER);

            pageLayout.show(pageContainer, "BOOK_DETAIL");
            bookDetailPage.revalidate();
            bookDetailPage.repaint();
        }

        private void updateBookStatusAndReload(int bookId, String status) {
            try {
                db.setReadingStatus(currentUser.userId, bookId, status);
                showBookDetailPage(bookId);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage());
            }
        }

        private JLabel createInfoBadge(String text) {
            JLabel l = new JLabel(text);
            l.setFont(Theme.FONT_BOLD);
            l.setOpaque(true);
            l.setBackground(Theme.SOFT_MINT);
            l.setForeground(Theme.DARK_FOREST);
            l.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(Theme.BORDER_GREEN, 1, true),
                    BorderFactory.createEmptyBorder(4, 8, 4, 8)
            ));
            return l;
        }

        private JPanel createEpilogueReviewRow(EpilogueEntry ep, Runnable onRefresh) {
            boolean isVerifiedAuthor = "ONAYLI_YAZAR".equalsIgnoreCase(ep.userRoleCode);
            JPanel row = new JPanel(new BorderLayout(10, 4));
            row.setBackground(isVerifiedAuthor ? new Color(232, 248, 237) : Theme.BG_MINT_WHITE);
            row.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(isVerifiedAuthor ? Theme.PRIMARY_GREEN : Theme.BORDER_GREEN, isVerifiedAuthor ? 2 : 1),
                    BorderFactory.createEmptyBorder(8, 12, 8, 12)
            ));
            row.setAlignmentX(Component.LEFT_ALIGNMENT);

            JLabel lblAvatar = new JLabel(PixelArtRenderer.getPixelAvatarIcon(ep.userAvatar, 38));
            String roleTag = isVerifiedAuthor ? " <span style='color:#2D6A4F;'>[Onaylı Yazar]</span>" : "";

            JTextArea txtComment = new JTextArea(ep.epilogueText);
            txtComment.setFont(Theme.FONT_BODY);
            txtComment.setForeground(Theme.TEXT_DARK);
            txtComment.setOpaque(false);
            txtComment.setEditable(false);
            txtComment.setLineWrap(true);
            txtComment.setWrapStyleWord(true);

            JPanel centerBox = new JPanel(new BorderLayout(0, 3));
            centerBox.setOpaque(false);
            JLabel lblMeta = new JLabel("<html><b>@" + ep.username + "</b>" + roleTag +
                    "  <span style='color:#B8860B; font-weight:bold;'>Puan: " + ep.rating + "/5</span></html>");
            centerBox.add(lblMeta, BorderLayout.NORTH);
            centerBox.add(txtComment, BorderLayout.CENTER);

            row.add(lblAvatar, BorderLayout.WEST);
            row.add(centerBox, BorderLayout.CENTER);

            if (ep.userId == currentUser.userId || currentUser.canManageUsers) {
                JButton btnDel = Theme.createDangerButton("Sil");
                btnDel.addActionListener(e -> {
                    try {
                        db.deleteEpilogue(ep.epilogueId);
                        onRefresh.run();
                    } catch (Exception ex) {
                        JOptionPane.showMessageDialog(this, ex.getMessage());
                    }
                });
                row.add(btnDel, BorderLayout.EAST);
            }
            return row;
        }

        // =====================================================================
        // SAYFA 4: KİTAPLIĞIM SAYFASI
        // =====================================================================

        public void showKitapligimPage() {
            kitapligimPage.removeAll();
            kitapligimPage.setBackground(Theme.BG_MINT_WHITE);

            JPanel wrapper = new JPanel(new BorderLayout(0, 12));
            wrapper.setBackground(Theme.BG_MINT_WHITE);
            wrapper.setBorder(BorderFactory.createEmptyBorder(16, 20, 20, 20));

            JLabel lblTitle = new JLabel("Kitaplığım", PixelArtRenderer.getMenuPixelIcon("BOOK", 20), JLabel.LEFT);
            lblTitle.setFont(Theme.FONT_TITLE);
            lblTitle.setForeground(Theme.DARK_FOREST);

            ScrollablePanel gridWrap = new ScrollablePanel(new BorderLayout());
            gridWrap.setOpaque(false);
            JPanel grid = new JPanel(new GridLayout(0, 5, 10, 12));
            grid.setOpaque(false);

            try {
                List<Book> shelfBooks = db.getUserKitaplikBooks(currentUser.userId);
                if (shelfBooks.isEmpty()) {
                    grid.add(createEmptySlotCard("Henüz kitap yok"));
                } else {
                    for (Book b : shelfBooks) {
                        JPanel controls = new JPanel(new FlowLayout(FlowLayout.CENTER, 4, 0));
                        controls.setOpaque(false);

                        String toggleTarget = "OKUDUM".equals(b.readingStatus) ? "SU_AN_OKUYORUM" : "OKUDUM";
                        String toggleLabel = "OKUDUM".equals(b.readingStatus) ? "Okuyorum" : "Okudum";

                        JButton btnSwitch = Theme.createOutlineButton(toggleLabel);
                        btnSwitch.setFont(Theme.FONT_SMALL);
                        btnSwitch.addActionListener(e -> {
                            try {
                                db.setReadingStatus(currentUser.userId, b.bookId, toggleTarget);
                                showKitapligimPage();
                            } catch (Exception ex) {
                                JOptionPane.showMessageDialog(this, ex.getMessage());
                            }
                        });

                        JButton btnRemove = Theme.createDangerButton("Kaldır");
                        btnRemove.addActionListener(e -> {
                            try {
                                db.setReadingStatus(currentUser.userId, b.bookId, "YOK");
                                showKitapligimPage();
                            } catch (Exception ex) {
                                JOptionPane.showMessageDialog(this, ex.getMessage());
                            }
                        });

                        controls.add(btnSwitch);
                        controls.add(btnRemove);
                        grid.add(createBookCard(b, controls));
                    }
                }
            } catch (Exception ex) {
                grid.add(new JLabel("Hata: " + ex.getMessage()));
            }

            gridWrap.add(grid, BorderLayout.NORTH);
            wrapper.add(lblTitle, BorderLayout.NORTH);
            wrapper.add(wrapVerticalScroll(gridWrap), BorderLayout.CENTER);
            kitapligimPage.add(wrapper, BorderLayout.CENTER);

            pageLayout.show(pageContainer, "KITAPLIGIM");
            kitapligimPage.revalidate();
            kitapligimPage.repaint();
        }

        // =====================================================================
        // SAYFA 5: EPILOGUE SAYFASI
        // =====================================================================

        public void showEpiloguePage() {
            epiloguePage.removeAll();
            epiloguePage.setBackground(Theme.BG_MINT_WHITE);

            JPanel wrapper = new JPanel(new BorderLayout(0, 12));
            wrapper.setBackground(Theme.BG_MINT_WHITE);
            wrapper.setBorder(BorderFactory.createEmptyBorder(16, 20, 20, 20));

            JLabel lblTitle = new JLabel("Epilogue", PixelArtRenderer.getMenuPixelIcon("PEN", 20), JLabel.LEFT);
            lblTitle.setFont(Theme.FONT_TITLE);
            lblTitle.setForeground(Theme.DARK_FOREST);

            ScrollablePanel listPanel = new ScrollablePanel();
            listPanel.setOpaque(false);
            listPanel.setLayout(new BoxLayout(listPanel, BoxLayout.Y_AXIS));

            try {
                List<EpilogueEntry> myEpilogues = db.getUserEpilogues(currentUser.userId);
                if (myEpilogues.isEmpty()) {
                    JLabel lblEmpty = new JLabel("Henüz Epilogue yazmadınız.");
                    lblEmpty.setFont(Theme.FONT_SUBTITLE);
                    lblEmpty.setForeground(Theme.TEXT_MUTED);
                    listPanel.add(lblEmpty);
                } else {
                    for (EpilogueEntry ep : myEpilogues) {
                        JPanel card = new JPanel(new BorderLayout(14, 0));
                        card.setBackground(Color.WHITE);
                        card.setBorder(Theme.cardBorder());
                        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 130));

                        JLabel lblCover = new JLabel();
                        lblCover.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
                        PixelArtRenderer.loadBookCoverIntoLabel(lblCover, ep.bookTitle, ep.bookAuthors, "", ep.bookThumbnail, 68, 98);
                        lblCover.addMouseListener(new MouseAdapter() {
                            @Override
                            public void mouseClicked(MouseEvent e) {
                                showBookDetailPage(ep.bookId);
                            }
                        });

                        JPanel centerInfo = new JPanel(new BorderLayout(0, 4));
                        centerInfo.setOpaque(false);

                        JLabel lblBook = new JLabel(ep.bookTitle + " - " + ep.bookAuthors + "   (Puan: " + ep.rating + "/5)");
                        lblBook.setFont(Theme.FONT_SUBTITLE);
                        lblBook.setForeground(Theme.DARK_FOREST);
                        lblBook.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
                        lblBook.addMouseListener(new MouseAdapter() {
                            @Override
                            public void mouseClicked(MouseEvent e) {
                                showBookDetailPage(ep.bookId);
                            }
                        });

                        JTextArea txtEpi = new JTextArea(ep.epilogueText);
                        txtEpi.setFont(Theme.FONT_BODY);
                        txtEpi.setForeground(Theme.TEXT_DARK);
                        txtEpi.setOpaque(false);
                        txtEpi.setEditable(false);
                        txtEpi.setLineWrap(true);
                        txtEpi.setWrapStyleWord(true);

                        centerInfo.add(lblBook, BorderLayout.NORTH);
                        centerInfo.add(txtEpi, BorderLayout.CENTER);

                        JPanel actionBtns = new JPanel(new GridLayout(3, 1, 0, 4));
                        actionBtns.setOpaque(false);

                        JButton btnGoBook = Theme.createOutlineButton("Kitaba Git");
                        btnGoBook.setFont(Theme.FONT_SMALL_BOLD);
                        btnGoBook.addActionListener(e -> showBookDetailPage(ep.bookId));

                        JButton btnEdit = Theme.createOutlineButton("Düzenle");
                        btnEdit.setFont(Theme.FONT_SMALL_BOLD);
                        btnEdit.addActionListener(e -> showEditEpilogueDialog(ep));

                        JButton btnDelete = Theme.createDangerButton("Sil");
                        btnDelete.addActionListener(e -> {
                            try {
                                db.deleteEpilogue(ep.epilogueId);
                                showEpiloguePage();
                            } catch (Exception ex) {
                                JOptionPane.showMessageDialog(this, ex.getMessage());
                            }
                        });

                        actionBtns.add(btnGoBook);
                        actionBtns.add(btnEdit);
                        actionBtns.add(btnDelete);

                        card.add(lblCover, BorderLayout.WEST);
                        card.add(centerInfo, BorderLayout.CENTER);
                        card.add(actionBtns, BorderLayout.EAST);

                        listPanel.add(card);
                        listPanel.add(Box.createVerticalStrut(10));
                    }
                }
            } catch (Exception ex) {
                listPanel.add(new JLabel("Hata: " + ex.getMessage()));
            }

            wrapper.add(lblTitle, BorderLayout.NORTH);
            wrapper.add(wrapVerticalScroll(listPanel), BorderLayout.CENTER);
            epiloguePage.add(wrapper, BorderLayout.CENTER);

            pageLayout.show(pageContainer, "EPILOGUE");
            epiloguePage.revalidate();
            epiloguePage.repaint();
        }

        private void showEditEpilogueDialog(EpilogueEntry ep) {
            JPanel p = new JPanel(new BorderLayout(8, 8));
            String[] stars = {"5 Puan", "4 Puan", "3 Puan", "2 Puan", "1 Puan"};
            JComboBox<String> cmb = new JComboBox<>(stars);
            cmb.setSelectedIndex(5 - Math.max(1, Math.min(5, ep.rating)));

            JTextArea area = new JTextArea(ep.epilogueText, 4, 34);
            area.setLineWrap(true);
            area.setWrapStyleWord(true);

            p.add(cmb, BorderLayout.NORTH);
            p.add(new JScrollPane(area), BorderLayout.CENTER);

            int res = JOptionPane.showConfirmDialog(this, p, "Epilogue Düzenle - " + ep.bookTitle, JOptionPane.OK_CANCEL_OPTION);
            if (res == JOptionPane.OK_OPTION && !area.getText().trim().isEmpty()) {
                try {
                    int newRating = 5 - cmb.getSelectedIndex();
                    db.saveEpilogue(currentUser.userId, ep.bookId, newRating, area.getText().trim());
                    showEpiloguePage();
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(this, ex.getMessage());
                }
            }
        }

        // =====================================================================
        // SAYFA 6: TBR SAYFASI
        // =====================================================================

        public void showTbrPage() {
            tbrPage.removeAll();
            tbrPage.setBackground(Theme.BG_MINT_WHITE);

            JPanel wrapper = new JPanel(new BorderLayout(0, 12));
            wrapper.setBackground(Theme.BG_MINT_WHITE);
            wrapper.setBorder(BorderFactory.createEmptyBorder(16, 20, 20, 20));

            JLabel lblTitle = new JLabel("TBR (Okumak İstediklerim)", PixelArtRenderer.getMenuPixelIcon("BOOKMARK", 20), JLabel.LEFT);
            lblTitle.setFont(Theme.FONT_TITLE);
            lblTitle.setForeground(Theme.DARK_FOREST);

            ScrollablePanel gridWrap = new ScrollablePanel(new BorderLayout());
            gridWrap.setOpaque(false);
            JPanel grid = new JPanel(new GridLayout(0, 5, 10, 12));
            grid.setOpaque(false);

            try {
                List<Book> tbrBooks = db.getUserTbrBooks(currentUser.userId);
                if (tbrBooks.isEmpty()) {
                    grid.add(createEmptySlotCard("TBR listeniz boş"));
                } else {
                    for (Book b : tbrBooks) {
                        JPanel controls = new JPanel(new FlowLayout(FlowLayout.CENTER, 4, 0));
                        controls.setOpaque(false);

                        JButton btnStartRead = Theme.createOutlineButton("Okuyorum");
                        btnStartRead.setFont(Theme.FONT_SMALL);
                        btnStartRead.addActionListener(e -> {
                            try {
                                db.setReadingStatus(currentUser.userId, b.bookId, "SU_AN_OKUYORUM");
                                showTbrPage();
                            } catch (Exception ex) {
                                JOptionPane.showMessageDialog(this, ex.getMessage());
                            }
                        });

                        JButton btnRemove = Theme.createDangerButton("Sil");
                        btnRemove.addActionListener(e -> {
                            try {
                                db.setReadingStatus(currentUser.userId, b.bookId, "YOK");
                                showTbrPage();
                            } catch (Exception ex) {
                                JOptionPane.showMessageDialog(this, ex.getMessage());
                            }
                        });

                        controls.add(btnStartRead);
                        controls.add(btnRemove);
                        grid.add(createBookCard(b, controls));
                    }
                }
            } catch (Exception ex) {
                grid.add(new JLabel("Hata: " + ex.getMessage()));
            }

            gridWrap.add(grid, BorderLayout.NORTH);
            wrapper.add(lblTitle, BorderLayout.NORTH);
            wrapper.add(wrapVerticalScroll(gridWrap), BorderLayout.CENTER);
            tbrPage.add(wrapper, BorderLayout.CENTER);

            pageLayout.show(pageContainer, "TBR");
            tbrPage.revalidate();
            tbrPage.repaint();
        }

        // =====================================================================
        // SAYFA 7: FAVORİLERİM SAYFASI
        // =====================================================================

        public void showFavoritesPage() {
            favoritesPage.removeAll();
            favoritesPage.setBackground(Theme.BG_MINT_WHITE);

            JPanel wrapper = new JPanel(new BorderLayout(0, 12));
            wrapper.setBackground(Theme.BG_MINT_WHITE);
            wrapper.setBorder(BorderFactory.createEmptyBorder(16, 20, 20, 20));

            JLabel lblTitle = new JLabel("Favorilerim", PixelArtRenderer.getMenuPixelIcon("HEART", 20), JLabel.LEFT);
            lblTitle.setFont(Theme.FONT_TITLE);
            lblTitle.setForeground(Theme.DARK_FOREST);

            ScrollablePanel gridWrap = new ScrollablePanel(new BorderLayout());
            gridWrap.setOpaque(false);
            JPanel grid = new JPanel(new GridLayout(0, 5, 10, 12));
            grid.setOpaque(false);

            try {
                List<Book> favBooks = db.getUserFavoriteBooks(currentUser.userId);
                if (favBooks.isEmpty()) {
                    grid.add(createEmptySlotCard("Favori kitap yok"));
                } else {
                    for (Book b : favBooks) {
                        JButton btnUnfav = Theme.createDangerButton("Kaldır");
                        btnUnfav.addActionListener(e -> {
                            try {
                                db.toggleFavorite(currentUser.userId, b.bookId);
                                showFavoritesPage();
                            } catch (Exception ex) {
                                JOptionPane.showMessageDialog(this, ex.getMessage());
                            }
                        });
                        grid.add(createBookCard(b, btnUnfav));
                    }
                }
            } catch (Exception ex) {
                grid.add(new JLabel("Hata: " + ex.getMessage()));
            }

            gridWrap.add(grid, BorderLayout.NORTH);
            wrapper.add(lblTitle, BorderLayout.NORTH);
            wrapper.add(wrapVerticalScroll(gridWrap), BorderLayout.CENTER);
            favoritesPage.add(wrapper, BorderLayout.CENTER);

            pageLayout.show(pageContainer, "FAVORITES");
            favoritesPage.revalidate();
            favoritesPage.repaint();
        }

        // =====================================================================
        // SAYFA 8: ALINTILARIM SAYFASI
        // =====================================================================

        public void showQuotesPage() {
            quotesPage.removeAll();
            quotesPage.setBackground(Theme.BG_MINT_WHITE);

            JPanel wrapper = new JPanel(new BorderLayout(0, 14));
            wrapper.setBackground(Theme.BG_MINT_WHITE);
            wrapper.setBorder(BorderFactory.createEmptyBorder(16, 20, 20, 20));

            JPanel addQuoteCard = new JPanel();
            addQuoteCard.setLayout(new BoxLayout(addQuoteCard, BoxLayout.Y_AXIS));
            addQuoteCard.setBackground(Color.WHITE);
            addQuoteCard.setBorder(Theme.cardBorder());

            JLabel lblTitle = new JLabel("Alıntılarım", PixelArtRenderer.getMenuPixelIcon("QUOTE", 20), JLabel.LEFT);
            lblTitle.setFont(Theme.FONT_TITLE);
            lblTitle.setForeground(Theme.DARK_FOREST);
            lblTitle.setAlignmentX(Component.LEFT_ALIGNMENT);

            JPanel bookSearchRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
            bookSearchRow.setOpaque(false);
            bookSearchRow.setAlignmentX(Component.LEFT_ALIGNMENT);

            JTextField txtFindBook = Theme.createPlaceholderTextField(18, "Kitap adı ara...");
            JButton btnFindBook = Theme.createOutlineButton("Kitap Ara");
            btnFindBook.setIcon(PixelArtRenderer.getMenuPixelIcon("SEARCH", 15));
            JComboBox<Book> cmbFoundBooks = new JComboBox<>();
            cmbFoundBooks.setFont(Theme.FONT_BODY);
            cmbFoundBooks.setPreferredSize(new Dimension(340, 32));

            Runnable populateBookCombo = () -> {
                try {
                    cmbFoundBooks.removeAllItems();
                    List<Book> found = db.searchBooks(txtFindBook.getText().trim(), currentUser.userId, 25);
                    for (Book b : found) cmbFoundBooks.addItem(b);
                } catch (Exception ignored) {
                }
            };
            btnFindBook.addActionListener(e -> populateBookCombo.run());
            txtFindBook.addActionListener(e -> populateBookCombo.run());
            populateBookCombo.run();

            bookSearchRow.add(new JLabel("Kitap:"));
            bookSearchRow.add(txtFindBook);
            bookSearchRow.add(btnFindBook);
            bookSearchRow.add(cmbFoundBooks);

            JPanel quoteInputRow = new JPanel(new BorderLayout(8, 0));
            quoteInputRow.setOpaque(false);
            quoteInputRow.setAlignmentX(Component.LEFT_ALIGNMENT);

            JTextField txtQuoteManual = Theme.createPlaceholderTextField(30, "Alıntı cümlesini yazınız...");

            JButton btnAddQuote = Theme.createPrimaryButton("+ Alıntı Ekle");
            btnAddQuote.addActionListener(e -> {
                Book selectedBook = (Book) cmbFoundBooks.getSelectedItem();
                String qText = txtQuoteManual.getText().trim();
                if (selectedBook == null || qText.isEmpty()) {
                    JOptionPane.showMessageDialog(this, "Lütfen kitap seçip alıntı cümlesini yazınız!");
                    return;
                }
                try {
                    db.addQuote(currentUser.userId, selectedBook.bookId, qText);
                    txtQuoteManual.setText("");
                    showQuotesPage();
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(this, ex.getMessage());
                }
            });

            quoteInputRow.add(txtQuoteManual, BorderLayout.CENTER);
            quoteInputRow.add(btnAddQuote, BorderLayout.EAST);

            addQuoteCard.add(lblTitle);
            addQuoteCard.add(Box.createVerticalStrut(8));
            addQuoteCard.add(bookSearchRow);
            addQuoteCard.add(Box.createVerticalStrut(6));
            addQuoteCard.add(quoteInputRow);

            ScrollablePanel listPanel = new ScrollablePanel();
            listPanel.setOpaque(false);
            listPanel.setLayout(new BoxLayout(listPanel, BoxLayout.Y_AXIS));

            try {
                List<QuoteEntry> myQuotes = db.getUserQuotes(currentUser.userId, currentUser.userId);
                if (myQuotes.isEmpty()) {
                    JLabel lblEmpty = new JLabel("Henüz alıntı eklemediniz.");
                    lblEmpty.setFont(Theme.FONT_SUBTITLE);
                    lblEmpty.setForeground(Theme.TEXT_MUTED);
                    listPanel.add(lblEmpty);
                } else {
                    for (QuoteEntry qe : myQuotes) {
                        JPanel qCard = new JPanel(new BorderLayout(12, 0));
                        qCard.setBackground(Color.WHITE);
                        qCard.setBorder(Theme.cardBorder());
                        qCard.setMaximumSize(new Dimension(Integer.MAX_VALUE, 80));

                        JLabel lblFormattedQuote = new JLabel("<html>\"" + qe.quoteText + "\" - <b>" + qe.bookTitle + "</b> " +
                                "<span style='color:#40916C; font-size:11px;'>(" + qe.likeCount + " beğeni)</span></html>");
                        lblFormattedQuote.setFont(Theme.FONT_BODY);
                        lblFormattedQuote.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
                        lblFormattedQuote.addMouseListener(new MouseAdapter() {
                            @Override
                            public void mouseClicked(MouseEvent e) {
                                showBookDetailPage(qe.bookId);
                            }
                        });

                        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
                        btns.setOpaque(false);

                        JButton btnEdit = Theme.createOutlineButton("Düzenle");
                        btnEdit.setFont(Theme.FONT_SMALL_BOLD);
                        btnEdit.addActionListener(e -> {
                            String updated = JOptionPane.showInputDialog(this, "Alıntıyı düzenle:", qe.quoteText);
                            if (updated != null && !updated.trim().isEmpty()) {
                                try {
                                    db.updateQuote(qe.quoteId, updated.trim());
                                    showQuotesPage();
                                } catch (Exception ex) {
                                    JOptionPane.showMessageDialog(this, ex.getMessage());
                                }
                            }
                        });

                        JButton btnDel = Theme.createDangerButton("Sil");
                        btnDel.addActionListener(e -> {
                            try {
                                db.deleteQuote(qe.quoteId);
                                showQuotesPage();
                            } catch (Exception ex) {
                                JOptionPane.showMessageDialog(this, ex.getMessage());
                            }
                        });

                        btns.add(btnEdit);
                        btns.add(btnDel);

                        qCard.add(lblFormattedQuote, BorderLayout.CENTER);
                        qCard.add(btns, BorderLayout.EAST);

                        listPanel.add(qCard);
                        listPanel.add(Box.createVerticalStrut(8));
                    }
                }
            } catch (Exception ex) {
                listPanel.add(new JLabel("Hata: " + ex.getMessage()));
            }

            wrapper.add(addQuoteCard, BorderLayout.NORTH);
            wrapper.add(wrapVerticalScroll(listPanel), BorderLayout.CENTER);
            quotesPage.add(wrapper, BorderLayout.CENTER);

            pageLayout.show(pageContainer, "QUOTES");
            quotesPage.revalidate();
            quotesPage.repaint();
        }

        // =====================================================================
        // SAYFA 9: ARAMA SONUÇLARI & BAŞKA KULLANICININ KİTAPLIĞIM SAYFASI
        // =====================================================================

        private void performGlobalSearch() {
            String q = txtGlobalSearch.getText().trim();
            if (q.isEmpty()) return;

            searchResultsPage.removeAll();
            searchResultsPage.setBackground(Theme.BG_MINT_WHITE);

            ScrollablePanel content = new ScrollablePanel();
            content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
            content.setBackground(Theme.BG_MINT_WHITE);
            content.setBorder(BorderFactory.createEmptyBorder(16, 20, 20, 20));

            JLabel lblSearchHeader = new JLabel("Arama: \"" + q + "\"",
                    PixelArtRenderer.getMenuPixelIcon("SEARCH", 20), JLabel.LEFT);
            lblSearchHeader.setFont(Theme.FONT_TITLE);
            lblSearchHeader.setForeground(Theme.DARK_FOREST);
            lblSearchHeader.setAlignmentX(Component.LEFT_ALIGNMENT);
            content.add(lblSearchHeader);
            content.add(Box.createVerticalStrut(12));

            String cleanUserQuery = q.startsWith("@") ? q.substring(1) : q;

            try {
                List<User> matchedUsers = db.searchUsersByUsername(cleanUserQuery);
                if (!matchedUsers.isEmpty()) {
                    JLabel lblUsersTitle = new JLabel("Kullanıcılar (" + matchedUsers.size() + ")",
                            PixelArtRenderer.getMenuPixelIcon("USER", 18), JLabel.LEFT);
                    lblUsersTitle.setFont(Theme.FONT_SUBTITLE);
                    lblUsersTitle.setForeground(Theme.PRIMARY_GREEN);
                    lblUsersTitle.setAlignmentX(Component.LEFT_ALIGNMENT);
                    content.add(lblUsersTitle);
                    content.add(Box.createVerticalStrut(6));

                    JPanel usersRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 6));
                    usersRow.setOpaque(false);
                    usersRow.setAlignmentX(Component.LEFT_ALIGNMENT);

                    for (User u : matchedUsers) {
                        JPanel uCard = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
                        uCard.setBackground(Color.WHITE);
                        uCard.setBorder(Theme.cardBorder());
                        uCard.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

                        uCard.add(new JLabel(PixelArtRenderer.getPixelAvatarIcon(u.avatarType, 38)));
                        String privBadge = u.isPublic ? "[Public]" : "[Private]";
                        JLabel lblU = new JLabel("<html><b>@" + u.username + "</b> " + privBadge + "</html>");
                        uCard.add(lblU);

                        JButton btnViewShelf = Theme.createOutlineButton("Kitaplığım ->");
                        btnViewShelf.setFont(Theme.FONT_SMALL_BOLD);
                        btnViewShelf.addActionListener(e -> showOtherUserKitaplikPage(u));
                        uCard.add(btnViewShelf);

                        usersRow.add(uCard);
                    }
                    content.add(usersRow);
                    content.add(Box.createVerticalStrut(14));
                }
            } catch (Exception ignored) {
            }

            try {
                List<Book> matchedBooks = db.searchBooks(q, currentUser.userId, 40);
                JLabel lblBooksTitle = new JLabel("Kitaplar (" + matchedBooks.size() + ")",
                        PixelArtRenderer.getMenuPixelIcon("BOOK", 18), JLabel.LEFT);
                lblBooksTitle.setFont(Theme.FONT_SUBTITLE);
                lblBooksTitle.setForeground(Theme.DARK_FOREST);
                lblBooksTitle.setAlignmentX(Component.LEFT_ALIGNMENT);
                content.add(lblBooksTitle);
                content.add(Box.createVerticalStrut(8));

                JPanel grid = new JPanel(new GridLayout(0, 5, 10, 12));
                grid.setOpaque(false);
                grid.setAlignmentX(Component.LEFT_ALIGNMENT);

                if (matchedBooks.isEmpty()) {
                    grid.add(createEmptySlotCard("Sonuç bulunamadı"));
                } else {
                    for (Book b : matchedBooks) grid.add(createBookCard(b, null));
                }
                content.add(grid);
            } catch (Exception ex) {
                content.add(new JLabel("Hata: " + ex.getMessage()));
            }

            searchResultsPage.add(wrapVerticalScroll(content), BorderLayout.CENTER);

            pageLayout.show(pageContainer, "SEARCH");
            searchResultsPage.revalidate();
            searchResultsPage.repaint();
        }

        public void showOtherUserKitaplikPage(User targetUser) {
            otherUserProfilePage.removeAll();
            otherUserProfilePage.setBackground(Theme.BG_MINT_WHITE);

            JPanel wrapper = new JPanel(new BorderLayout(0, 12));
            wrapper.setBackground(Theme.BG_MINT_WHITE);
            wrapper.setBorder(BorderFactory.createEmptyBorder(16, 20, 20, 20));

            JPanel headerCard = new JPanel(new BorderLayout(12, 0));
            headerCard.setBackground(Color.WHITE);
            headerCard.setBorder(Theme.cardBorder());

            JPanel userBox = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 2));
            userBox.setOpaque(false);
            userBox.add(new JLabel(PixelArtRenderer.getPixelAvatarIcon(targetUser.avatarType, 44)));

            JLabel lblInfo = new JLabel("<html><b>@" + targetUser.username + " - Kitaplığım</b> (" +
                    (targetUser.isPublic ? "Public" : "Private") + ")</html>");
            lblInfo.setFont(Theme.FONT_SUBTITLE);
            userBox.add(lblInfo);

            JButton btnBack = Theme.createOutlineButton("<- Geri");
            btnBack.addActionListener(e -> pageLayout.show(pageContainer, "SEARCH"));

            headerCard.add(userBox, BorderLayout.WEST);
            headerCard.add(btnBack, BorderLayout.EAST);
            wrapper.add(headerCard, BorderLayout.NORTH);

            if (!targetUser.isPublic && targetUser.userId != currentUser.userId && !currentUser.canManageUsers) {
                JPanel privateNotice = new JPanel(new GridBagLayout());
                privateNotice.setBackground(Color.WHITE);
                privateNotice.setBorder(Theme.cardBorder());
                JLabel lblPriv = new JLabel("@" + targetUser.username + " kullanıcısının profili gizlidir (Private).");
                lblPriv.setFont(Theme.FONT_SUBTITLE);
                lblPriv.setForeground(Theme.DANGER_RED);
                privateNotice.add(lblPriv);
                wrapper.add(privateNotice, BorderLayout.CENTER);
            } else {
                ScrollablePanel gridWrap = new ScrollablePanel(new BorderLayout());
                gridWrap.setOpaque(false);
                JPanel grid = new JPanel(new GridLayout(0, 5, 10, 12));
                grid.setOpaque(false);
                try {
                    List<Book> books = db.getUserKitaplikBooks(targetUser.userId);
                    if (books.isEmpty()) {
                        grid.add(createEmptySlotCard("Henüz kitap yok"));
                    } else {
                        for (Book b : books) grid.add(createBookCard(b, null));
                    }
                } catch (Exception ex) {
                    grid.add(new JLabel("Hata: " + ex.getMessage()));
                }
                gridWrap.add(grid, BorderLayout.NORTH);
                wrapper.add(wrapVerticalScroll(gridWrap), BorderLayout.CENTER);
            }

            otherUserProfilePage.add(wrapper, BorderLayout.CENTER);
            pageLayout.show(pageContainer, "OTHER_USER");
            otherUserProfilePage.revalidate();
            otherUserProfilePage.repaint();
        }

        // =====================================================================
        // SAYFA 10: KİTAP YÖNETİMİ (CRUD) — YAZAR SADECE KENDİ KİTAPLARINI GÜNCELLEYEBİLİR
        // =====================================================================

        public void showBookCrudPage() {
            bookCrudPage.removeAll();
            bookCrudPage.setBackground(Theme.BG_MINT_WHITE);

            boolean isAuthorOnly = !currentUser.canManageUsers; // ONAYLI_YAZAR ise true, BAS_KURATOR (Admin) ise false

            JPanel wrapper = new JPanel(new BorderLayout(14, 14));
            wrapper.setBackground(Theme.BG_MINT_WHITE);
            wrapper.setBorder(BorderFactory.createEmptyBorder(16, 20, 20, 20));

            JPanel formCard = new JPanel();
            formCard.setLayout(new BoxLayout(formCard, BoxLayout.Y_AXIS));
            formCard.setBackground(Color.WHITE);
            formCard.setBorder(Theme.cardBorder());
            formCard.setPreferredSize(new Dimension(330, 0));

            JLabel lblFormTitle = new JLabel(isAuthorOnly ? "Yazar Kitaplarım (CRUD)" : "Kitap Yönetimi (CRUD)",
                    PixelArtRenderer.getMenuPixelIcon("WRENCH", 18), JLabel.LEFT);
            lblFormTitle.setFont(Theme.FONT_SUBTITLE);
            lblFormTitle.setForeground(Theme.DARK_FOREST);

            JTextField txtBookId = Theme.createTextField(10);
            txtBookId.setEditable(false);
            txtBookId.setText("(Yeni)");
            JTextField txtIsbn = Theme.createPlaceholderTextField(15, "ISBN-13...");
            JTextField txtTitle = Theme.createPlaceholderTextField(20, "Kitap adı...");
            JTextField txtSubtitle = Theme.createPlaceholderTextField(20, "Alt başlık...");
            JTextField txtAuthors = Theme.createPlaceholderTextField(20, "Yazar adı...");
            if (isAuthorOnly) {
                txtAuthors.setText(currentUser.username);
                txtAuthors.setEditable(false);
                txtAuthors.setBackground(Theme.BG_MINT_WHITE);
            }
            JTextField txtCategory = Theme.createPlaceholderTextField(20, "Tür...");
            txtCategory.setText("Fiction");
            JTextField txtYear = Theme.createTextField(6);
            txtYear.setText("2025");
            JTextField txtPages = Theme.createTextField(6);
            txtPages.setText("320");
            JTextField txtThumb = Theme.createPlaceholderTextField(20, "Kapak URL...");
            JTextArea txtDesc = new JTextArea(3, 18);
            txtDesc.setLineWrap(true);
            txtDesc.setWrapStyleWord(true);
            txtDesc.setBorder(Theme.inputBorder());

            formCard.add(lblFormTitle);
            formCard.add(Box.createVerticalStrut(8));
            formCard.add(new JLabel("ID:"));
            formCard.add(txtBookId);
            formCard.add(Box.createVerticalStrut(4));
            formCard.add(new JLabel("ISBN-13:"));
            formCard.add(txtIsbn);
            formCard.add(Box.createVerticalStrut(4));
            formCard.add(new JLabel("Kitap Adı:"));
            formCard.add(txtTitle);
            formCard.add(Box.createVerticalStrut(4));
            formCard.add(new JLabel("Alt Başlık:"));
            formCard.add(txtSubtitle);
            formCard.add(Box.createVerticalStrut(4));
            formCard.add(new JLabel("Yazar(lar):"));
            formCard.add(txtAuthors);
            formCard.add(Box.createVerticalStrut(4));
            formCard.add(new JLabel("Tür:"));
            formCard.add(txtCategory);
            formCard.add(Box.createVerticalStrut(4));

            JPanel yrPgRow = new JPanel(new GridLayout(1, 4, 4, 0));
            yrPgRow.setOpaque(false);
            yrPgRow.add(new JLabel("Yıl:"));
            yrPgRow.add(txtYear);
            yrPgRow.add(new JLabel("Sayfa:"));
            yrPgRow.add(txtPages);
            formCard.add(yrPgRow);
            formCard.add(Box.createVerticalStrut(4));
            formCard.add(new JLabel("Kapak URL:"));
            formCard.add(txtThumb);
            formCard.add(Box.createVerticalStrut(4));
            formCard.add(new JLabel("Özet:"));
            formCard.add(new JScrollPane(txtDesc));
            formCard.add(Box.createVerticalStrut(8));

            JPanel formBtns = new JPanel(new GridLayout(2, 2, 6, 6));
            formBtns.setOpaque(false);
            JButton btnCreate = Theme.createPrimaryButton("+ Yeni Ekle");
            JButton btnUpdate = Theme.createOutlineButton("Güncelle");
            JButton btnClear = Theme.createOutlineButton("Temizle");
            JButton btnDelete = Theme.createDangerButton("Sil");

            formBtns.add(btnCreate);
            formBtns.add(btnUpdate);
            formBtns.add(btnClear);
            formBtns.add(btnDelete);
            formCard.add(formBtns);

            JPanel tableCard = new JPanel(new BorderLayout(0, 8));
            tableCard.setBackground(Color.WHITE);
            tableCard.setBorder(Theme.cardBorder());

            JTextField txtFilter = Theme.createPlaceholderTextField(18, "Kitap ara...");
            JCheckBox chkOnlyMine = new JCheckBox("Sadece Kendi Kitaplarım", isAuthorOnly);
            chkOnlyMine.setOpaque(false);
            chkOnlyMine.setFont(Theme.FONT_SMALL_BOLD);
            if (isAuthorOnly) {
                chkOnlyMine.setSelected(true);
                chkOnlyMine.setVisible(false); // Yazar yalnızca kendi kitaplarını görür ve günceller
            }

            JButton btnSearchTable = Theme.createPrimaryButton("Ara");
            btnSearchTable.setIcon(PixelArtRenderer.getMenuPixelIcon("SEARCH", 15));

            JPanel searchRight = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
            searchRight.setOpaque(false);
            searchRight.add(chkOnlyMine);
            searchRight.add(btnSearchTable);

            JPanel searchBarInner = new JPanel(new BorderLayout(6, 0));
            searchBarInner.setOpaque(false);
            searchBarInner.add(txtFilter, BorderLayout.CENTER);
            searchBarInner.add(searchRight, BorderLayout.EAST);

            String[] cols = {"ID", "Kitap Adı", "Yazar", "Tür", "Yıl", "Puan", "Yetki"};
            DefaultTableModel model = new DefaultTableModel(cols, 0) {
                @Override
                public boolean isCellEditable(int row, int column) { return false; }
            };
            JTable table = new JTable(model);
            table.setRowHeight(25);
            table.setFont(Theme.FONT_BODY);
            table.getTableHeader().setFont(Theme.FONT_BOLD);

            List<Book> currentBooks = new ArrayList<>();
            Runnable loadTable = () -> {
                try {
                    model.setRowCount(0);
                    currentBooks.clear();
                    currentBooks.addAll(db.searchBooksForAuthorManagement(
                            txtFilter.getText().trim(),
                            currentUser,
                            chkOnlyMine.isSelected(),
                            100
                    ));
                    for (Book b : currentBooks) {
                        boolean isMine = (b.addedByUserId != null && b.addedByUserId == currentUser.userId);
                        String ownerText = isMine ? "Kendi Kitabım" : (currentUser.canManageUsers ? "Admin Yetkisi" : "Başka Yazar");
                        model.addRow(new Object[]{
                                b.bookId, b.title, b.authorsText, b.categoryName,
                                b.publishedYear, String.format("%.2f", b.averageRating), ownerText
                        });
                    }
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(this, ex.getMessage());
                }
            };

            table.getSelectionModel().addListSelectionListener(e -> {
                int r = table.getSelectedRow();
                if (r >= 0 && r < currentBooks.size()) {
                    Book b = currentBooks.get(r);
                    boolean isMine = (b.addedByUserId != null && b.addedByUserId == currentUser.userId
                            && b.authorsText != null && b.authorsText.equalsIgnoreCase(currentUser.username));
                    boolean canEditThisBook = currentUser.canManageUsers || isMine;

                    txtBookId.setText(String.valueOf(b.bookId));
                    txtIsbn.setText(b.isbn13 != null ? b.isbn13 : "");
                    txtTitle.setText(b.title != null ? b.title : "");
                    txtSubtitle.setText(b.subtitle != null ? b.subtitle : "");
                    txtAuthors.setText(isAuthorOnly ? currentUser.username : (b.authorsText != null ? b.authorsText : ""));
                    txtCategory.setText(b.categoryName != null ? b.categoryName : "Fiction");
                    txtYear.setText(String.valueOf(b.publishedYear));
                    txtPages.setText(String.valueOf(b.numPages));
                    txtThumb.setText(b.thumbnailUrl != null ? b.thumbnailUrl : "");
                    txtDesc.setText(b.description != null ? b.description : "");

                    btnUpdate.setEnabled(canEditThisBook);
                    btnDelete.setEnabled(canEditThisBook);
                }
            });

            btnSearchTable.addActionListener(e -> loadTable.run());
            txtFilter.addActionListener(e -> loadTable.run());
            chkOnlyMine.addActionListener(e -> loadTable.run());

            btnClear.addActionListener(e -> {
                txtBookId.setText("(Yeni)");
                txtIsbn.setText("");
                txtTitle.setText("");
                txtSubtitle.setText("");
                txtAuthors.setText(isAuthorOnly ? currentUser.username : "");
                txtCategory.setText("Fiction");
                txtYear.setText("2025");
                txtPages.setText("300");
                txtThumb.setText("");
                txtDesc.setText("");
                btnUpdate.setEnabled(true);
                btnDelete.setEnabled(true);
                table.clearSelection();
            });

            btnCreate.addActionListener(e -> {
                if (txtTitle.getText().trim().isEmpty()) {
                    JOptionPane.showMessageDialog(this, "Kitap adı zorunludur!");
                    return;
                }
                try {
                    int yr = Integer.parseInt(txtYear.getText().trim());
                    int pg = Integer.parseInt(txtPages.getText().trim());
                    db.upsertBook(null, txtIsbn.getText(), txtTitle.getText(), txtSubtitle.getText(),
                            txtAuthors.getText(), txtCategory.getText(), yr, pg, txtThumb.getText(),
                            txtDesc.getText(), currentUser);
                    loadTable.run();
                    JOptionPane.showMessageDialog(this, "Kitap kendi kitaplarınıza eklendi!");
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(this, ex.getMessage());
                }
            });

            btnUpdate.addActionListener(e -> {
                try {
                    int bid = Integer.parseInt(txtBookId.getText().trim());
                    int yr = Integer.parseInt(txtYear.getText().trim());
                    int pg = Integer.parseInt(txtPages.getText().trim());
                    db.upsertBook(bid, txtIsbn.getText(), txtTitle.getText(), txtSubtitle.getText(),
                            txtAuthors.getText(), txtCategory.getText(), yr, pg, txtThumb.getText(),
                            txtDesc.getText(), currentUser);
                    loadTable.run();
                    JOptionPane.showMessageDialog(this, "Kitap güncellendi!");
                } catch (NumberFormatException nfe) {
                    JOptionPane.showMessageDialog(this, "Lütfen önce tablodan güncellenecek kitabınızı seçin!");
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(this, ex.getMessage());
                }
            });

            btnDelete.addActionListener(e -> {
                try {
                    int bid = Integer.parseInt(txtBookId.getText().trim());
                    int ans = JOptionPane.showConfirmDialog(this, "Kitap silinsin mi?", "Sil", JOptionPane.YES_NO_OPTION);
                    if (ans == JOptionPane.YES_OPTION) {
                        db.deleteBook(bid, currentUser);
                        btnClear.doClick();
                        loadTable.run();
                    }
                } catch (NumberFormatException nfe) {
                    JOptionPane.showMessageDialog(this, "Lütfen önce tablodan bir kitap seçin!");
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(this, ex.getMessage());
                }
            });

            tableCard.add(searchBarInner, BorderLayout.NORTH);
            tableCard.add(new JScrollPane(table), BorderLayout.CENTER);

            loadTable.run();

            wrapper.add(formCard, BorderLayout.WEST);
            wrapper.add(tableCard, BorderLayout.CENTER);
            bookCrudPage.add(wrapper, BorderLayout.CENTER);

            pageLayout.show(pageContainer, "BOOK_CRUD");
            bookCrudPage.revalidate();
            bookCrudPage.repaint();
        }

        // =====================================================================
        // SAYFA 11: YÖNETİCİ PANELİ
        // =====================================================================

        public void showAdminPanelPage() {
            adminPanelPage.removeAll();
            adminPanelPage.setBackground(Theme.BG_MINT_WHITE);

            JTabbedPane tabs = new JTabbedPane();
            tabs.setFont(Theme.FONT_BOLD);
            tabs.setBorder(BorderFactory.createEmptyBorder(14, 18, 18, 18));

            JPanel userCrudPanel = new JPanel(new BorderLayout(12, 12));
            userCrudPanel.setBackground(Color.WHITE);
            userCrudPanel.setBorder(Theme.cardBorder());

            String[] uCols = {"ID", "Username", "E-Posta", "Rol", "Avatar", "Gizlilik"};
            DefaultTableModel uModel = new DefaultTableModel(uCols, 0) {
                @Override
                public boolean isCellEditable(int r, int c) { return false; }
            };
            JTable uTable = new JTable(uModel);
            uTable.setRowHeight(26);
            uTable.setFont(Theme.FONT_BODY);

            List<User> userList = new ArrayList<>();
            Runnable loadUsers = () -> {
                try {
                    uModel.setRowCount(0);
                    userList.clear();
                    userList.addAll(db.getAllUsers());
                    for (User u : userList) {
                        uModel.addRow(new Object[]{
                                u.userId, u.username, u.email, u.roleCode,
                                u.avatarType, u.isPublic ? "Public" : "Private"
                        });
                    }
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(this, ex.getMessage());
                }
            };

            JPanel uControls = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
            uControls.setOpaque(false);

            JTextField txtUName = Theme.createPlaceholderTextField(9, "Username...");
            JTextField txtUEmail = Theme.createPlaceholderTextField(12, "E-Posta...");
            JComboBox<String> cmbURole = new JComboBox<>(new String[]{"OKUR", "ONAYLI_YAZAR", "BAS_KURATOR"});
            JComboBox<String> cmbUAvatar = new JComboBox<>(PixelArtRenderer.AVATAR_TYPES);
            JCheckBox chkUPublic = new JCheckBox("Public", true);
            chkUPublic.setOpaque(false);

            JButton btnUUpdate = Theme.createPrimaryButton("Güncelle");
            JButton btnUDelete = Theme.createDangerButton("Sil");

            uTable.getSelectionModel().addListSelectionListener(e -> {
                int r = uTable.getSelectedRow();
                if (r >= 0 && r < userList.size()) {
                    User u = userList.get(r);
                    txtUName.setText(u.username);
                    txtUEmail.setText(u.email);
                    cmbURole.setSelectedItem(u.roleCode);
                    cmbUAvatar.setSelectedItem(u.avatarType);
                    chkUPublic.setSelected(u.isPublic);
                }
            });

            btnUUpdate.addActionListener(e -> {
                int r = uTable.getSelectedRow();
                if (r < 0 || r >= userList.size()) return;
                User u = userList.get(r);
                try {
                    db.adminUpdateUser(u.userId, txtUName.getText(), txtUEmail.getText(),
                            (String) cmbURole.getSelectedItem(), (String) cmbUAvatar.getSelectedItem(),
                            chkUPublic.isSelected());
                    loadUsers.run();
                    JOptionPane.showMessageDialog(this, "Kullanıcı güncellendi!");
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(this, ex.getMessage());
                }
            });

            btnUDelete.addActionListener(e -> {
                int r = uTable.getSelectedRow();
                if (r < 0 || r >= userList.size()) return;
                User u = userList.get(r);
                if (u.userId == currentUser.userId) return;
                try {
                    db.deleteUser(u.userId);
                    loadUsers.run();
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(this, ex.getMessage());
                }
            });

            uControls.add(new JLabel("Ad:"));
            uControls.add(txtUName);
            uControls.add(new JLabel("E-Posta:"));
            uControls.add(txtUEmail);
            uControls.add(new JLabel("Rol:"));
            uControls.add(cmbURole);
            uControls.add(new JLabel("Avatar:"));
            uControls.add(cmbUAvatar);
            uControls.add(chkUPublic);
            uControls.add(btnUUpdate);
            uControls.add(btnUDelete);

            loadUsers.run();
            userCrudPanel.add(new JScrollPane(uTable), BorderLayout.CENTER);
            userCrudPanel.add(uControls, BorderLayout.SOUTH);

            JPanel dbAuditPanel = new JPanel(new BorderLayout(12, 12));
            dbAuditPanel.setBackground(Color.WHITE);
            dbAuditPanel.setBorder(Theme.cardBorder());

            JPanel statsGrid = new JPanel(new GridLayout(3, 3, 8, 8));
            statsGrid.setOpaque(false);
            try {
                Map<String, Integer> stats = db.getDatabaseStats();
                for (Map.Entry<String, Integer> entry : stats.entrySet()) {
                    statsGrid.add(createInfoBadge(entry.getKey() + ": " + entry.getValue()));
                }
            } catch (Exception ignored) {
            }

            String[] aCols = {"ID", "Tablo", "İşlem", "Özet", "Tarih"};
            DefaultTableModel aModel = new DefaultTableModel(aCols, 0);
            JTable aTable = new JTable(aModel);
            aTable.setRowHeight(25);
            try {
                for (AuditLogEntry log : db.getAuditLogs(100)) {
                    aModel.addRow(new Object[]{log.logId, log.tableName, log.operationType, log.recordSummary, log.createdAt});
                }
            } catch (Exception ignored) {
            }

            dbAuditPanel.add(statsGrid, BorderLayout.NORTH);
            dbAuditPanel.add(new JScrollPane(aTable), BorderLayout.CENTER);

            tabs.addTab("Kullanıcılar (CRUD)", PixelArtRenderer.getMenuPixelIcon("USER", 16), userCrudPanel);
            tabs.addTab("Trigger Logları & İstatistikler", PixelArtRenderer.getMenuPixelIcon("SHIELD", 16), dbAuditPanel);

            adminPanelPage.add(tabs, BorderLayout.CENTER);
            pageLayout.show(pageContainer, "ADMIN");
            adminPanelPage.revalidate();
            adminPanelPage.repaint();
        }

        private void showProfileSettingsDialog() {
            JDialog dlg = new JDialog(this, "Profilim (@" + currentUser.username + ")", true);
            dlg.setSize(400, 350);
            dlg.setLocationRelativeTo(this);

            JPanel p = new JPanel();
            p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
            p.setBackground(Color.WHITE);
            p.setBorder(BorderFactory.createEmptyBorder(18, 22, 18, 22));

            JLabel lblAvatarBig = new JLabel(PixelArtRenderer.getPixelAvatarIcon(currentUser.avatarType, 60));
            lblAvatarBig.setAlignmentX(Component.CENTER_ALIGNMENT);

            JComboBox<String> cmbAvatar = new JComboBox<>(PixelArtRenderer.AVATAR_TYPES);
            cmbAvatar.setSelectedItem(currentUser.avatarType);
            cmbAvatar.addActionListener(e ->
                    lblAvatarBig.setIcon(PixelArtRenderer.getPixelAvatarIcon((String) cmbAvatar.getSelectedItem(), 60))
            );

            JTextField txtEmail = Theme.createPlaceholderTextField(18, "E-posta...");
            txtEmail.setText(currentUser.email);

            JTextField txtBio = Theme.createPlaceholderTextField(18, "Biyografi...");
            txtBio.setText(currentUser.bio != null ? currentUser.bio : "");

            JCheckBox chkPublic = new JCheckBox("Profilim Public (Herkese Açık) olsun", currentUser.isPublic);
            chkPublic.setOpaque(false);

            JButton btnSave = Theme.createPrimaryButton("Kaydet");
            btnSave.setAlignmentX(Component.CENTER_ALIGNMENT);
            btnSave.addActionListener(e -> {
                try {
                    String selAvatar = (String) cmbAvatar.getSelectedItem();
                    db.updateUserProfile(currentUser.userId, txtEmail.getText(), selAvatar, chkPublic.isSelected(), txtBio.getText());
                    currentUser.email = txtEmail.getText().trim();
                    currentUser.avatarType = selAvatar;
                    currentUser.isPublic = chkPublic.isSelected();
                    currentUser.bio = txtBio.getText().trim();

                    lblTopUserAvatar.setIcon(PixelArtRenderer.getPixelAvatarIcon(currentUser.avatarType, 34));
                    btnPrivacyToggle.setText(currentUser.isPublic ? "Public" : "Private");
                    dlg.dispose();
                    showLibraryHomePage();
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(dlg, "Hata: " + ex.getMessage());
                }
            });

            p.add(lblAvatarBig);
            p.add(Box.createVerticalStrut(10));
            p.add(new JLabel("Pixel Avatar:"));
            p.add(cmbAvatar);
            p.add(Box.createVerticalStrut(8));
            p.add(new JLabel("E-Posta:"));
            p.add(txtEmail);
            p.add(Box.createVerticalStrut(8));
            p.add(new JLabel("Biyografi:"));
            p.add(txtBio);
            p.add(Box.createVerticalStrut(8));
            p.add(chkPublic);
            p.add(Box.createVerticalStrut(12));
            p.add(btnSave);

            dlg.setContentPane(p);
            dlg.setVisible(true);
        }
    }
}
