package com.epilogue.ui;

import com.epilogue.db.DatabaseManager;
import com.epilogue.model.Models.*;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class MainFrame extends JFrame {

    private final DatabaseManager db;
    private final User currentUser;

    private final CardLayout pageLayout = new CardLayout();
    private final JPanel pageContainer = new JPanel(pageLayout);
    private JPanel sidebarPanel;
    private boolean sidebarVisible = true;

    // Üst bar bileşenleri
    private JTextField txtGlobalSearch;
    private JLabel lblTopUserAvatar;
    private JLabel lblTopUsername;
    private JButton btnPrivacyToggle;

    // Sayfa panelleri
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

    // Flashcard durumu
    private List<Book> flashcardDeck = new ArrayList<>();
    private int flashcardIndex = 0;

    public MainFrame(DatabaseManager db, User currentUser) {
        this.db = db;
        this.currentUser = currentUser;

        setTitle("EPILOGUE - " + currentUser.username + " [" + currentUser.getRoleBadgeText() + "]");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1320, 830);
        setMinimumSize(new Dimension(1120, 720));
        setLocationRelativeTo(null);

        initUI();
        showLibraryHomePage();
    }

    private void initUI() {
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(Theme.BG_MINT_WHITE);

        // 1. ÜST BAR (Açılır Menü Butonu + Açıklamalı Search Box + Kullanıcı Bilgisi)
        root.add(buildTopBar(), BorderLayout.NORTH);

        // 2. SOL AÇILIR/KAPANIR YAN MENÜ (Her butonun ne işe yaradığı altında direkt yazılı)
        sidebarPanel = buildSidebar();
        root.add(sidebarPanel, BorderLayout.WEST);

        // 3. ANA SAYFA GEÇİŞ ALANI (CardLayout)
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

    // =========================================================================
    // ÜST BAR VE AÇILIR YAN MENÜ
    // =========================================================================

    private JPanel buildTopBar() {
        JPanel top = new JPanel(new BorderLayout(18, 0));
        top.setBackground(Theme.DARK_FOREST);
        top.setBorder(BorderFactory.createEmptyBorder(10, 16, 10, 16));

        // Sol: Açılır Menü Butonu (Ne işe yaradığı üstünde/altında direkt yazılı) + EPILOGUE Logo
        JPanel leftBox = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        leftBox.setOpaque(false);

        JPanel menuBtnBox = new JPanel();
        menuBtnBox.setOpaque(false);
        menuBtnBox.setLayout(new BoxLayout(menuBtnBox, BoxLayout.Y_AXIS));

        JButton btnHamburger = Theme.createPrimaryButton("Menü Aç / Kapat");
        btnHamburger.setIcon(PixelArtRenderer.getMenuPixelIcon("MENU", 18));
        btnHamburger.setAlignmentX(Component.LEFT_ALIGNMENT);
        btnHamburger.addActionListener(e -> {
            sidebarVisible = !sidebarVisible;
            sidebarPanel.setVisible(sidebarVisible);
            revalidate();
        });

        JLabel lblMenuExplain = new JLabel("Açılır Menü: Kitaplığım, Epilogue, TBR, Favoriler, Alıntılar");
        lblMenuExplain.setFont(new Font("Segoe UI", Font.PLAIN, 10));
        lblMenuExplain.setForeground(Theme.SOFT_MINT);
        lblMenuExplain.setAlignmentX(Component.LEFT_ALIGNMENT);

        menuBtnBox.add(btnHamburger);
        menuBtnBox.add(Box.createVerticalStrut(2));
        menuBtnBox.add(lblMenuExplain);

        JLabel lblLogo = new JLabel(" EPILOGUE", PixelArtRenderer.getEpilogueLogoIcon(36), JLabel.LEFT);
        lblLogo.setFont(new Font("Segoe UI", Font.BOLD, 21));
        lblLogo.setForeground(Color.WHITE);
        lblLogo.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        lblLogo.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                showLibraryHomePage();
            }
        });

        leftBox.add(menuBtnBox);
        leftBox.add(lblLogo);

        // Orta: SEARCH BOX (Ne işe yaradığı hem üstündeki başlıkta hem de kutunun içinde direkt görünür!)
        JPanel searchOuter = new JPanel(new BorderLayout(0, 3));
        searchOuter.setOpaque(false);
        searchOuter.setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 12));

        JLabel lblSearchDirectInfo = new JLabel(
                "ARAMA KUTUSU (Search Box): Kitap adı, kitap türü, yazar adı veya başka bir kullanıcının username'ini (public ise Kitaplığım sayfası açılır) aratabilirsiniz:"
        );
        lblSearchDirectInfo.setFont(new Font("Segoe UI", Font.BOLD, 11));
        lblSearchDirectInfo.setForeground(Theme.SOFT_MINT);

        JPanel searchInputRow = new JPanel(new BorderLayout(8, 0));
        searchInputRow.setOpaque(false);

        txtGlobalSearch = Theme.createPlaceholderTextField(
                28,
                "Kitap adı, tür, yazar adı veya başka bir kullanıcının username'ini (Örn: zeynep, Agatha Christie, Fiction) buraya yazın..."
        );
        txtGlobalSearch.addActionListener(e -> performGlobalSearch());

        JButton btnSearch = Theme.createPrimaryButton("Ara (Kitap / Tür / Yazar / @Username)");
        btnSearch.setIcon(PixelArtRenderer.getMenuPixelIcon("SEARCH", 16));
        btnSearch.addActionListener(e -> performGlobalSearch());

        searchInputRow.add(txtGlobalSearch, BorderLayout.CENTER);
        searchInputRow.add(btnSearch, BorderLayout.EAST);

        searchOuter.add(lblSearchDirectInfo, BorderLayout.NORTH);
        searchOuter.add(searchInputRow, BorderLayout.CENTER);

        // Sağ: [ username, pixel art avatar, profil gizliliği, çıkış ]
        JPanel rightBox = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 2));
        rightBox.setOpaque(false);

        lblTopUserAvatar = new JLabel(PixelArtRenderer.getPixelAvatarIcon(currentUser.avatarType, 38));
        lblTopUserAvatar.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        lblTopUserAvatar.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                showProfileSettingsDialog();
            }
        });

        lblTopUsername = new JLabel("<html><div style='color:white;'><b>@" + currentUser.username + "</b><br>" +
                "<span style='color:#D8F3DC; font-size:10px;'>" + currentUser.getRoleBadgeText() + "</span></div></html>");
        lblTopUsername.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        lblTopUsername.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                showProfileSettingsDialog();
            }
        });

        btnPrivacyToggle = Theme.createOutlineButton(currentUser.isPublic ? "Profil: Public (Açık)" : "Profil: Private (Gizli)");
        btnPrivacyToggle.setFont(Theme.FONT_SMALL_BOLD);
        btnPrivacyToggle.addActionListener(e -> {
            try {
                currentUser.isPublic = !currentUser.isPublic;
                db.updateUserPrivacy(currentUser.userId, currentUser.isPublic);
                btnPrivacyToggle.setText(currentUser.isPublic ? "Profil: Public (Açık)" : "Profil: Private (Gizli)");
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Gizlilik güncellenemedi: " + ex.getMessage());
            }
        });

        JButton btnLogout = Theme.createOutlineButton("Çıkış Yap");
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
        top.add(searchOuter, BorderLayout.CENTER);
        top.add(rightBox, BorderLayout.EAST);
        return top;
    }

    private JPanel buildSidebar() {
        JPanel side = new JPanel();
        side.setLayout(new BoxLayout(side, BoxLayout.Y_AXIS));
        side.setBackground(Color.WHITE);
        side.setPreferredSize(new Dimension(285, 0));
        side.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 0, 1, Theme.BORDER_GREEN),
                BorderFactory.createEmptyBorder(12, 12, 12, 12)
        ));

        JLabel lblMenuTitle = new JLabel("<html><div style='color:#1B4332;'><b>AÇILIR KÜTÜPHANE MENÜSÜ</b><br>" +
                "<span style='color:#587868; font-size:10px; font-weight:normal;'>Sayfalar arasında geçiş yapmak için aşağıdan seçin:</span></div></html>");
        lblMenuTitle.setBorder(BorderFactory.createEmptyBorder(0, 4, 8, 4));
        lblMenuTitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        side.add(lblMenuTitle);

        side.add(createSidebarButton(
                "HOME",
                "Kütüphane Sayfası",
                "Ana sayfa: Bugünün Önerileri ve Son Baktıkların",
                this::showLibraryHomePage
        ));
        side.add(Box.createVerticalStrut(5));

        side.add(createSidebarButton(
                "BOOK",
                "Kitaplığım",
                "Şu an okuduğum ve önceden okuduğum kitaplar",
                this::showKitapligimPage
        ));
        side.add(Box.createVerticalStrut(5));

        side.add(createSidebarButton(
                "PEN",
                "Epilogue",
                "Kitaplara yaptığım yorumlar ve verdiğim puanlar",
                this::showEpiloguePage
        ));
        side.add(Box.createVerticalStrut(5));

        side.add(createSidebarButton(
                "BOOKMARK",
                "TBR (Okumak İstediklerim)",
                "İleride okumak üzere kaydettiğim kitaplar",
                this::showTbrPage
        ));
        side.add(Box.createVerticalStrut(5));

        side.add(createSidebarButton(
                "HEART",
                "Favorilerim",
                "Favorilerime eklediğim en sevdiğim kitaplar",
                this::showFavoritesPage
        ));
        side.add(Box.createVerticalStrut(5));

        side.add(createSidebarButton(
                "QUOTE",
                "Alıntılarım",
                "Kitaplardan seçip yazdığım alıntı cümleleri",
                this::showQuotesPage
        ));
        side.add(Box.createVerticalStrut(10));

        JLabel lblRecTitle = new JLabel("KEŞFET VE FLASHCARD ÖNERİ SİSTEMİ");
        lblRecTitle.setFont(Theme.FONT_SMALL_BOLD);
        lblRecTitle.setForeground(Theme.PRIMARY_GREEN);
        lblRecTitle.setBorder(BorderFactory.createEmptyBorder(4, 4, 4, 0));
        lblRecTitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        side.add(lblRecTitle);

        side.add(createSidebarButton(
                "CARD",
                "Öneri'dir (Flashcard)",
                "Tür, yazar ve yıla göre sağa/sola kaydırmalı öneri",
                this::showFlashcardPage
        ));
        side.add(Box.createVerticalStrut(10));

        JLabel lblCrudTitle = new JLabel("YÖNETİM VE CRUD (" + currentUser.roleCode + ")");
        lblCrudTitle.setFont(Theme.FONT_SMALL_BOLD);
        lblCrudTitle.setForeground(Theme.PRIMARY_GREEN);
        lblCrudTitle.setBorder(BorderFactory.createEmptyBorder(4, 4, 4, 0));
        lblCrudTitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        side.add(lblCrudTitle);

        if (currentUser.canManageBooks) {
            side.add(createSidebarButton(
                    "WRENCH",
                    "Kitap Yönetimi (CRUD)",
                    "3NF yeni kitap ekleme, güncelleme ve silme",
                    this::showBookCrudPage
            ));
            side.add(Box.createVerticalStrut(5));
        }
        if (currentUser.canManageUsers) {
            side.add(createSidebarButton(
                    "SHIELD",
                    "Baş Küratör & DB Paneli",
                    "Kullanıcı CRUD ve Trigger denetim kayıtları",
                    this::showAdminPanelPage
            ));
            side.add(Box.createVerticalStrut(5));
        }

        side.add(createSidebarButton(
                "USER",
                "Profil & Pixel Avatarım",
                "Pixel avatar seçimi ve Public/Private gizlilik ayarı",
                this::showProfileSettingsDialog
        ));

        side.add(Box.createVerticalGlue());

        JLabel lblFooter = new JLabel("<html><div style='color:#587868; font-size:10px;'>" +
                "<b>EPILOGUE v1.0</b> | PostgreSQL 3NF & PL/pgSQL<br>Aktif Rol: " + currentUser.getRoleBadgeText() +
                "</div></html>");
        lblFooter.setBorder(BorderFactory.createEmptyBorder(6, 4, 0, 0));
        lblFooter.setAlignmentX(Component.LEFT_ALIGNMENT);
        side.add(lblFooter);

        return side;
    }

    // Açılır menüdeki her buton hem Pixel Art İkonuna hem de altında doğrudan görünür açıklamasına sahiptir:
    private JButton createSidebarButton(String pixelIconName, String title, String directDescription, Runnable action) {
        String html = "<html><div style='text-align:left;'>" +
                "<b style='color:#1B4332; font-size:12px;'>" + title + "</b><br>" +
                "<span style='color:#587868; font-size:9px; font-weight:normal;'>" + directDescription + "</span>" +
                "</div></html>";
        JButton btn = Theme.createOutlineButton(html);
        btn.setIcon(PixelArtRenderer.getMenuPixelIcon(pixelIconName, 22));
        btn.setIconTextGap(10);
        btn.setHorizontalAlignment(SwingConstants.LEFT);
        btn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 52));
        btn.setAlignmentX(Component.LEFT_ALIGNMENT);
        btn.addActionListener(e -> action.run());
        return btn;
    }

    // =========================================================================
    // SAYFA 1: KÜTÜPHANE SAYFASI (Tasarım Defteri Sayfa 2)
    // =========================================================================

    public void showLibraryHomePage() {
        libraryHomePage.removeAll();
        libraryHomePage.setBackground(Theme.BG_MINT_WHITE);

        JPanel content = new JPanel();
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBackground(Theme.BG_MINT_WHITE);
        content.setBorder(BorderFactory.createEmptyBorder(18, 24, 24, 24));

        // Üst Karşılama ve Sağda Ne İşe Yaradığı Direkt Yazılı "Öneri'dir" Bölümü
        JPanel headerRow = new JPanel(new BorderLayout(20, 0));
        headerRow.setBackground(Color.WHITE);
        headerRow.setBorder(Theme.cardBorder());
        headerRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 118));
        headerRow.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel welcomeLeft = new JPanel(new FlowLayout(FlowLayout.LEFT, 14, 8));
        welcomeLeft.setOpaque(false);
        welcomeLeft.add(new JLabel(PixelArtRenderer.getPixelAvatarIcon(currentUser.avatarType, 56)));

        JLabel lblWelcome = new JLabel("<html><div style='color:#1B4332; font-size:16px;'><b>Hoş geldin, " +
                currentUser.username + "! Bugün neye bakmak istersin?</b></div>" +
                "<div style='color:#587868; font-size:11px; margin-top:3px;'>" +
                "- Sol taraftaki <b>Açılır Kütüphane Menüsü</b> ile Kitaplığım, Epilogue, TBR, Favorilerim ve Alıntılarım sayfalarına geçebilirsin.<br>" +
                "- Üstteki <b>Arama Kutusu</b> ile kitap adı, tür, yazar adı veya başka bir kullanıcının username'ini aratabilirsin." +
                "</div></html>");
        welcomeLeft.add(lblWelcome);

        // Sağda: Öneri'dir Kutusu (Ne işe yaradığı direkt üzerinde yazılı!)
        JPanel oneridirBox = new JPanel(new BorderLayout(10, 6));
        oneridirBox.setBackground(Theme.BG_MINT_WHITE);
        oneridirBox.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.PRIMARY_GREEN, 1, true),
                BorderFactory.createEmptyBorder(8, 12, 8, 12)
        ));
        oneridirBox.setPreferredSize(new Dimension(415, 92));

        JLabel lblOneridirDesc = new JLabel("<html><div style='color:#1B4332; font-size:10px;'>" +
                "<b>ÖNERİ'DİR NEDİR?</b> Tür, Yazar ve Sene Aralığı filtrelerine göre size özel <b>Flashcard</b> kitap önerileri getirir. " +
                "Sağa kaydırınca <b>TBR</b>'e ekler, sola kaydırınca sıradakine geçer:" +
                "</div></html>");

        JButton btnOneridir = Theme.createPrimaryButton("Öneri'dir (Flashcard Öneri Sistemini Aç) ->");
        btnOneridir.setIcon(PixelArtRenderer.getMenuPixelIcon("CARD", 18));
        btnOneridir.addActionListener(e -> showFlashcardPage());

        oneridirBox.add(lblOneridirDesc, BorderLayout.CENTER);
        oneridirBox.add(btnOneridir, BorderLayout.SOUTH);

        headerRow.add(welcomeLeft, BorderLayout.CENTER);
        headerRow.add(oneridirBox, BorderLayout.EAST);

        content.add(headerRow);
        content.add(Box.createVerticalStrut(20));

        // BÖLÜM 1: BUGÜNÜN ÖNERİLERİ
        JLabel lblTodayTitle = new JLabel("Bugünün Önerileri", PixelArtRenderer.getMenuPixelIcon("STAR", 20), JLabel.LEFT);
        lblTodayTitle.setFont(Theme.FONT_TITLE);
        lblTodayTitle.setForeground(Theme.DARK_FOREST);
        lblTodayTitle.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel lblTodaySub = new JLabel("Açıklama: 'Kitaplığım'a eklenen son 5 kitap türüne göre önceden okumadığın popüler kitapları önerir (Stored Function: fn_get_todays_recommendations).");
        lblTodaySub.setFont(Theme.FONT_SMALL_BOLD);
        lblTodaySub.setForeground(Theme.PRIMARY_GREEN);
        lblTodaySub.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel todayRow = new JPanel(new GridLayout(1, 5, 14, 0));
        todayRow.setOpaque(false);
        todayRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 290));
        todayRow.setAlignmentX(Component.LEFT_ALIGNMENT);

        try {
            List<Book> recs = db.getTodaysRecommendations(currentUser.userId, 5);
            for (Book b : recs) {
                todayRow.add(createBookCard(b, null));
            }
            for (int i = recs.size(); i < 5; i++) {
                todayRow.add(createEmptySlotCard("Öneri bekleniyor"));
            }
        } catch (Exception ex) {
            todayRow.add(new JLabel("Öneriler yüklenemedi: " + ex.getMessage()));
        }

        content.add(lblTodayTitle);
        content.add(Box.createVerticalStrut(4));
        content.add(lblTodaySub);
        content.add(Box.createVerticalStrut(10));
        content.add(todayRow);
        content.add(Box.createVerticalStrut(24));

        // BÖLÜM 2: SON BAKTIKLARIN
        JLabel lblRecentTitle = new JLabel("Son Baktıkların", PixelArtRenderer.getMenuPixelIcon("BOOK", 20), JLabel.LEFT);
        lblRecentTitle.setFont(Theme.FONT_TITLE);
        lblRecentTitle.setForeground(Theme.DARK_FOREST);
        lblRecentTitle.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel lblRecentSub = new JLabel("Açıklama: Detay sayfasını son incelediğin kitaplar burada listelenir. Kapağa tıklayarak kitabın sayfasına gidebilirsin.");
        lblRecentSub.setFont(Theme.FONT_SMALL_BOLD);
        lblRecentSub.setForeground(Theme.PRIMARY_GREEN);
        lblRecentSub.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel recentRow = new JPanel(new GridLayout(1, 5, 14, 0));
        recentRow.setOpaque(false);
        recentRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 290));
        recentRow.setAlignmentX(Component.LEFT_ALIGNMENT);

        try {
            List<Book> recents = db.getRecentViews(currentUser.userId, 5);
            for (Book b : recents) {
                recentRow.add(createBookCard(b, null));
            }
            for (int i = recents.size(); i < 5; i++) {
                recentRow.add(createEmptySlotCard("Henüz incelenmedi"));
            }
        } catch (Exception ex) {
            recentRow.add(new JLabel("Son bakılanlar yüklenemedi: " + ex.getMessage()));
        }

        content.add(lblRecentTitle);
        content.add(Box.createVerticalStrut(4));
        content.add(lblRecentSub);
        content.add(Box.createVerticalStrut(10));
        content.add(recentRow);

        JScrollPane scroll = new JScrollPane(content);
        scroll.setBorder(null);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        libraryHomePage.add(scroll, BorderLayout.CENTER);

        pageLayout.show(pageContainer, "HOME");
        libraryHomePage.revalidate();
        libraryHomePage.repaint();
    }

    // Ortak Kitap Kartı Bileşeni (Kapağa basınca kitabın sayfasına gider)
    private JPanel createBookCard(Book b, JComponent extraBottomControls) {
        JPanel card = new JPanel(new BorderLayout(0, 6));
        card.setBackground(Color.WHITE);
        card.setBorder(Theme.cardBorder());

        JLabel lblCover = new JLabel("", JLabel.CENTER);
        lblCover.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        PixelArtRenderer.loadBookCoverIntoLabel(lblCover, b.title, b.authorsText, b.categoryName, b.thumbnailUrl, 125, 175);
        lblCover.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                showBookDetailPage(b.bookId);
            }
        });

        JPanel infoBox = new JPanel();
        infoBox.setOpaque(false);
        infoBox.setLayout(new BoxLayout(infoBox, BoxLayout.Y_AXIS));

        String shortTitle = b.title != null && b.title.length() > 26 ? b.title.substring(0, 24) + "..." : b.title;
        JLabel lblTitle = new JLabel(shortTitle);
        lblTitle.setFont(Theme.FONT_CARD_TITLE);
        lblTitle.setForeground(Theme.DARK_FOREST);
        lblTitle.setAlignmentX(Component.CENTER_ALIGNMENT);
        lblTitle.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        lblTitle.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                showBookDetailPage(b.bookId);
            }
        });

        String shortAuth = b.authorsText != null && b.authorsText.length() > 26
                ? b.authorsText.substring(0, 24) + "..." : b.authorsText;
        JLabel lblAuthor = new JLabel(shortAuth != null ? shortAuth : "");
        lblAuthor.setFont(Theme.FONT_SMALL);
        lblAuthor.setForeground(Theme.TEXT_MUTED);
        lblAuthor.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel lblMeta = new JLabel(String.format("Puan: %.2f/5  |  %s", b.averageRating, b.categoryName != null ? b.categoryName : ""));
        lblMeta.setFont(Theme.FONT_SMALL_BOLD);
        lblMeta.setForeground(Theme.PRIMARY_GREEN);
        lblMeta.setAlignmentX(Component.CENTER_ALIGNMENT);

        infoBox.add(lblTitle);
        infoBox.add(Box.createVerticalStrut(2));
        infoBox.add(lblAuthor);
        infoBox.add(Box.createVerticalStrut(2));
        infoBox.add(lblMeta);

        if (b.readingStatus != null && !"YOK".equals(b.readingStatus)) {
            JLabel lblStatus = new JLabel(b.getReadingStatusLabel());
            lblStatus.setFont(Theme.FONT_SMALL_BOLD);
            lblStatus.setForeground(Theme.MEDIUM_GREEN);
            lblStatus.setAlignmentX(Component.CENTER_ALIGNMENT);
            infoBox.add(Box.createVerticalStrut(3));
            infoBox.add(lblStatus);
        }

        if (extraBottomControls != null) {
            extraBottomControls.setAlignmentX(Component.CENTER_ALIGNMENT);
            infoBox.add(Box.createVerticalStrut(6));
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
        JLabel l = new JLabel("<html><div style='text-align:center; width:160px;'>" + text + "</div></html>");
        l.setFont(Theme.FONT_SMALL);
        l.setForeground(Theme.TEXT_MUTED);
        p.add(l);
        return p;
    }

    // =========================================================================
    // SAYFA 2: ÖNERİ'DİR — FLASHCARD ÖNERİ SİSTEMİ (Tasarım Defteri Sayfa 2)
    // =========================================================================

    public void showFlashcardPage() {
        flashcardPage.removeAll();
        flashcardPage.setBackground(Theme.BG_MINT_WHITE);

        // Üst Açıklama ve Filtre Paneli (Ne işe yaradığı doğrudan görünür)
        JPanel topContainer = new JPanel();
        topContainer.setLayout(new BoxLayout(topContainer, BoxLayout.Y_AXIS));
        topContainer.setBackground(Color.WHITE);
        topContainer.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.BORDER_GREEN),
                BorderFactory.createEmptyBorder(12, 20, 12, 20)
        ));

        JLabel lblPageExplain = new JLabel(
                "ÖNERİ'DİR (FLASHCARD SİSTEMİ): Tür, Yazar ve Sene Aralığı seçerek kitap önerileri getirin. " +
                "Kartı SAĞA kaydırırsanız 'TBR (Okumak İstediklerim)' listesine eklenir, SOLA kaydırırsanız direkt sıradaki kitaba geçilir."
        );
        lblPageExplain.setFont(Theme.FONT_BOLD);
        lblPageExplain.setForeground(Theme.DARK_FOREST);
        lblPageExplain.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel filterBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 8));
        filterBar.setOpaque(false);
        filterBar.setAlignmentX(Component.LEFT_ALIGNMENT);

        JComboBox<String> cmbCategory = new JComboBox<>();
        cmbCategory.setFont(Theme.FONT_BODY);
        cmbCategory.addItem("Tümü");
        try {
            for (String cat : db.getTopCategories(80)) {
                cmbCategory.addItem(cat);
            }
        } catch (Exception ignored) {
        }

        JTextField txtAuthorFilter = Theme.createPlaceholderTextField(
                18,
                "Yazar adı yazın (Örn: Agatha Christie)..."
        );

        String[] yearRanges = {
                "Tümü (Tüm Yıllar)",
                "Son 5 Sene (2021 - 2026)",
                "Son 10 Sene (2016 - 2026)",
                "2000 ve Sonrası",
                "1990 - 2000 Arası",
                "1990 Öncesi (Klasikler)"
        };
        JComboBox<String> cmbYearRange = new JComboBox<>(yearRanges);
        cmbYearRange.setFont(Theme.FONT_BODY);

        JButton btnFilter = Theme.createPrimaryButton("Seçime Göre Flashcard Önerilerini Getir");
        btnFilter.setIcon(PixelArtRenderer.getMenuPixelIcon("CARD", 16));

        JButton btnBackHome = Theme.createOutlineButton("<- Kütüphane Sayfasına Dön");
        btnBackHome.addActionListener(e -> showLibraryHomePage());

        filterBar.add(btnBackHome);
        filterBar.add(new JLabel("1. Tür Seçimi:"));
        filterBar.add(cmbCategory);
        filterBar.add(new JLabel("2. Yazar Arama Kutusu:"));
        filterBar.add(txtAuthorFilter);
        filterBar.add(new JLabel("3. Sene Aralığı:"));
        filterBar.add(cmbYearRange);
        filterBar.add(btnFilter);

        topContainer.add(lblPageExplain);
        topContainer.add(Box.createVerticalStrut(4));
        topContainer.add(filterBar);

        // Orta Flashcard Sahnesi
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
                JOptionPane.showMessageDialog(this, "Flashcard önerileri alınamadı: " + ex.getMessage());
            }
        };

        btnFilter.addActionListener(e -> loadDeck.run());
        txtAuthorFilter.addActionListener(e -> loadDeck.run());

        flashcardPage.add(topContainer, BorderLayout.NORTH);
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
            emptyCard.setLayout(new BoxLayout(emptyCard, BoxLayout.Y_AXIS));
            emptyCard.setBackground(Color.WHITE);
            emptyCard.setBorder(Theme.cardBorder());
            JLabel l = new JLabel("Seçtiğiniz filtrelere uygun yeni flashcard kalmadı! Yukarıdan filtreleri değiştirip tekrar getirebilirsiniz.");
            l.setFont(Theme.FONT_SUBTITLE);
            l.setForeground(Theme.DARK_FOREST);
            emptyCard.add(l);
            stage.add(emptyCard);
            stage.revalidate();
            stage.repaint();
            return;
        }

        Book b = flashcardDeck.get(flashcardIndex);

        JPanel flashcard = new JPanel(new BorderLayout(24, 16));
        flashcard.setBackground(Color.WHITE);
        flashcard.setPreferredSize(new Dimension(800, 475));
        flashcard.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.PRIMARY_GREEN, 2, true),
                BorderFactory.createEmptyBorder(22, 26, 22, 26)
        ));

        // Üst bilgi çubuğu
        JPanel topMeta = new JPanel(new BorderLayout());
        topMeta.setOpaque(false);
        JLabel lblDeckCount = new JLabel("ÖNERİ'DİR FLASHCARD (" + (flashcardIndex + 1) + " / " + flashcardDeck.size() + ")",
                PixelArtRenderer.getMenuPixelIcon("CARD", 18), JLabel.LEFT);
        lblDeckCount.setFont(Theme.FONT_BOLD);
        lblDeckCount.setForeground(Theme.PRIMARY_GREEN);

        JLabel lblSwipeHint = new JLabel("Kartı mouse ile sola/sağa sürükleyebilir veya alttaki Sola/Sağa Kaydır butonlarına basabilirsiniz.");
        lblSwipeHint.setFont(Theme.FONT_SMALL_BOLD);
        lblSwipeHint.setForeground(Theme.TEXT_MUTED);

        topMeta.add(lblDeckCount, BorderLayout.WEST);
        topMeta.add(lblSwipeHint, BorderLayout.EAST);

        // Sol: Kitap Kapak Resmi
        JLabel lblCover = new JLabel("", JLabel.CENTER);
        PixelArtRenderer.loadBookCoverIntoLabel(lblCover, b.title, b.authorsText, b.categoryName, b.thumbnailUrl, 190, 275);
        lblCover.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        lblCover.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                showBookDetailPage(b.bookId);
            }
        });

        // Sağ: Kitap Adı, Çıkış Senesi, Yazar Adı, Tür, Puan, Kısa Özet
        JPanel rightDetails = new JPanel();
        rightDetails.setOpaque(false);
        rightDetails.setLayout(new BoxLayout(rightDetails, BoxLayout.Y_AXIS));

        JLabel lblTitle = new JLabel("<html><div style='width:430px;'>Kitap Adı: " + b.title + "</div></html>");
        lblTitle.setFont(Theme.FONT_TITLE);
        lblTitle.setForeground(Theme.DARK_FOREST);
        lblTitle.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel lblAuthorYear = new JLabel("Yazar Adı: " + b.authorsText + "   |   Çıkış Senesi: " + b.publishedYear);
        lblAuthorYear.setFont(Theme.FONT_BOLD);
        lblAuthorYear.setForeground(Theme.PRIMARY_GREEN);
        lblAuthorYear.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel lblCatRating = new JLabel(String.format("Kitap Türü: %s   |   Genel Puanı: %.2f / 5.00 (%d oy)",
                b.categoryName, b.averageRating, b.ratingsCount));
        lblCatRating.setFont(Theme.FONT_BOLD);
        lblCatRating.setForeground(Theme.GOLD_STAR.darker());
        lblCatRating.setAlignmentX(Component.LEFT_ALIGNMENT);

        String shortSummary = b.description != null ? b.description : "Özet bulunmuyor.";
        if (shortSummary.length() > 480) {
            shortSummary = shortSummary.substring(0, 477) + "...";
        }
        JTextArea txtSummary = new JTextArea("Kısa Özet:\n" + shortSummary);
        txtSummary.setFont(Theme.FONT_BODY);
        txtSummary.setForeground(Theme.TEXT_DARK);
        txtSummary.setBackground(Theme.BG_MINT_WHITE);
        txtSummary.setLineWrap(true);
        txtSummary.setWrapStyleWord(true);
        txtSummary.setEditable(false);
        txtSummary.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));

        JScrollPane sumScroll = new JScrollPane(txtSummary);
        sumScroll.setBorder(BorderFactory.createLineBorder(Theme.BORDER_GREEN));
        sumScroll.setAlignmentX(Component.LEFT_ALIGNMENT);

        rightDetails.add(lblTitle);
        rightDetails.add(Box.createVerticalStrut(8));
        rightDetails.add(lblAuthorYear);
        rightDetails.add(Box.createVerticalStrut(6));
        rightDetails.add(lblCatRating);
        rightDetails.add(Box.createVerticalStrut(12));
        rightDetails.add(sumScroll);

        // Alt Kaydırma Butonları
        JPanel swipeButtons = new JPanel(new GridLayout(1, 3, 16, 0));
        swipeButtons.setOpaque(false);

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
                JOptionPane.showMessageDialog(this, "TBR'e eklenemedi: " + ex.getMessage());
            }
        };

        JButton btnSwipeLeft = Theme.createOutlineButton("<- Sola Kaydır (Sonrakine Direkt Geç)");
        btnSwipeLeft.addActionListener(e -> swipeLeftAction.run());

        JButton btnViewBook = Theme.createOutlineButton("Kitap Detay Sayfasına Git");
        btnViewBook.setIcon(PixelArtRenderer.getMenuPixelIcon("BOOK", 16));
        btnViewBook.addActionListener(e -> showBookDetailPage(b.bookId));

        JButton btnSwipeRight = Theme.createPrimaryButton("Sağa Kaydır (TBR Listeme Ekle) ->");
        btnSwipeRight.setIcon(PixelArtRenderer.getMenuPixelIcon("BOOKMARK", 16));
        btnSwipeRight.addActionListener(e -> swipeRightAction.run());

        swipeButtons.add(btnSwipeLeft);
        swipeButtons.add(btnViewBook);
        swipeButtons.add(btnSwipeRight);

        final Point[] dragStart = {null};
        MouseAdapter swipeGesture = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                dragStart[0] = e.getPoint();
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                if (dragStart[0] != null) {
                    int dx = e.getX() - dragStart[0].x;
                    if (dx > 75) {
                        swipeRightAction.run();
                    } else if (dx < -75) {
                        swipeLeftAction.run();
                    }
                    dragStart[0] = null;
                }
            }
        };
        flashcard.addMouseListener(swipeGesture);

        flashcard.add(topMeta, BorderLayout.NORTH);
        flashcard.add(lblCover, BorderLayout.WEST);
        flashcard.add(rightDetails, BorderLayout.CENTER);
        flashcard.add(swipeButtons, BorderLayout.SOUTH);

        stage.add(flashcard);
        stage.revalidate();
        stage.repaint();
    }

    // =========================================================================
    // SAYFA 3: KİTAP DETAY SAYFASI (Tasarım Defteri Sayfa 3)
    // =========================================================================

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

        JPanel mainContent = new JPanel();
        mainContent.setLayout(new BoxLayout(mainContent, BoxLayout.Y_AXIS));
        mainContent.setBackground(Theme.BG_MINT_WHITE);
        mainContent.setBorder(BorderFactory.createEmptyBorder(20, 26, 28, 26));

        // ÜST KART: Kitap Kapak Fotoğrafı + Bilgiler + Okuma/Favori Butonları
        JPanel topBookCard = new JPanel(new BorderLayout(26, 0));
        topBookCard.setBackground(Color.WHITE);
        topBookCard.setBorder(Theme.cardBorder());
        topBookCard.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel leftColumn = new JPanel();
        leftColumn.setOpaque(false);
        leftColumn.setLayout(new BoxLayout(leftColumn, BoxLayout.Y_AXIS));
        leftColumn.setPreferredSize(new Dimension(240, 445));

        JLabel lblCover = new JLabel("", JLabel.CENTER);
        lblCover.setAlignmentX(Component.CENTER_ALIGNMENT);
        PixelArtRenderer.loadBookCoverIntoLabel(lblCover, b.title, b.authorsText, b.categoryName, b.thumbnailUrl, 185, 265);

        JButton btnFav = b.isFavorite
                ? Theme.createDangerButton("Favorilerimden Çıkar")
                : Theme.createPrimaryButton("Favorilere Ekle");
        btnFav.setIcon(PixelArtRenderer.getMenuPixelIcon("HEART", 16));
        btnFav.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        btnFav.setAlignmentX(Component.CENTER_ALIGNMENT);
        btnFav.addActionListener(e -> {
            try {
                db.toggleFavorite(currentUser.userId, b.bookId);
                showBookDetailPage(b.bookId);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Hata: " + ex.getMessage());
            }
        });

        JButton btnOkudum = "OKUDUM".equals(b.readingStatus)
                ? Theme.createPrimaryButton("[Seçili] Okudum")
                : Theme.createOutlineButton("Okudum");
        btnOkudum.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        btnOkudum.setAlignmentX(Component.CENTER_ALIGNMENT);
        btnOkudum.addActionListener(e -> updateBookStatusAndReload(b.bookId, "OKUDUM"));

        JButton btnOkuyorum = "SU_AN_OKUYORUM".equals(b.readingStatus)
                ? Theme.createPrimaryButton("[Seçili] Şu An Okuyorum")
                : Theme.createOutlineButton("Şu An Okuyorum");
        btnOkuyorum.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        btnOkuyorum.setAlignmentX(Component.CENTER_ALIGNMENT);
        btnOkuyorum.addActionListener(e -> updateBookStatusAndReload(b.bookId, "SU_AN_OKUYORUM"));

        JButton btnTbr = "TBR".equals(b.readingStatus)
                ? Theme.createPrimaryButton("[Seçili] TBR Listesinde")
                : Theme.createOutlineButton("TBR Listesine Ekle");
        btnTbr.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        btnTbr.setAlignmentX(Component.CENTER_ALIGNMENT);
        btnTbr.addActionListener(e -> updateBookStatusAndReload(b.bookId, "TBR"));

        leftColumn.add(lblCover);
        leftColumn.add(Box.createVerticalStrut(12));
        leftColumn.add(btnFav);
        leftColumn.add(Box.createVerticalStrut(6));
        leftColumn.add(btnOkudum);
        leftColumn.add(Box.createVerticalStrut(6));
        leftColumn.add(btnOkuyorum);
        leftColumn.add(Box.createVerticalStrut(6));
        leftColumn.add(btnTbr);

        if (b.isInKitapligim() || "TBR".equals(b.readingStatus)) {
            leftColumn.add(Box.createVerticalStrut(6));
            JButton btnRemoveShelf = Theme.createDangerButton("Kitaplığımdan Kaldır");
            btnRemoveShelf.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
            btnRemoveShelf.setAlignmentX(Component.CENTER_ALIGNMENT);
            btnRemoveShelf.addActionListener(e -> updateBookStatusAndReload(b.bookId, "YOK"));
            leftColumn.add(btnRemoveShelf);
        }

        // Sağ: Kitap Adı, Türü, Çıkış Senesi, Sayfa Sayısı, Genel Puan, Özet
        JPanel rightInfo = new JPanel();
        rightInfo.setOpaque(false);
        rightInfo.setLayout(new BoxLayout(rightInfo, BoxLayout.Y_AXIS));

        JLabel lblBookTitle = new JLabel(b.title + (b.subtitle != null && !b.subtitle.isEmpty() ? " - " + b.subtitle : ""));
        lblBookTitle.setFont(new Font("Segoe UI", Font.BOLD, 24));
        lblBookTitle.setForeground(Theme.DARK_FOREST);
        lblBookTitle.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel lblAuthors = new JLabel("Yazar: " + b.authorsText);
        lblAuthors.setFont(Theme.FONT_SUBTITLE);
        lblAuthors.setForeground(Theme.PRIMARY_GREEN);
        lblAuthors.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel badgesRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        badgesRow.setOpaque(false);
        badgesRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        badgesRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));

        badgesRow.add(createInfoBadge("Kitap Türü: " + b.categoryName));
        badgesRow.add(createInfoBadge("Çıkış Senesi: " + b.publishedYear));
        badgesRow.add(createInfoBadge("Sayfa Sayısı: " + b.numPages));
        badgesRow.add(createInfoBadge(String.format("Genel Puan: %.2f / 5.00 (%d değerlendirme)", b.averageRating, b.ratingsCount)));

        JLabel lblDescHeader = new JLabel("Kitap Özeti:");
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
        txtDesc.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        JScrollPane descScroll = new JScrollPane(txtDesc);
        descScroll.setBorder(BorderFactory.createLineBorder(Theme.BORDER_GREEN));
        descScroll.setPreferredSize(new Dimension(600, 175));
        descScroll.setAlignmentX(Component.LEFT_ALIGNMENT);

        rightInfo.add(lblBookTitle);
        rightInfo.add(Box.createVerticalStrut(6));
        rightInfo.add(lblAuthors);
        rightInfo.add(Box.createVerticalStrut(12));
        rightInfo.add(badgesRow);
        rightInfo.add(Box.createVerticalStrut(14));
        rightInfo.add(lblDescHeader);
        rightInfo.add(Box.createVerticalStrut(6));
        rightInfo.add(descScroll);

        topBookCard.add(leftColumn, BorderLayout.WEST);
        topBookCard.add(rightInfo, BorderLayout.CENTER);

        mainContent.add(topBookCard);
        mainContent.add(Box.createVerticalStrut(20));

        // ORTA KART: DİĞER KULLANICILARIN KENDİ SAYFALARINA EKLEDİĞİ KİTAP ALINTILARININ EN POPÜLER 3 TANESİ
        JPanel quotesCard = new JPanel();
        quotesCard.setLayout(new BoxLayout(quotesCard, BoxLayout.Y_AXIS));
        quotesCard.setBackground(Color.WHITE);
        quotesCard.setBorder(Theme.cardBorder());
        quotesCard.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel quoteHeaderRow = new JPanel(new BorderLayout());
        quoteHeaderRow.setOpaque(false);
        quoteHeaderRow.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel lblTopQuotes = new JLabel("Diğer Kullanıcıların Bu Kitap İçin Eklediği En Popüler 3 Alıntı",
                PixelArtRenderer.getMenuPixelIcon("QUOTE", 18), JLabel.LEFT);
        lblTopQuotes.setFont(Theme.FONT_SUBTITLE);
        lblTopQuotes.setForeground(Theme.DARK_FOREST);

        JButton btnQuickAddQuote = Theme.createOutlineButton("+ Bu Kitaba Alıntı Ekle");
        btnQuickAddQuote.addActionListener(e -> {
            String qText = JOptionPane.showInputDialog(this,
                    "\"" + b.title + "\" kitabı için alıntı cümlenizi yazınız:",
                    "Kitaba Alıntı Ekle", JOptionPane.PLAIN_MESSAGE);
            if (qText != null && !qText.trim().isEmpty()) {
                try {
                    db.addQuote(currentUser.userId, b.bookId, qText.trim());
                    showBookDetailPage(b.bookId);
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(this, "Alıntı eklenemedi: " + ex.getMessage());
                }
            }
        });

        quoteHeaderRow.add(lblTopQuotes, BorderLayout.WEST);
        quoteHeaderRow.add(btnQuickAddQuote, BorderLayout.EAST);
        quotesCard.add(quoteHeaderRow);
        quotesCard.add(Box.createVerticalStrut(10));

        try {
            List<QuoteEntry> top3Quotes = db.getTop3QuotesForBook(b.bookId, currentUser.userId);
            if (top3Quotes.isEmpty()) {
                JLabel lblNoQ = new JLabel("Bu kitap için henüz alıntı eklenmemiş. İlk alıntıyı siz ekleyebilirsiniz!");
                lblNoQ.setFont(Theme.FONT_BODY);
                lblNoQ.setForeground(Theme.TEXT_MUTED);
                lblNoQ.setAlignmentX(Component.LEFT_ALIGNMENT);
                quotesCard.add(lblNoQ);
            } else {
                int rank = 1;
                for (QuoteEntry qe : top3Quotes) {
                    JPanel qRow = new JPanel(new BorderLayout(12, 0));
                    qRow.setBackground(Theme.BG_MINT_WHITE);
                    qRow.setBorder(BorderFactory.createCompoundBorder(
                            BorderFactory.createLineBorder(Theme.BORDER_GREEN),
                            BorderFactory.createEmptyBorder(10, 14, 10, 14)
                    ));
                    qRow.setAlignmentX(Component.LEFT_ALIGNMENT);

                    JLabel lblQText = new JLabel("<html><div style='width:720px;'><b>#" + rank + "</b>  \"" +
                            qe.quoteText + "\" - <b>" + qe.bookTitle + "</b> " +
                            "<span style='color:#587868;'>(@" + qe.username + ")</span></div></html>");
                    lblQText.setFont(Theme.FONT_BODY);
                    lblQText.setForeground(Theme.TEXT_DARK);

                    JButton btnLike = qe.likedByCurrentUser
                            ? Theme.createPrimaryButton("Beğenildi (" + qe.likeCount + ")")
                            : Theme.createOutlineButton("Beğen (" + qe.likeCount + ")");
                    btnLike.setFont(Theme.FONT_SMALL_BOLD);
                    btnLike.addActionListener(e -> {
                        try {
                            db.toggleQuoteLike(currentUser.userId, qe.quoteId);
                            showBookDetailPage(b.bookId);
                        } catch (Exception ex) {
                            JOptionPane.showMessageDialog(this, "Hata: " + ex.getMessage());
                        }
                    });

                    qRow.add(lblQText, BorderLayout.CENTER);
                    qRow.add(btnLike, BorderLayout.EAST);
                    quotesCard.add(qRow);
                    quotesCard.add(Box.createVerticalStrut(8));
                    rank++;
                }
            }
        } catch (Exception ex) {
            quotesCard.add(new JLabel("Alıntılar yüklenemedi: " + ex.getMessage()));
        }

        mainContent.add(quotesCard);
        mainContent.add(Box.createVerticalStrut(20));

        // ALT KART: EPILOGUE (YORUM VE PUAN) EKLE & DİĞER KULLANICILARIN EPILOGUE'LARI VE PUANLARI
        JPanel epilogueSection = new JPanel();
        epilogueSection.setLayout(new BoxLayout(epilogueSection, BoxLayout.Y_AXIS));
        epilogueSection.setBackground(Color.WHITE);
        epilogueSection.setBorder(Theme.cardBorder());
        epilogueSection.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel lblEpiHeader = new JLabel("Epilogue (Yorum ve Puan) Ekle & Diğer Kullanıcıların Epilogue'ları",
                PixelArtRenderer.getMenuPixelIcon("PEN", 18), JLabel.LEFT);
        lblEpiHeader.setFont(Theme.FONT_SUBTITLE);
        lblEpiHeader.setForeground(Theme.DARK_FOREST);
        lblEpiHeader.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel addEpiForm = new JPanel(new BorderLayout(12, 8));
        addEpiForm.setBackground(Theme.BG_MINT_WHITE);
        addEpiForm.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.BORDER_GREEN),
                BorderFactory.createEmptyBorder(12, 14, 12, 14)
        ));
        addEpiForm.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel ratingTop = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        ratingTop.setOpaque(false);
        ratingTop.add(new JLabel("Bu Kitaba Puanınız ve Yorumunuz (Epilogue):"));
        String[] stars = {"5 Puan (Başyapıt)", "4 Puan (Çok İyi)", "3 Puan (İyi)", "2 Puan (Orta)", "1 Puan (Zayıf)"};
        JComboBox<String> cmbRating = new JComboBox<>(stars);
        cmbRating.setFont(Theme.FONT_BOLD);
        ratingTop.add(cmbRating);

        JTextArea txtEpiInput = new JTextArea(3, 50);
        txtEpiInput.setFont(Theme.FONT_BODY);
        txtEpiInput.setLineWrap(true);
        txtEpiInput.setWrapStyleWord(true);
        txtEpiInput.setBorder(Theme.inputBorder());

        JButton btnSaveEpilogue = Theme.createPrimaryButton("Epilogue Gönder / Güncelle");
        btnSaveEpilogue.setIcon(PixelArtRenderer.getMenuPixelIcon("PEN", 16));
        btnSaveEpilogue.addActionListener(e -> {
            String comment = txtEpiInput.getText().trim();
            if (comment.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Lütfen Epilogue (yorum) metninizi yazınız!", "Uyarı", JOptionPane.WARNING_MESSAGE);
                return;
            }
            int rating = 5 - cmbRating.getSelectedIndex();
            try {
                db.saveEpilogue(currentUser.userId, b.bookId, rating, comment);
                showBookDetailPage(b.bookId);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Epilogue kaydedilemedi: " + ex.getMessage());
            }
        });

        addEpiForm.add(ratingTop, BorderLayout.NORTH);
        addEpiForm.add(new JScrollPane(txtEpiInput), BorderLayout.CENTER);
        addEpiForm.add(btnSaveEpilogue, BorderLayout.EAST);

        epilogueSection.add(lblEpiHeader);
        epilogueSection.add(Box.createVerticalStrut(10));
        epilogueSection.add(addEpiForm);
        epilogueSection.add(Box.createVerticalStrut(16));

        try {
            List<EpilogueEntry> epilogues = db.getBookEpilogues(b.bookId);
            if (epilogues.isEmpty()) {
                JLabel lblEmpty = new JLabel("Bu kitap için henüz Epilogue yazılmamış. İlk Epilogue'u siz yazın!");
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
                    epilogueSection.add(Box.createVerticalStrut(8));
                }
            }
        } catch (Exception ex) {
            epilogueSection.add(new JLabel("Epilogue listesi yüklenemedi: " + ex.getMessage()));
        }

        mainContent.add(epilogueSection);

        JScrollPane scroll = new JScrollPane(mainContent);
        scroll.setBorder(null);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        bookDetailPage.add(scroll, BorderLayout.CENTER);

        pageLayout.show(pageContainer, "BOOK_DETAIL");
        bookDetailPage.revalidate();
        bookDetailPage.repaint();
    }

    private void updateBookStatusAndReload(int bookId, String status) {
        try {
            db.setReadingStatus(currentUser.userId, bookId, status);
            showBookDetailPage(bookId);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Okuma durumu güncellenemedi: " + ex.getMessage());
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
                BorderFactory.createEmptyBorder(5, 10, 5, 10)
        ));
        return l;
    }

    private JPanel createEpilogueReviewRow(EpilogueEntry ep, Runnable onRefresh) {
        boolean isVerifiedAuthor = "ONAYLI_YAZAR".equalsIgnoreCase(ep.userRoleCode);
        JPanel row = new JPanel(new BorderLayout(12, 6));
        row.setBackground(isVerifiedAuthor ? new Color(232, 248, 237) : Theme.BG_MINT_WHITE);
        row.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(isVerifiedAuthor ? Theme.PRIMARY_GREEN : Theme.BORDER_GREEN, isVerifiedAuthor ? 2 : 1),
                BorderFactory.createEmptyBorder(10, 14, 10, 14)
        ));
        row.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel lblAvatar = new JLabel(PixelArtRenderer.getPixelAvatarIcon(ep.userAvatar, 42));
        String roleTag = isVerifiedAuthor ? " <span style='color:#2D6A4F;'>[Onaylı Yazar & Eleştirmen]</span>" : "";

        JLabel lblBody = new JLabel("<html><div style='width:680px;'>" +
                "<b>@" + ep.username + "</b>" + roleTag +
                "   <span style='color:#B8860B; font-weight:bold;'>Puan: " + ep.rating + "/5 " + ep.getStarString() + "</span><br>" +
                "<span style='color:#142D22;'>" + ep.epilogueText + "</span></div></html>");
        lblBody.setFont(Theme.FONT_BODY);

        row.add(lblAvatar, BorderLayout.WEST);
        row.add(lblBody, BorderLayout.CENTER);

        if (ep.userId == currentUser.userId || currentUser.canManageUsers) {
            JButton btnDel = Theme.createDangerButton("Sil");
            btnDel.addActionListener(e -> {
                try {
                    db.deleteEpilogue(ep.epilogueId);
                    onRefresh.run();
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(this, "Silinemedi: " + ex.getMessage());
                }
            });
            row.add(btnDel, BorderLayout.EAST);
        }
        return row;
    }

    // =========================================================================
    // SAYFA 4: KİTAPLIĞIM SAYFASI (Tasarım Defteri Sayfa 3)
    // =========================================================================

    public void showKitapligimPage() {
        kitapligimPage.removeAll();
        kitapligimPage.setBackground(Theme.BG_MINT_WHITE);

        JPanel wrapper = new JPanel(new BorderLayout(0, 16));
        wrapper.setBackground(Theme.BG_MINT_WHITE);
        wrapper.setBorder(BorderFactory.createEmptyBorder(20, 26, 26, 26));

        JPanel topHeader = new JPanel(new BorderLayout());
        topHeader.setBackground(Color.WHITE);
        topHeader.setBorder(Theme.cardBorder());

        JLabel lblTitle = new JLabel("Kitaplığım - Şu An Okuduklarım ve Önceden Okuduklarım",
                PixelArtRenderer.getMenuPixelIcon("BOOK", 22), JLabel.LEFT);
        lblTitle.setFont(Theme.FONT_TITLE);
        lblTitle.setForeground(Theme.DARK_FOREST);

        JLabel lblSub = new JLabel("Kitapların kapak fotoğrafları, isimleri ve okuma statüleri burada yer alır. Kapağa basınca kitabın sayfasına gidilir.");
        lblSub.setFont(Theme.FONT_SMALL_BOLD);
        lblSub.setForeground(Theme.PRIMARY_GREEN);

        JPanel titleStack = new JPanel();
        titleStack.setOpaque(false);
        titleStack.setLayout(new BoxLayout(titleStack, BoxLayout.Y_AXIS));
        titleStack.add(lblTitle);
        titleStack.add(Box.createVerticalStrut(4));
        titleStack.add(lblSub);

        topHeader.add(titleStack, BorderLayout.WEST);

        JPanel grid = new JPanel(new GridLayout(0, 4, 16, 16));
        grid.setOpaque(false);

        try {
            List<Book> shelfBooks = db.getUserKitaplikBooks(currentUser.userId);
            if (shelfBooks.isEmpty()) {
                grid.add(createEmptySlotCard("Kitaplığınızda henüz kitap yok. Kitap sayfalarından 'Okudum' veya 'Şu An Okuyorum' seçebilirsiniz."));
            } else {
                for (Book b : shelfBooks) {
                    JPanel controls = new JPanel(new FlowLayout(FlowLayout.CENTER, 4, 0));
                    controls.setOpaque(false);

                    String toggleTarget = "OKUDUM".equals(b.readingStatus) ? "SU_AN_OKUYORUM" : "OKUDUM";
                    String toggleLabel = "OKUDUM".equals(b.readingStatus) ? "Okuyorum Yap" : "Okudum Yap";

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
            grid.add(new JLabel("Kitaplığım yüklenemedi: " + ex.getMessage()));
        }

        JPanel gridNorthWrap = new JPanel(new BorderLayout());
        gridNorthWrap.setOpaque(false);
        gridNorthWrap.add(grid, BorderLayout.NORTH);

        JScrollPane scroll = new JScrollPane(gridNorthWrap);
        scroll.setBorder(null);
        scroll.getVerticalScrollBar().setUnitIncrement(16);

        wrapper.add(topHeader, BorderLayout.NORTH);
        wrapper.add(scroll, BorderLayout.CENTER);
        kitapligimPage.add(wrapper, BorderLayout.CENTER);

        pageLayout.show(pageContainer, "KITAPLIGIM");
        kitapligimPage.revalidate();
        kitapligimPage.repaint();
    }

    // =========================================================================
    // SAYFA 5: EPILOGUE SAYFASI (Tasarım Defteri Sayfa 3 - eski adıyla Yorumlarım)
    // =========================================================================

    public void showEpiloguePage() {
        epiloguePage.removeAll();
        epiloguePage.setBackground(Theme.BG_MINT_WHITE);

        JPanel wrapper = new JPanel(new BorderLayout(0, 16));
        wrapper.setBackground(Theme.BG_MINT_WHITE);
        wrapper.setBorder(BorderFactory.createEmptyBorder(20, 26, 26, 26));

        JPanel topHeader = new JPanel(new BorderLayout());
        topHeader.setBackground(Color.WHITE);
        topHeader.setBorder(Theme.cardBorder());

        JLabel lblTitle = new JLabel("Epilogue - Kitap İncelemelerim ve Puanlarım",
                PixelArtRenderer.getMenuPixelIcon("PEN", 22), JLabel.LEFT);
        lblTitle.setFont(Theme.FONT_TITLE);
        lblTitle.setForeground(Theme.DARK_FOREST);

        JLabel lblSub = new JLabel("Hangi kitaba ne yorum (Epilogue) yaptığınız ve kaç puan verdiğiniz aşağıda listelenir. Buradan düzenleyebilir veya silebilirsiniz.");
        lblSub.setFont(Theme.FONT_SMALL_BOLD);
        lblSub.setForeground(Theme.PRIMARY_GREEN);

        JPanel titleStack = new JPanel();
        titleStack.setOpaque(false);
        titleStack.setLayout(new BoxLayout(titleStack, BoxLayout.Y_AXIS));
        titleStack.add(lblTitle);
        titleStack.add(Box.createVerticalStrut(4));
        titleStack.add(lblSub);
        topHeader.add(titleStack, BorderLayout.WEST);

        JPanel listPanel = new JPanel();
        listPanel.setOpaque(false);
        listPanel.setLayout(new BoxLayout(listPanel, BoxLayout.Y_AXIS));

        try {
            List<EpilogueEntry> myEpilogues = db.getUserEpilogues(currentUser.userId);
            if (myEpilogues.isEmpty()) {
                JLabel lblEmpty = new JLabel("Henüz hiçbir kitaba Epilogue yazmadınız. Herhangi bir kitabın sayfasından Epilogue ekleyebilirsiniz.");
                lblEmpty.setFont(Theme.FONT_SUBTITLE);
                lblEmpty.setForeground(Theme.TEXT_MUTED);
                listPanel.add(lblEmpty);
            } else {
                for (EpilogueEntry ep : myEpilogues) {
                    JPanel card = new JPanel(new BorderLayout(18, 0));
                    card.setBackground(Color.WHITE);
                    card.setBorder(Theme.cardBorder());
                    card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 145));

                    JLabel lblCover = new JLabel();
                    lblCover.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
                    PixelArtRenderer.loadBookCoverIntoLabel(lblCover, ep.bookTitle, ep.bookAuthors, "", ep.bookThumbnail, 75, 108);
                    lblCover.addMouseListener(new MouseAdapter() {
                        @Override
                        public void mouseClicked(MouseEvent e) {
                            showBookDetailPage(ep.bookId);
                        }
                    });

                    JPanel centerInfo = new JPanel();
                    centerInfo.setOpaque(false);
                    centerInfo.setLayout(new BoxLayout(centerInfo, BoxLayout.Y_AXIS));

                    JLabel lblBook = new JLabel(ep.bookTitle + " - " + ep.bookAuthors);
                    lblBook.setFont(Theme.FONT_SUBTITLE);
                    lblBook.setForeground(Theme.DARK_FOREST);
                    lblBook.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
                    lblBook.addMouseListener(new MouseAdapter() {
                        @Override
                        public void mouseClicked(MouseEvent e) {
                            showBookDetailPage(ep.bookId);
                        }
                    });

                    JLabel lblStars = new JLabel("Verdiğim Puan: " + ep.rating + " / 5  " + ep.getStarString());
                    lblStars.setFont(Theme.FONT_BOLD);
                    lblStars.setForeground(Theme.GOLD_STAR.darker());

                    JLabel lblText = new JLabel("<html><div style='width:680px; color:#142D22;'>\"" + ep.epilogueText + "\"</div></html>");
                    lblText.setFont(Theme.FONT_BODY);

                    centerInfo.add(lblBook);
                    centerInfo.add(Box.createVerticalStrut(4));
                    centerInfo.add(lblStars);
                    centerInfo.add(Box.createVerticalStrut(6));
                    centerInfo.add(lblText);

                    JPanel actionBtns = new JPanel(new GridLayout(3, 1, 0, 6));
                    actionBtns.setOpaque(false);

                    JButton btnGoBook = Theme.createOutlineButton("Kitaba Git");
                    btnGoBook.setFont(Theme.FONT_SMALL_BOLD);
                    btnGoBook.addActionListener(e -> showBookDetailPage(ep.bookId));

                    JButton btnEdit = Theme.createOutlineButton("Düzenle");
                    btnEdit.setFont(Theme.FONT_SMALL_BOLD);
                    btnEdit.addActionListener(e -> showEditEpilogueDialog(ep));

                    JButton btnDelete = Theme.createDangerButton("Sil");
                    btnDelete.addActionListener(e -> {
                        int c = JOptionPane.showConfirmDialog(this,
                                "\"" + ep.bookTitle + "\" kitabına yazdığınız Epilogue silinsin mi?",
                                "Epilogue Sil", JOptionPane.YES_NO_OPTION);
                        if (c == JOptionPane.YES_OPTION) {
                            try {
                                db.deleteEpilogue(ep.epilogueId);
                                showEpiloguePage();
                            } catch (Exception ex) {
                                JOptionPane.showMessageDialog(this, "Silinemedi: " + ex.getMessage());
                            }
                        }
                    });

                    actionBtns.add(btnGoBook);
                    actionBtns.add(btnEdit);
                    actionBtns.add(btnDelete);

                    card.add(lblCover, BorderLayout.WEST);
                    card.add(centerInfo, BorderLayout.CENTER);
                    card.add(actionBtns, BorderLayout.EAST);

                    listPanel.add(card);
                    listPanel.add(Box.createVerticalStrut(12));
                }
            }
        } catch (Exception ex) {
            listPanel.add(new JLabel("Epilogue kayıtları yüklenemedi: " + ex.getMessage()));
        }

        JScrollPane scroll = new JScrollPane(listPanel);
        scroll.setBorder(null);
        scroll.getVerticalScrollBar().setUnitIncrement(16);

        wrapper.add(topHeader, BorderLayout.NORTH);
        wrapper.add(scroll, BorderLayout.CENTER);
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

        JTextArea area = new JTextArea(ep.epilogueText, 4, 36);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);

        p.add(cmb, BorderLayout.NORTH);
        p.add(new JScrollPane(area), BorderLayout.CENTER);

        int res = JOptionPane.showConfirmDialog(this, p,
                "Epilogue Düzenle - " + ep.bookTitle, JOptionPane.OK_CANCEL_OPTION);
        if (res == JOptionPane.OK_OPTION && !area.getText().trim().isEmpty()) {
            try {
                int newRating = 5 - cmb.getSelectedIndex();
                db.saveEpilogue(currentUser.userId, ep.bookId, newRating, area.getText().trim());
                showEpiloguePage();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Güncellenemedi: " + ex.getMessage());
            }
        }
    }

    // =========================================================================
    // SAYFA 6: TBR (OKUMAK İSTEDİKLERİM) SAYFASI (Tasarım Defteri Sayfa 3)
    // =========================================================================

    public void showTbrPage() {
        tbrPage.removeAll();
        tbrPage.setBackground(Theme.BG_MINT_WHITE);

        JPanel wrapper = new JPanel(new BorderLayout(0, 16));
        wrapper.setBackground(Theme.BG_MINT_WHITE);
        wrapper.setBorder(BorderFactory.createEmptyBorder(20, 26, 26, 26));

        JPanel topHeader = new JPanel(new BorderLayout());
        topHeader.setBackground(Color.WHITE);
        topHeader.setBorder(Theme.cardBorder());

        JLabel lblTitle = new JLabel("TBR (To Be Read - Okumak İstediklerim)",
                PixelArtRenderer.getMenuPixelIcon("BOOKMARK", 22), JLabel.LEFT);
        lblTitle.setFont(Theme.FONT_TITLE);
        lblTitle.setForeground(Theme.DARK_FOREST);

        JLabel lblSub = new JLabel("TBR listesine eklediğiniz kitaplar burada gözükür. Buradan kitapları silebilir veya okumaya başlayabilirsiniz.");
        lblSub.setFont(Theme.FONT_SMALL_BOLD);
        lblSub.setForeground(Theme.PRIMARY_GREEN);

        JPanel titleStack = new JPanel();
        titleStack.setOpaque(false);
        titleStack.setLayout(new BoxLayout(titleStack, BoxLayout.Y_AXIS));
        titleStack.add(lblTitle);
        titleStack.add(Box.createVerticalStrut(4));
        titleStack.add(lblSub);
        topHeader.add(titleStack, BorderLayout.WEST);

        JPanel grid = new JPanel(new GridLayout(0, 4, 16, 16));
        grid.setOpaque(false);

        try {
            List<Book> tbrBooks = db.getUserTbrBooks(currentUser.userId);
            if (tbrBooks.isEmpty()) {
                grid.add(createEmptySlotCard("TBR listenizde henüz kitap yok. 'Öneri'dir' Flashcard ekranından sağa kaydırarak ekleyebilirsiniz!"));
            } else {
                for (Book b : tbrBooks) {
                    JPanel controls = new JPanel(new FlowLayout(FlowLayout.CENTER, 4, 0));
                    controls.setOpaque(false);

                    JButton btnStartRead = Theme.createOutlineButton("Okumaya Başla");
                    btnStartRead.setFont(Theme.FONT_SMALL);
                    btnStartRead.addActionListener(e -> {
                        try {
                            db.setReadingStatus(currentUser.userId, b.bookId, "SU_AN_OKUYORUM");
                            showTbrPage();
                        } catch (Exception ex) {
                            JOptionPane.showMessageDialog(this, ex.getMessage());
                        }
                    });

                    JButton btnRemove = Theme.createDangerButton("TBR'den Sil");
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
            grid.add(new JLabel("TBR listesi yüklenemedi: " + ex.getMessage()));
        }

        JPanel gridNorthWrap = new JPanel(new BorderLayout());
        gridNorthWrap.setOpaque(false);
        gridNorthWrap.add(grid, BorderLayout.NORTH);

        JScrollPane scroll = new JScrollPane(gridNorthWrap);
        scroll.setBorder(null);
        scroll.getVerticalScrollBar().setUnitIncrement(16);

        wrapper.add(topHeader, BorderLayout.NORTH);
        wrapper.add(scroll, BorderLayout.CENTER);
        tbrPage.add(wrapper, BorderLayout.CENTER);

        pageLayout.show(pageContainer, "TBR");
        tbrPage.revalidate();
        tbrPage.repaint();
    }

    // =========================================================================
    // SAYFA 7: FAVORİLERİM SAYFASI (Tasarım Defteri Sayfa 3)
    // =========================================================================

    public void showFavoritesPage() {
        favoritesPage.removeAll();
        favoritesPage.setBackground(Theme.BG_MINT_WHITE);

        JPanel wrapper = new JPanel(new BorderLayout(0, 16));
        wrapper.setBackground(Theme.BG_MINT_WHITE);
        wrapper.setBorder(BorderFactory.createEmptyBorder(20, 26, 26, 26));

        JPanel topHeader = new JPanel(new BorderLayout());
        topHeader.setBackground(Color.WHITE);
        topHeader.setBorder(Theme.cardBorder());

        JLabel lblTitle = new JLabel("Favorilerim - Favorilere Eklediğim Kitaplar",
                PixelArtRenderer.getMenuPixelIcon("HEART", 22), JLabel.LEFT);
        lblTitle.setFont(Theme.FONT_TITLE);
        lblTitle.setForeground(Theme.DARK_FOREST);

        JLabel lblSub = new JLabel("Favorilerinize eklediğiniz kitaplar burada gözükür. Kapağa tıklayarak kitap sayfasına gidebilir veya favorilerden kaldırabilirsiniz.");
        lblSub.setFont(Theme.FONT_SMALL_BOLD);
        lblSub.setForeground(Theme.PRIMARY_GREEN);

        JPanel titleStack = new JPanel();
        titleStack.setOpaque(false);
        titleStack.setLayout(new BoxLayout(titleStack, BoxLayout.Y_AXIS));
        titleStack.add(lblTitle);
        titleStack.add(Box.createVerticalStrut(4));
        titleStack.add(lblSub);
        topHeader.add(titleStack, BorderLayout.WEST);

        JPanel grid = new JPanel(new GridLayout(0, 4, 16, 16));
        grid.setOpaque(false);

        try {
            List<Book> favBooks = db.getUserFavoriteBooks(currentUser.userId);
            if (favBooks.isEmpty()) {
                grid.add(createEmptySlotCard("Henüz favorilerinize kitap eklemediniz."));
            } else {
                for (Book b : favBooks) {
                    JButton btnUnfav = Theme.createDangerButton("Favoriler'den Kaldır");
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
            grid.add(new JLabel("Favorilerim yüklenemedi: " + ex.getMessage()));
        }

        JPanel gridNorthWrap = new JPanel(new BorderLayout());
        gridNorthWrap.setOpaque(false);
        gridNorthWrap.add(grid, BorderLayout.NORTH);

        JScrollPane scroll = new JScrollPane(gridNorthWrap);
        scroll.setBorder(null);
        scroll.getVerticalScrollBar().setUnitIncrement(16);

        wrapper.add(topHeader, BorderLayout.NORTH);
        wrapper.add(scroll, BorderLayout.CENTER);
        favoritesPage.add(wrapper, BorderLayout.CENTER);

        pageLayout.show(pageContainer, "FAVORITES");
        favoritesPage.revalidate();
        favoritesPage.repaint();
    }

    // =========================================================================
    // SAYFA 8: ALINTILARIM SAYFASI (Tasarım Defteri Sayfa 4)
    // =========================================================================

    public void showQuotesPage() {
        quotesPage.removeAll();
        quotesPage.setBackground(Theme.BG_MINT_WHITE);

        JPanel wrapper = new JPanel(new BorderLayout(0, 16));
        wrapper.setBackground(Theme.BG_MINT_WHITE);
        wrapper.setBorder(BorderFactory.createEmptyBorder(20, 26, 26, 26));

        // Üst: Yeni Alıntı Ekleme Kartı (Arama kutusunun ve manuel textbox'ın ne işe yaradığı direkt görünür!)
        JPanel addQuoteCard = new JPanel();
        addQuoteCard.setLayout(new BoxLayout(addQuoteCard, BoxLayout.Y_AXIS));
        addQuoteCard.setBackground(Color.WHITE);
        addQuoteCard.setBorder(Theme.cardBorder());

        JLabel lblTitle = new JLabel("Alıntılarım - Kitap Alıntıları Koleksiyonum",
                PixelArtRenderer.getMenuPixelIcon("QUOTE", 22), JLabel.LEFT);
        lblTitle.setFont(Theme.FONT_TITLE);
        lblTitle.setForeground(Theme.DARK_FOREST);
        lblTitle.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel lblStep1Explain = new JLabel(
                "1. ADIM (KİTAP ARAMA KUTUSU): Alıntı ekleyeceğiniz kitabın adını, yazarını veya türünü aşağıdaki arama kutusuna yazıp 'Kitap Ara' butonuna basın ve sağdaki listeden kitabı seçin:"
        );
        lblStep1Explain.setFont(Theme.FONT_SMALL_BOLD);
        lblStep1Explain.setForeground(Theme.PRIMARY_GREEN);
        lblStep1Explain.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel bookSearchRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 6));
        bookSearchRow.setOpaque(false);
        bookSearchRow.setAlignmentX(Component.LEFT_ALIGNMENT);

        JTextField txtFindBook = Theme.createPlaceholderTextField(
                24,
                "Alıntı ekleyeceğiniz kitabın adını buraya yazıp aratın (Örn: Gilead, Spider's Web)..."
        );
        JButton btnFindBook = Theme.createOutlineButton("Kitap Ara");
        btnFindBook.setIcon(PixelArtRenderer.getMenuPixelIcon("SEARCH", 16));
        JComboBox<Book> cmbFoundBooks = new JComboBox<>();
        cmbFoundBooks.setFont(Theme.FONT_BODY);
        cmbFoundBooks.setPreferredSize(new Dimension(410, 34));

        Runnable populateBookCombo = () -> {
            try {
                cmbFoundBooks.removeAllItems();
                List<Book> found = db.searchBooks(txtFindBook.getText().trim(), currentUser.userId, 25);
                for (Book b : found) {
                    cmbFoundBooks.addItem(b);
                }
            } catch (Exception ignored) {
            }
        };
        btnFindBook.addActionListener(e -> populateBookCombo.run());
        txtFindBook.addActionListener(e -> populateBookCombo.run());
        populateBookCombo.run();

        bookSearchRow.add(txtFindBook);
        bookSearchRow.add(btnFindBook);
        bookSearchRow.add(new JLabel("Seçilen Kitap:"));
        bookSearchRow.add(cmbFoundBooks);

        JLabel lblStep2Explain = new JLabel(
                "2. ADIM (MANUEL ALINTI YAZMA KUTUSU): Yukarıda seçtiğiniz kitaba ait alıntı cümlenizi aşağıdaki textbox alanına kendiniz yazıp '+ Alıntı Ekle' butonuna basın:"
        );
        lblStep2Explain.setFont(Theme.FONT_SMALL_BOLD);
        lblStep2Explain.setForeground(Theme.PRIMARY_GREEN);
        lblStep2Explain.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel quoteInputRow = new JPanel(new BorderLayout(10, 0));
        quoteInputRow.setOpaque(false);
        quoteInputRow.setAlignmentX(Component.LEFT_ALIGNMENT);

        JTextField txtQuoteManual = Theme.createPlaceholderTextField(
                40,
                "Kitaptan alıntı cümlenizi bu textbox alanına manuel olarak yazınız..."
        );

        JButton btnAddQuote = Theme.createPrimaryButton("+ Alıntı Ekle");
        btnAddQuote.setIcon(PixelArtRenderer.getMenuPixelIcon("QUOTE", 16));
        btnAddQuote.addActionListener(e -> {
            Book selectedBook = (Book) cmbFoundBooks.getSelectedItem();
            String qText = txtQuoteManual.getText().trim();
            if (selectedBook == null) {
                JOptionPane.showMessageDialog(this, "Lütfen önce kitap aratıp listeden bir kitap seçiniz!", "Uyarı", JOptionPane.WARNING_MESSAGE);
                return;
            }
            if (qText.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Lütfen alıntı cümlesini textbox alanına yazınız!", "Uyarı", JOptionPane.WARNING_MESSAGE);
                return;
            }
            try {
                db.addQuote(currentUser.userId, selectedBook.bookId, qText);
                txtQuoteManual.setText("");
                showQuotesPage();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Alıntı eklenemedi: " + ex.getMessage());
            }
        });

        quoteInputRow.add(txtQuoteManual, BorderLayout.CENTER);
        quoteInputRow.add(btnAddQuote, BorderLayout.EAST);

        addQuoteCard.add(lblTitle);
        addQuoteCard.add(Box.createVerticalStrut(10));
        addQuoteCard.add(lblStep1Explain);
        addQuoteCard.add(Box.createVerticalStrut(4));
        addQuoteCard.add(bookSearchRow);
        addQuoteCard.add(Box.createVerticalStrut(8));
        addQuoteCard.add(lblStep2Explain);
        addQuoteCard.add(Box.createVerticalStrut(4));
        addQuoteCard.add(quoteInputRow);

        // Alt: Kullanıcının Yaptığı Alıntılar Listesi
        // Tasarım Defteri Sayfa 4 Formatı: "Alıntı cümlesi" - [Kitap adı] (Kitap adı kalın yazılır.)
        JPanel listPanel = new JPanel();
        listPanel.setOpaque(false);
        listPanel.setLayout(new BoxLayout(listPanel, BoxLayout.Y_AXIS));

        try {
            List<QuoteEntry> myQuotes = db.getUserQuotes(currentUser.userId, currentUser.userId);
            if (myQuotes.isEmpty()) {
                JLabel lblEmpty = new JLabel("Henüz eklediğiniz bir alıntı bulunmuyor. Üstteki alandan kitap seçip manuel alıntı ekleyebilirsiniz.");
                lblEmpty.setFont(Theme.FONT_SUBTITLE);
                lblEmpty.setForeground(Theme.TEXT_MUTED);
                listPanel.add(lblEmpty);
            } else {
                for (QuoteEntry qe : myQuotes) {
                    JPanel qCard = new JPanel(new BorderLayout(16, 0));
                    qCard.setBackground(Color.WHITE);
                    qCard.setBorder(Theme.cardBorder());
                    qCard.setMaximumSize(new Dimension(Integer.MAX_VALUE, 90));

                    JLabel lblFormattedQuote = new JLabel("<html><div style='width:760px; font-size:13px; color:#142D22;'>" +
                            "\"" + qe.quoteText + "\" - <b>" + qe.bookTitle + "</b> " +
                            "<span style='color:#40916C; font-size:11px;'>(" + qe.likeCount + " beğeni)</span>" +
                            "</div></html>");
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
                        String updated = JOptionPane.showInputDialog(this,
                                "Alıntı cümlesini güncelleyin (" + qe.bookTitle + "):",
                                qe.quoteText);
                        if (updated != null && !updated.trim().isEmpty()) {
                            try {
                                db.updateQuote(qe.quoteId, updated.trim());
                                showQuotesPage();
                            } catch (Exception ex) {
                                JOptionPane.showMessageDialog(this, "Güncellenemedi: " + ex.getMessage());
                            }
                        }
                    });

                    JButton btnDel = Theme.createDangerButton("Sil");
                    btnDel.addActionListener(e -> {
                        try {
                            db.deleteQuote(qe.quoteId);
                            showQuotesPage();
                        } catch (Exception ex) {
                            JOptionPane.showMessageDialog(this, "Silinemedi: " + ex.getMessage());
                        }
                    });

                    btns.add(btnEdit);
                    btns.add(btnDel);

                    qCard.add(lblFormattedQuote, BorderLayout.CENTER);
                    qCard.add(btns, BorderLayout.EAST);

                    listPanel.add(qCard);
                    listPanel.add(Box.createVerticalStrut(10));
                }
            }
        } catch (Exception ex) {
            listPanel.add(new JLabel("Alıntılarım yüklenemedi: " + ex.getMessage()));
        }

        JScrollPane scroll = new JScrollPane(listPanel);
        scroll.setBorder(null);
        scroll.getVerticalScrollBar().setUnitIncrement(16);

        wrapper.add(addQuoteCard, BorderLayout.NORTH);
        wrapper.add(scroll, BorderLayout.CENTER);
        quotesPage.add(wrapper, BorderLayout.CENTER);

        pageLayout.show(pageContainer, "QUOTES");
        quotesPage.revalidate();
        quotesPage.repaint();
    }

    // =========================================================================
    // SAYFA 9: SEARCH BOX SONUÇLARI & BAŞKA KULLANICININ KİTAPLIĞIM SAYFASI
    // =========================================================================

    private void performGlobalSearch() {
        String q = txtGlobalSearch.getText().trim();
        if (q.isEmpty()) return;

        searchResultsPage.removeAll();
        searchResultsPage.setBackground(Theme.BG_MINT_WHITE);

        JPanel content = new JPanel();
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBackground(Theme.BG_MINT_WHITE);
        content.setBorder(BorderFactory.createEmptyBorder(20, 26, 26, 26));

        JLabel lblSearchHeader = new JLabel("Arama Sonuçları: \"" + q + "\"",
                PixelArtRenderer.getMenuPixelIcon("SEARCH", 22), JLabel.LEFT);
        lblSearchHeader.setFont(Theme.FONT_TITLE);
        lblSearchHeader.setForeground(Theme.DARK_FOREST);
        lblSearchHeader.setAlignmentX(Component.LEFT_ALIGNMENT);
        content.add(lblSearchHeader);
        content.add(Box.createVerticalStrut(16));

        String cleanUserQuery = q.startsWith("@") ? q.substring(1) : q;

        // 1. EŞLEŞEN KULLANICILAR (Username Araması)
        try {
            List<User> matchedUsers = db.searchUsersByUsername(cleanUserQuery);
            if (!matchedUsers.isEmpty()) {
                JLabel lblUsersTitle = new JLabel("Eşleşen Kullanıcılar (" + matchedUsers.size() + " kullanıcı bulundu - Public olanların 'Kitaplığım' sayfasını görmek için tıklayın):",
                        PixelArtRenderer.getMenuPixelIcon("USER", 18), JLabel.LEFT);
                lblUsersTitle.setFont(Theme.FONT_SUBTITLE);
                lblUsersTitle.setForeground(Theme.PRIMARY_GREEN);
                lblUsersTitle.setAlignmentX(Component.LEFT_ALIGNMENT);
                content.add(lblUsersTitle);
                content.add(Box.createVerticalStrut(8));

                JPanel usersRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 8));
                usersRow.setOpaque(false);
                usersRow.setAlignmentX(Component.LEFT_ALIGNMENT);

                for (User u : matchedUsers) {
                    JPanel uCard = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 6));
                    uCard.setBackground(Color.WHITE);
                    uCard.setBorder(Theme.cardBorder());
                    uCard.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

                    uCard.add(new JLabel(PixelArtRenderer.getPixelAvatarIcon(u.avatarType, 44)));
                    String privBadge = u.isPublic
                            ? "<span style='color:#2D6A4F;'>[Public - Herkese Açık]</span>"
                            : "<span style='color:#C0392B;'>[Private - Gizli]</span>";
                    JLabel lblU = new JLabel("<html><b>@" + u.username + "</b> " + privBadge + "<br>" +
                            "<span style='color:#587868; font-size:11px;'>" + u.getRoleBadgeText() + "</span></html>");
                    uCard.add(lblU);

                    JButton btnViewShelf = Theme.createOutlineButton("Kitaplığım Sayfasını Gör ->");
                    btnViewShelf.setFont(Theme.FONT_SMALL_BOLD);
                    btnViewShelf.addActionListener(e -> showOtherUserKitaplikPage(u));
                    uCard.add(btnViewShelf);

                    uCard.addMouseListener(new MouseAdapter() {
                        @Override
                        public void mouseClicked(MouseEvent e) {
                            showOtherUserKitaplikPage(u);
                        }
                    });

                    usersRow.add(uCard);
                }
                content.add(usersRow);
                content.add(Box.createVerticalStrut(20));
            }
        } catch (Exception ignored) {
        }

        // 2. EŞLEŞEN KİTAPLAR (Kitap Adı, Tür veya Yazar Adı Araması)
        try {
            List<Book> matchedBooks = db.searchBooks(q, currentUser.userId, 40);
            JLabel lblBooksTitle = new JLabel("Eşleşen Kitaplar (Kitap Adı, Tür veya Yazar: " + matchedBooks.size() + " sonuç)",
                    PixelArtRenderer.getMenuPixelIcon("BOOK", 18), JLabel.LEFT);
            lblBooksTitle.setFont(Theme.FONT_SUBTITLE);
            lblBooksTitle.setForeground(Theme.DARK_FOREST);
            lblBooksTitle.setAlignmentX(Component.LEFT_ALIGNMENT);
            content.add(lblBooksTitle);
            content.add(Box.createVerticalStrut(10));

            JPanel grid = new JPanel(new GridLayout(0, 4, 16, 16));
            grid.setOpaque(false);
            grid.setAlignmentX(Component.LEFT_ALIGNMENT);

            if (matchedBooks.isEmpty()) {
                grid.add(createEmptySlotCard("Bu aramayla eşleşen kitap bulunamadı."));
            } else {
                for (Book b : matchedBooks) {
                    grid.add(createBookCard(b, null));
                }
            }
            content.add(grid);
        } catch (Exception ex) {
            content.add(new JLabel("Arama hatası: " + ex.getMessage()));
        }

        JScrollPane scroll = new JScrollPane(content);
        scroll.setBorder(null);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        searchResultsPage.add(scroll, BorderLayout.CENTER);

        pageLayout.show(pageContainer, "SEARCH");
        searchResultsPage.revalidate();
        searchResultsPage.repaint();
    }

    public void showOtherUserKitaplikPage(User targetUser) {
        otherUserProfilePage.removeAll();
        otherUserProfilePage.setBackground(Theme.BG_MINT_WHITE);

        JPanel wrapper = new JPanel(new BorderLayout(0, 16));
        wrapper.setBackground(Theme.BG_MINT_WHITE);
        wrapper.setBorder(BorderFactory.createEmptyBorder(20, 26, 26, 26));

        JPanel headerCard = new JPanel(new BorderLayout(16, 0));
        headerCard.setBackground(Color.WHITE);
        headerCard.setBorder(Theme.cardBorder());

        JPanel userBox = new JPanel(new FlowLayout(FlowLayout.LEFT, 14, 4));
        userBox.setOpaque(false);
        userBox.add(new JLabel(PixelArtRenderer.getPixelAvatarIcon(targetUser.avatarType, 56)));

        String visText = targetUser.isPublic ? "Public (Herkese Açık Kütüphane)" : "Private (Gizli Kütüphane)";
        JLabel lblInfo = new JLabel("<html><div style='font-size:18px; color:#1B4332;'><b>@" + targetUser.username + " - Kitaplığım Sayfası</b></div>" +
                "<div style='color:#2D6A4F; font-size:12px;'>" + targetUser.getRoleBadgeText() + "  |  " + visText + "</div>" +
                "<div style='color:#587868; font-size:11px;'>" + (targetUser.bio != null ? targetUser.bio : "") + "</div></html>");
        userBox.add(lblInfo);

        JButton btnBack = Theme.createOutlineButton("<- Aramaya Dön");
        btnBack.addActionListener(e -> pageLayout.show(pageContainer, "SEARCH"));

        headerCard.add(userBox, BorderLayout.WEST);
        headerCard.add(btnBack, BorderLayout.EAST);
        wrapper.add(headerCard, BorderLayout.NORTH);

        if (!targetUser.isPublic && targetUser.userId != currentUser.userId && !currentUser.canManageUsers) {
            JPanel privateNotice = new JPanel(new GridBagLayout());
            privateNotice.setBackground(Color.WHITE);
            privateNotice.setBorder(Theme.cardBorder());
            JLabel lblPriv = new JLabel("[GİZLİ PROFİL] @" + targetUser.username + " kullanıcısının sayfası gizlidir (Private). 'Kitaplığım' yalnızca Public profillerde görüntülenebilir.");
            lblPriv.setFont(Theme.FONT_SUBTITLE);
            lblPriv.setForeground(Theme.DANGER_RED);
            privateNotice.add(lblPriv);
            wrapper.add(privateNotice, BorderLayout.CENTER);
        } else {
            JPanel grid = new JPanel(new GridLayout(0, 4, 16, 16));
            grid.setOpaque(false);
            try {
                List<Book> books = db.getUserKitaplikBooks(targetUser.userId);
                if (books.isEmpty()) {
                    grid.add(createEmptySlotCard("@" + targetUser.username + " kullanıcısının Kitaplığım sayfasında henüz kitap bulunmuyor."));
                } else {
                    for (Book b : books) {
                        grid.add(createBookCard(b, null));
                    }
                }
            } catch (Exception ex) {
                grid.add(new JLabel("Hata: " + ex.getMessage()));
            }
            JPanel gridNorth = new JPanel(new BorderLayout());
            gridNorth.setOpaque(false);
            gridNorth.add(grid, BorderLayout.NORTH);
            JScrollPane scroll = new JScrollPane(gridNorth);
            scroll.setBorder(null);
            scroll.getVerticalScrollBar().setUnitIncrement(16);
            wrapper.add(scroll, BorderLayout.CENTER);
        }

        otherUserProfilePage.add(wrapper, BorderLayout.CENTER);
        pageLayout.show(pageContainer, "OTHER_USER");
        otherUserProfilePage.revalidate();
        otherUserProfilePage.repaint();
    }

    // =========================================================================
    // SAYFA 10: KİTAP YÖNETİMİ (CRUD) — Onaylı Yazar & Baş Küratör İçin
    // =========================================================================

    public void showBookCrudPage() {
        bookCrudPage.removeAll();
        bookCrudPage.setBackground(Theme.BG_MINT_WHITE);

        JPanel wrapper = new JPanel(new BorderLayout(16, 16));
        wrapper.setBackground(Theme.BG_MINT_WHITE);
        wrapper.setBorder(BorderFactory.createEmptyBorder(20, 26, 26, 26));

        JPanel formCard = new JPanel();
        formCard.setLayout(new BoxLayout(formCard, BoxLayout.Y_AXIS));
        formCard.setBackground(Color.WHITE);
        formCard.setBorder(Theme.cardBorder());
        formCard.setPreferredSize(new Dimension(380, 0));

        JLabel lblFormTitle = new JLabel("Kitap CRUD (sp_upsert_book)",
                PixelArtRenderer.getMenuPixelIcon("WRENCH", 20), JLabel.LEFT);
        lblFormTitle.setFont(Theme.FONT_SUBTITLE);
        lblFormTitle.setForeground(Theme.DARK_FOREST);

        JTextField txtBookId = Theme.createTextField(10);
        txtBookId.setEditable(false);
        txtBookId.setText("(Yeni Kitap)");
        JTextField txtIsbn = Theme.createPlaceholderTextField(15, "ISBN-13 numarası yazın...");
        JTextField txtTitle = Theme.createPlaceholderTextField(20, "Kitap adını yazın...");
        JTextField txtSubtitle = Theme.createPlaceholderTextField(20, "Varsa alt başlığı yazın...");
        JTextField txtAuthors = Theme.createPlaceholderTextField(20, "Yazar adı yazın (Çokluysa ; ile ayırın)...");
        JTextField txtCategory = Theme.createPlaceholderTextField(20, "Kitap türü yazın (Örn: Fiction)...");
        txtCategory.setText("Fiction");
        JTextField txtYear = Theme.createTextField(8);
        txtYear.setText("2025");
        JTextField txtPages = Theme.createTextField(8);
        txtPages.setText("320");
        JTextField txtThumb = Theme.createPlaceholderTextField(20, "Kapak resmi URL (boş bırakılabilir)...");
        JTextArea txtDesc = new JTextArea(4, 20);
        txtDesc.setLineWrap(true);
        txtDesc.setWrapStyleWord(true);
        txtDesc.setBorder(Theme.inputBorder());

        formCard.add(lblFormTitle);
        formCard.add(Box.createVerticalStrut(10));
        formCard.add(new JLabel("Seçili Kitap ID:"));
        formCard.add(txtBookId);
        formCard.add(Box.createVerticalStrut(6));
        formCard.add(new JLabel("ISBN-13:"));
        formCard.add(txtIsbn);
        formCard.add(Box.createVerticalStrut(6));
        formCard.add(new JLabel("Kitap Adı (Title):"));
        formCard.add(txtTitle);
        formCard.add(Box.createVerticalStrut(6));
        formCard.add(new JLabel("Alt Başlık (Subtitle):"));
        formCard.add(txtSubtitle);
        formCard.add(Box.createVerticalStrut(6));
        formCard.add(new JLabel("Yazar(lar) (3NF authors tablosuna ayrıştırılır):"));
        formCard.add(txtAuthors);
        formCard.add(Box.createVerticalStrut(6));
        formCard.add(new JLabel("Kitap Türü (3NF categories tablosuna bağlanır):"));
        formCard.add(txtCategory);
        formCard.add(Box.createVerticalStrut(6));

        JPanel yrPgRow = new JPanel(new GridLayout(1, 4, 6, 0));
        yrPgRow.setOpaque(false);
        yrPgRow.add(new JLabel("Çıkış Yılı:"));
        yrPgRow.add(txtYear);
        yrPgRow.add(new JLabel("Sayfa:"));
        yrPgRow.add(txtPages);
        formCard.add(yrPgRow);
        formCard.add(Box.createVerticalStrut(6));
        formCard.add(new JLabel("Kapak Fotoğrafı URL:"));
        formCard.add(txtThumb);
        formCard.add(Box.createVerticalStrut(6));
        formCard.add(new JLabel("Kitap Özeti:"));
        formCard.add(new JScrollPane(txtDesc));
        formCard.add(Box.createVerticalStrut(10));

        JPanel formBtns = new JPanel(new GridLayout(2, 2, 6, 6));
        formBtns.setOpaque(false);
        JButton btnCreate = Theme.createPrimaryButton("+ Yeni Kitap Ekle");
        JButton btnUpdate = Theme.createOutlineButton("Seçiliyi Güncelle");
        JButton btnClear = Theme.createOutlineButton("Formu Temizle");
        JButton btnDelete = Theme.createDangerButton("Seçiliyi Sil");

        formBtns.add(btnCreate);
        formBtns.add(btnUpdate);
        formBtns.add(btnClear);
        formBtns.add(btnDelete);
        formCard.add(formBtns);

        // Sağ Tablo: Kitap Listeleme & Arama
        JPanel tableCard = new JPanel(new BorderLayout(0, 10));
        tableCard.setBackground(Color.WHITE);
        tableCard.setBorder(Theme.cardBorder());

        JPanel searchRow = new JPanel(new BorderLayout(8, 4));
        searchRow.setOpaque(false);
        JLabel lblCrudSearchExplain = new JLabel("KİTAP LİSTESİ ARAMA KUTUSU: Güncellemek veya silmek istediğiniz kitabı kitap adı, yazar adı veya türüne göre aşağıdan aratıp tablodan seçebilirsiniz:");
        lblCrudSearchExplain.setFont(Theme.FONT_SMALL_BOLD);
        lblCrudSearchExplain.setForeground(Theme.PRIMARY_GREEN);

        JTextField txtFilter = Theme.createPlaceholderTextField(
                25,
                "Tabloda kitap adı, yazar adı veya kitap türü aramak için buraya yazın..."
        );
        JButton btnSearchTable = Theme.createPrimaryButton("Kitap Listesinde Ara");
        btnSearchTable.setIcon(PixelArtRenderer.getMenuPixelIcon("SEARCH", 16));

        JPanel searchBarInner = new JPanel(new BorderLayout(8, 0));
        searchBarInner.setOpaque(false);
        searchBarInner.add(txtFilter, BorderLayout.CENTER);
        searchBarInner.add(btnSearchTable, BorderLayout.EAST);

        searchRow.add(lblCrudSearchExplain, BorderLayout.NORTH);
        searchRow.add(searchBarInner, BorderLayout.CENTER);

        String[] cols = {"ID", "ISBN-13", "Kitap Adı", "Yazar(lar) [3NF]", "Tür [3NF]", "Yıl", "Sayfa", "Genel Puan"};
        DefaultTableModel model = new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int row, int column) { return false; }
        };
        JTable table = new JTable(model);
        table.setRowHeight(26);
        table.setFont(Theme.FONT_BODY);
        table.getTableHeader().setFont(Theme.FONT_BOLD);

        List<Book> currentBooks = new ArrayList<>();
        Runnable loadTable = () -> {
            try {
                model.setRowCount(0);
                currentBooks.clear();
                currentBooks.addAll(db.searchBooks(txtFilter.getText().trim(), currentUser.userId, 100));
                for (Book b : currentBooks) {
                    model.addRow(new Object[]{
                            b.bookId, b.isbn13, b.title, b.authorsText, b.categoryName,
                            b.publishedYear, b.numPages, String.format("%.2f", b.averageRating)
                    });
                }
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Kitaplar listelenemedi: " + ex.getMessage());
            }
        };

        table.getSelectionModel().addListSelectionListener(e -> {
            int r = table.getSelectedRow();
            if (r >= 0 && r < currentBooks.size()) {
                Book b = currentBooks.get(r);
                txtBookId.setText(String.valueOf(b.bookId));
                txtIsbn.setText(b.isbn13 != null ? b.isbn13 : "");
                txtTitle.setText(b.title != null ? b.title : "");
                txtSubtitle.setText(b.subtitle != null ? b.subtitle : "");
                txtAuthors.setText(b.authorsText != null ? b.authorsText : "");
                txtCategory.setText(b.categoryName != null ? b.categoryName : "Fiction");
                txtYear.setText(String.valueOf(b.publishedYear));
                txtPages.setText(String.valueOf(b.numPages));
                txtThumb.setText(b.thumbnailUrl != null ? b.thumbnailUrl : "");
                txtDesc.setText(b.description != null ? b.description : "");
            }
        });

        btnSearchTable.addActionListener(e -> loadTable.run());
        txtFilter.addActionListener(e -> loadTable.run());

        btnClear.addActionListener(e -> {
            txtBookId.setText("(Yeni Kitap)");
            txtIsbn.setText("");
            txtTitle.setText("");
            txtSubtitle.setText("");
            txtAuthors.setText("");
            txtCategory.setText("Fiction");
            txtYear.setText("2025");
            txtPages.setText("300");
            txtThumb.setText("");
            txtDesc.setText("");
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
                        txtDesc.getText(), currentUser.userId);
                txtFilter.setText(txtTitle.getText().trim());
                loadTable.run();
                JOptionPane.showMessageDialog(this, "Yeni kitap 3NF tablolarına (books, authors, categories, book_authors) başarıyla eklendi!");
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Kitap eklenemedi: " + ex.getMessage());
            }
        });

        btnUpdate.addActionListener(e -> {
            try {
                int bid = Integer.parseInt(txtBookId.getText().trim());
                int yr = Integer.parseInt(txtYear.getText().trim());
                int pg = Integer.parseInt(txtPages.getText().trim());
                db.upsertBook(bid, txtIsbn.getText(), txtTitle.getText(), txtSubtitle.getText(),
                        txtAuthors.getText(), txtCategory.getText(), yr, pg, txtThumb.getText(),
                        txtDesc.getText(), currentUser.userId);
                loadTable.run();
                JOptionPane.showMessageDialog(this, "Kitap bilgileri başarıyla güncellendi!");
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Lütfen önce tablodan güncellenecek kitabı seçin!\n" + ex.getMessage());
            }
        });

        btnDelete.addActionListener(e -> {
            try {
                int bid = Integer.parseInt(txtBookId.getText().trim());
                int ans = JOptionPane.showConfirmDialog(this,
                        "Seçili kitap (ID: " + bid + ") veritabanından silinsin mi?",
                        "Kitap Sil (CRUD - Delete)", JOptionPane.YES_NO_OPTION);
                if (ans == JOptionPane.YES_OPTION) {
                    db.deleteBook(bid);
                    btnClear.doClick();
                    loadTable.run();
                }
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Lütfen önce tablodan silinecek kitabı seçin!");
            }
        });

        tableCard.add(searchRow, BorderLayout.NORTH);
        tableCard.add(new JScrollPane(table), BorderLayout.CENTER);

        loadTable.run();

        wrapper.add(formCard, BorderLayout.WEST);
        wrapper.add(tableCard, BorderLayout.CENTER);
        bookCrudPage.add(wrapper, BorderLayout.CENTER);

        pageLayout.show(pageContainer, "BOOK_CRUD");
        bookCrudPage.revalidate();
        bookCrudPage.repaint();
    }

    // =========================================================================
    // SAYFA 11: BAŞ KÜRATÖR (ADMİN) & VERİTABANI PANELİ
    // =========================================================================

    public void showAdminPanelPage() {
        adminPanelPage.removeAll();
        adminPanelPage.setBackground(Theme.BG_MINT_WHITE);

        JTabbedPane tabs = new JTabbedPane();
        tabs.setFont(Theme.FONT_BOLD);
        tabs.setBorder(BorderFactory.createEmptyBorder(16, 20, 20, 20));

        // SEKME 1: KULLANICILAR CRUD
        JPanel userCrudPanel = new JPanel(new BorderLayout(14, 14));
        userCrudPanel.setBackground(Color.WHITE);
        userCrudPanel.setBorder(Theme.cardBorder());

        String[] uCols = {"ID", "Username", "E-Posta", "Kullanıcı Tipi (Rol)", "Pixel Avatar", "Profil Gizliliği"};
        DefaultTableModel uModel = new DefaultTableModel(uCols, 0) {
            @Override
            public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable uTable = new JTable(uModel);
        uTable.setRowHeight(28);
        uTable.setFont(Theme.FONT_BODY);

        List<User> userList = new ArrayList<>();
        Runnable loadUsers = () -> {
            try {
                uModel.setRowCount(0);
                userList.clear();
                userList.addAll(db.getAllUsers());
                for (User u : userList) {
                    uModel.addRow(new Object[]{
                            u.userId, u.username, u.email, u.roleCode + " (" + u.roleName + ")",
                            u.avatarType, u.isPublic ? "Public (Açık)" : "Private (Gizli)"
                    });
                }
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage());
            }
        };

        JPanel uControls = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 6));
        uControls.setOpaque(false);

        JTextField txtUName = Theme.createPlaceholderTextField(10, "Username...");
        JTextField txtUEmail = Theme.createPlaceholderTextField(13, "E-Posta...");
        JComboBox<String> cmbURole = new JComboBox<>(new String[]{"OKUR", "ONAYLI_YAZAR", "BAS_KURATOR"});
        JComboBox<String> cmbUAvatar = new JComboBox<>(PixelArtRenderer.AVATAR_TYPES);
        JCheckBox chkUPublic = new JCheckBox("Public Profil", true);
        chkUPublic.setOpaque(false);

        JButton btnUUpdate = Theme.createPrimaryButton("Seçili Kullanıcıyı Güncelle");
        JButton btnUDelete = Theme.createDangerButton("Seçili Kullanıcıyı Sil");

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
            if (r < 0 || r >= userList.size()) {
                JOptionPane.showMessageDialog(this, "Lütfen tablodan bir kullanıcı seçiniz!");
                return;
            }
            User u = userList.get(r);
            try {
                db.adminUpdateUser(u.userId, txtUName.getText(), txtUEmail.getText(),
                        (String) cmbURole.getSelectedItem(), (String) cmbUAvatar.getSelectedItem(),
                        chkUPublic.isSelected());
                loadUsers.run();
                JOptionPane.showMessageDialog(this, "Kullanıcı bilgileri ve rolü güncellendi!");
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Güncellenemedi: " + ex.getMessage());
            }
        });

        btnUDelete.addActionListener(e -> {
            int r = uTable.getSelectedRow();
            if (r < 0 || r >= userList.size()) return;
            User u = userList.get(r);
            if (u.userId == currentUser.userId) {
                JOptionPane.showMessageDialog(this, "Aktif oturumdaki kendi hesabınızı silemezsiniz!");
                return;
            }
            int ans = JOptionPane.showConfirmDialog(this,
                    "@" + u.username + " kullanıcısı silinsin mi?", "Kullanıcı Sil", JOptionPane.YES_NO_OPTION);
            if (ans == JOptionPane.YES_OPTION) {
                try {
                    db.deleteUser(u.userId);
                    loadUsers.run();
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(this, ex.getMessage());
                }
            }
        });

        uControls.add(new JLabel("Username:"));
        uControls.add(txtUName);
        uControls.add(new JLabel("E-Posta:"));
        uControls.add(txtUEmail);
        uControls.add(new JLabel("Tip (Rol):"));
        uControls.add(cmbURole);
        uControls.add(new JLabel("Avatar:"));
        uControls.add(cmbUAvatar);
        uControls.add(chkUPublic);
        uControls.add(btnUUpdate);
        uControls.add(btnUDelete);

        loadUsers.run();
        userCrudPanel.add(new JScrollPane(uTable), BorderLayout.CENTER);
        userCrudPanel.add(uControls, BorderLayout.SOUTH);

        // SEKME 2: TRIGGER DENETİM KAYITLARI (AUDIT LOGS) VE 3NF NORMALİZASYON İSTATİSTİKLERİ
        JPanel dbAuditPanel = new JPanel(new BorderLayout(16, 16));
        dbAuditPanel.setBackground(Color.WHITE);
        dbAuditPanel.setBorder(Theme.cardBorder());

        JPanel statsGrid = new JPanel(new GridLayout(3, 3, 10, 10));
        statsGrid.setOpaque(false);
        try {
            Map<String, Integer> stats = db.getDatabaseStats();
            for (Map.Entry<String, Integer> entry : stats.entrySet()) {
                statsGrid.add(createInfoBadge(entry.getKey() + ": " + entry.getValue()));
            }
        } catch (Exception ignored) {
        }

        String[] aCols = {"Log ID", "Tablo Adı", "İşlem (Trigger)", "İşlem Özeti", "Tarih / Saat"};
        DefaultTableModel aModel = new DefaultTableModel(aCols, 0);
        JTable aTable = new JTable(aModel);
        aTable.setRowHeight(26);
        try {
            for (AuditLogEntry log : db.getAuditLogs(100)) {
                aModel.addRow(new Object[]{log.logId, log.tableName, log.operationType, log.recordSummary, log.createdAt});
            }
        } catch (Exception ignored) {
        }

        dbAuditPanel.add(statsGrid, BorderLayout.NORTH);
        dbAuditPanel.add(new JScrollPane(aTable), BorderLayout.CENTER);

        tabs.addTab("Kullanıcı Yönetimi (Kullanıcı CRUD & Kullanıcı Tipleri)", PixelArtRenderer.getMenuPixelIcon("USER", 16), userCrudPanel);
        tabs.addTab("Trigger Denetim Kayıtları (audit_logs) & 3NF İstatistikleri", PixelArtRenderer.getMenuPixelIcon("SHIELD", 16), dbAuditPanel);

        adminPanelPage.add(tabs, BorderLayout.CENTER);
        pageLayout.show(pageContainer, "ADMIN");
        adminPanelPage.revalidate();
        adminPanelPage.repaint();
    }

    private void showProfileSettingsDialog() {
        JDialog dlg = new JDialog(this, "Profilim & Pixel Art Avatar Ayarları (@" + currentUser.username + ")", true);
        dlg.setSize(450, 380);
        dlg.setLocationRelativeTo(this);

        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setBackground(Color.WHITE);
        p.setBorder(BorderFactory.createEmptyBorder(20, 24, 20, 24));

        JLabel lblAvatarBig = new JLabel(PixelArtRenderer.getPixelAvatarIcon(currentUser.avatarType, 64));
        lblAvatarBig.setAlignmentX(Component.CENTER_ALIGNMENT);

        JComboBox<String> cmbAvatar = new JComboBox<>(PixelArtRenderer.AVATAR_TYPES);
        cmbAvatar.setSelectedItem(currentUser.avatarType);
        cmbAvatar.addActionListener(e ->
                lblAvatarBig.setIcon(PixelArtRenderer.getPixelAvatarIcon((String) cmbAvatar.getSelectedItem(), 64))
        );

        JTextField txtEmail = Theme.createPlaceholderTextField(20, "E-posta adresinizi yazın...");
        txtEmail.setText(currentUser.email);

        JTextField txtBio = Theme.createPlaceholderTextField(20, "Kısa biyografinizi yazın...");
        txtBio.setText(currentUser.bio != null ? currentUser.bio : "");

        JCheckBox chkPublic = new JCheckBox("Kitaplığım sayfam herkese açık (Public) olsun", currentUser.isPublic);
        chkPublic.setOpaque(false);

        JButton btnSave = Theme.createPrimaryButton("Profilimi Güncelle");
        btnSave.setAlignmentX(Component.CENTER_ALIGNMENT);
        btnSave.addActionListener(e -> {
            try {
                String selAvatar = (String) cmbAvatar.getSelectedItem();
                db.updateUserProfile(currentUser.userId, txtEmail.getText(), selAvatar, chkPublic.isSelected(), txtBio.getText());
                currentUser.email = txtEmail.getText().trim();
                currentUser.avatarType = selAvatar;
                currentUser.isPublic = chkPublic.isSelected();
                currentUser.bio = txtBio.getText().trim();

                lblTopUserAvatar.setIcon(PixelArtRenderer.getPixelAvatarIcon(currentUser.avatarType, 38));
                btnPrivacyToggle.setText(currentUser.isPublic ? "Profil: Public (Açık)" : "Profil: Private (Gizli)");
                dlg.dispose();
                showLibraryHomePage();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(dlg, "Güncellenemedi: " + ex.getMessage());
            }
        });

        p.add(lblAvatarBig);
        p.add(Box.createVerticalStrut(12));
        p.add(new JLabel("Pixel Art Avatar Seçimi:"));
        p.add(cmbAvatar);
        p.add(Box.createVerticalStrut(10));
        p.add(new JLabel("E-Posta:"));
        p.add(txtEmail);
        p.add(Box.createVerticalStrut(10));
        p.add(new JLabel("Kısa Biyografi:"));
        p.add(txtBio);
        p.add(Box.createVerticalStrut(10));
        p.add(chkPublic);
        p.add(Box.createVerticalStrut(14));
        p.add(btnSave);

        dlg.setContentPane(p);
        dlg.setVisible(true);
    }
}
