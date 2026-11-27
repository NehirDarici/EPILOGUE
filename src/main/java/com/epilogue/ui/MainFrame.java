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

    // JScrollPane içinde yatay kaydırmayı (horizontal overflow) tamamen engelleyen Scrollable JPanel
    private static class ScrollablePanel extends JPanel implements Scrollable {
        public ScrollablePanel() {
            super();
        }

        public ScrollablePanel(LayoutManager layout) {
            super(layout);
        }

        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }

        @Override
        public int getScrollableUnitIncrement(Rectangle visibleRect, int orientation, int direction) {
            return 18;
        }

        @Override
        public int getScrollableBlockIncrement(Rectangle visibleRect, int orientation, int direction) {
            return 60;
        }

        @Override
        public boolean getScrollableTracksViewportWidth() {
            return true; // İçeriği her zaman pencere genişliğine sığdırır, yatay kaydırma çıkarmaz
        }

        @Override
        public boolean getScrollableTracksViewportHeight() {
            return false;
        }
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

    // =========================================================================
    // ÜST BAR VE YAN MENÜ
    // =========================================================================

    private JPanel buildTopBar() {
        JPanel top = new JPanel(new BorderLayout(14, 0));
        top.setBackground(Theme.DARK_FOREST);
        top.setBorder(BorderFactory.createEmptyBorder(8, 14, 8, 14));

        // Sol: Menü Butonu + EPILOGUE Logo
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

        // Orta: Search Box
        JPanel searchInputRow = new JPanel(new BorderLayout(6, 0));
        searchInputRow.setOpaque(false);
        searchInputRow.setBorder(BorderFactory.createEmptyBorder(2, 10, 2, 10));

        txtGlobalSearch = Theme.createPlaceholderTextField(
                22,
                "Kitap adı, tür, yazar veya @kullanıcı adı ara..."
        );
        txtGlobalSearch.addActionListener(e -> performGlobalSearch());

        JButton btnSearch = Theme.createPrimaryButton("Ara");
        btnSearch.setIcon(PixelArtRenderer.getMenuPixelIcon("SEARCH", 15));
        btnSearch.addActionListener(e -> performGlobalSearch());

        searchInputRow.add(txtGlobalSearch, BorderLayout.CENTER);
        searchInputRow.add(btnSearch, BorderLayout.EAST);

        // Sağ: Kullanıcı bilgisi, gizlilik, çıkış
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
                JOptionPane.showMessageDialog(this, "Gizlilik güncellenemedi: " + ex.getMessage());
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

    // =========================================================================
    // SAYFA 1: KÜTÜPHANE SAYFASI (Ana Sayfa)
    // =========================================================================

    public void showLibraryHomePage() {
        libraryHomePage.removeAll();
        libraryHomePage.setBackground(Theme.BG_MINT_WHITE);

        ScrollablePanel content = new ScrollablePanel();
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBackground(Theme.BG_MINT_WHITE);
        content.setBorder(BorderFactory.createEmptyBorder(14, 18, 18, 18));

        // Üst Karşılama ve Sağda "Öneri'dir" Butonu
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

        JButton btnOneridir = Theme.createPrimaryButton("Öneri'dir (Flashcard) ->");
        btnOneridir.setIcon(PixelArtRenderer.getMenuPixelIcon("CARD", 16));
        btnOneridir.addActionListener(e -> showFlashcardPage());

        headerRow.add(welcomeLeft, BorderLayout.WEST);
        headerRow.add(btnOneridir, BorderLayout.EAST);

        content.add(headerRow);
        content.add(Box.createVerticalStrut(14));

        // BÖLÜM 1: BUGÜNÜN ÖNERİLERİ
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
            for (Book b : recs) {
                todayRow.add(createBookCard(b, null));
            }
            for (int i = recs.size(); i < 5; i++) {
                todayRow.add(createEmptySlotCard("Öneri yok"));
            }
        } catch (Exception ex) {
            todayRow.add(new JLabel("Hata: " + ex.getMessage()));
        }

        content.add(lblTodayTitle);
        content.add(Box.createVerticalStrut(8));
        content.add(todayRow);
        content.add(Box.createVerticalStrut(18));

        // BÖLÜM 2: SON BAKTIKLARIN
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
            for (Book b : recents) {
                recentRow.add(createBookCard(b, null));
            }
            for (int i = recents.size(); i < 5; i++) {
                recentRow.add(createEmptySlotCard("Henüz incelenmedi"));
            }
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

    // Sayfaya tam sığan kompakt kitap kartı (yatay taşma yapmaz)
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

    // =========================================================================
    // SAYFA 2: ÖNERİ'DİR (FLASHCARD)
    // =========================================================================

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
            for (String cat : db.getTopCategories(80)) {
                cmbCategory.addItem(cat);
            }
        } catch (Exception ignored) {
        }

        JTextField txtAuthorFilter = Theme.createPlaceholderTextField(15, "Yazar adı...");

        String[] yearRanges = {
                "Tüm Yıllar",
                "Son 5 Sene",
                "Son 10 Sene",
                "2000 ve Sonrası",
                "1990 - 2000",
                "1990 Öncesi"
        };
        JComboBox<String> cmbYearRange = new JComboBox<>(yearRanges);
        cmbYearRange.setFont(Theme.FONT_BODY);

        JButton btnFilter = Theme.createPrimaryButton("Önerileri Getir");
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

        JPanel flashcard = new JPanel(new BorderLayout(20, 14));
        flashcard.setBackground(Color.WHITE);
        flashcard.setPreferredSize(new Dimension(720, 440));
        flashcard.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.PRIMARY_GREEN, 2, true),
                BorderFactory.createEmptyBorder(18, 22, 18, 22)
        ));

        JPanel topMeta = new JPanel(new BorderLayout());
        topMeta.setOpaque(false);
        JLabel lblDeckCount = new JLabel("Öneri'dir (" + (flashcardIndex + 1) + " / " + flashcardDeck.size() + ")",
                PixelArtRenderer.getMenuPixelIcon("CARD", 16), JLabel.LEFT);
        lblDeckCount.setFont(Theme.FONT_BOLD);
        lblDeckCount.setForeground(Theme.PRIMARY_GREEN);
        topMeta.add(lblDeckCount, BorderLayout.WEST);

        JLabel lblCover = new JLabel("", JLabel.CENTER);
        PixelArtRenderer.loadBookCoverIntoLabel(lblCover, b.title, b.authorsText, b.categoryName, b.thumbnailUrl, 175, 250);
        lblCover.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        lblCover.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                showBookDetailPage(b.bookId);
            }
        });

        JPanel rightDetails = new JPanel();
        rightDetails.setOpaque(false);
        rightDetails.setLayout(new BoxLayout(rightDetails, BoxLayout.Y_AXIS));

        JLabel lblTitle = new JLabel("<html><div style='width:380px;'>" + b.title + "</div></html>");
        lblTitle.setFont(Theme.FONT_TITLE);
        lblTitle.setForeground(Theme.DARK_FOREST);
        lblTitle.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel lblAuthorYear = new JLabel(b.authorsText + "  •  " + b.publishedYear);
        lblAuthorYear.setFont(Theme.FONT_BOLD);
        lblAuthorYear.setForeground(Theme.PRIMARY_GREEN);
        lblAuthorYear.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel lblCatRating = new JLabel(String.format("%s  •  Puan: %.2f / 5.0", b.categoryName, b.averageRating));
        lblCatRating.setFont(Theme.FONT_BOLD);
        lblCatRating.setForeground(Theme.GOLD_STAR.darker());
        lblCatRating.setAlignmentX(Component.LEFT_ALIGNMENT);

        String shortSummary = b.description != null ? b.description : "Özet bulunmuyor.";
        if (shortSummary.length() > 420) {
            shortSummary = shortSummary.substring(0, 417) + "...";
        }
        JTextArea txtSummary = new JTextArea(shortSummary);
        txtSummary.setFont(Theme.FONT_BODY);
        txtSummary.setForeground(Theme.TEXT_DARK);
        txtSummary.setBackground(Theme.BG_MINT_WHITE);
        txtSummary.setLineWrap(true);
        txtSummary.setWrapStyleWord(true);
        txtSummary.setEditable(false);
        txtSummary.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));

        JScrollPane sumScroll = new JScrollPane(txtSummary);
        sumScroll.setBorder(BorderFactory.createLineBorder(Theme.BORDER_GREEN));
        sumScroll.setAlignmentX(Component.LEFT_ALIGNMENT);

        rightDetails.add(lblTitle);
        rightDetails.add(Box.createVerticalStrut(6));
        rightDetails.add(lblAuthorYear);
        rightDetails.add(Box.createVerticalStrut(4));
        rightDetails.add(lblCatRating);
        rightDetails.add(Box.createVerticalStrut(10));
        rightDetails.add(sumScroll);

        JPanel swipeButtons = new JPanel(new GridLayout(1, 3, 12, 0));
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
                JOptionPane.showMessageDialog(this, "Hata: " + ex.getMessage());
            }
        };

        JButton btnSwipeLeft = Theme.createOutlineButton("<- Sola Kaydır (Geç)");
        btnSwipeLeft.addActionListener(e -> swipeLeftAction.run());

        JButton btnViewBook = Theme.createOutlineButton("Kitap Sayfası");
        btnViewBook.setIcon(PixelArtRenderer.getMenuPixelIcon("BOOK", 16));
        btnViewBook.addActionListener(e -> showBookDetailPage(b.bookId));

        JButton btnSwipeRight = Theme.createPrimaryButton("Sağa Kaydır (TBR'e Ekle) ->");
        btnSwipeRight.setIcon(PixelArtRenderer.getMenuPixelIcon("BOOKMARK", 16));
        btnSwipeRight.addActionListener(e -> swipeRightAction.run());

        swipeButtons.add(btnSwipeLeft);
        swipeButtons.add(btnViewBook);
        swipeButtons.add(btnSwipeRight);

        final Point[] dragStart = {null};
        flashcard.addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                dragStart[0] = e.getPoint();
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                if (dragStart[0] != null) {
                    int dx = e.getX() - dragStart[0].x;
                    if (dx > 75) swipeRightAction.run();
                    else if (dx < -75) swipeLeftAction.run();
                    dragStart[0] = null;
                }
            }
        });

        flashcard.add(topMeta, BorderLayout.NORTH);
        flashcard.add(lblCover, BorderLayout.WEST);
        flashcard.add(rightDetails, BorderLayout.CENTER);
        flashcard.add(swipeButtons, BorderLayout.SOUTH);

        stage.add(flashcard);
        stage.revalidate();
        stage.repaint();
    }

    // =========================================================================
    // SAYFA 3: KİTAP DETAY SAYFASI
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
                JOptionPane.showMessageDialog(this, "Hata: " + ex.getMessage());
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

        // ORTA KART: EN POPÜLER 3 ALINTI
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
            String qText = JOptionPane.showInputDialog(this,
                    "\"" + b.title + "\" için alıntı yazınız:",
                    "Alıntı Ekle", JOptionPane.PLAIN_MESSAGE);
            if (qText != null && !qText.trim().isEmpty()) {
                try {
                    db.addQuote(currentUser.userId, b.bookId, qText.trim());
                    showBookDetailPage(b.bookId);
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(this, "Hata: " + ex.getMessage());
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
                            JOptionPane.showMessageDialog(this, "Hata: " + ex.getMessage());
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

        // ALT KART: EPILOGUE EKLE & DİĞER KULLANICILARIN EPILOGUE'LARI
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
                JOptionPane.showMessageDialog(this, "Lütfen yorum metninizi yazınız!", "Uyarı", JOptionPane.WARNING_MESSAGE);
                return;
            }
            int rating = 5 - cmbRating.getSelectedIndex();
            try {
                db.saveEpilogue(currentUser.userId, b.bookId, rating, comment);
                showBookDetailPage(b.bookId);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Hata: " + ex.getMessage());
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
            JOptionPane.showMessageDialog(this, "Hata: " + ex.getMessage());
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
                    JOptionPane.showMessageDialog(this, "Silinemedi: " + ex.getMessage());
                }
            });
            row.add(btnDel, BorderLayout.EAST);
        }
        return row;
    }

    // =========================================================================
    // SAYFA 4: KİTAPLIĞIM SAYFASI
    // =========================================================================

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

    // =========================================================================
    // SAYFA 5: EPILOGUE SAYFASI
    // =========================================================================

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
                            JOptionPane.showMessageDialog(this, "Silinemedi: " + ex.getMessage());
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

        int res = JOptionPane.showConfirmDialog(this, p,
                "Epilogue Düzenle - " + ep.bookTitle, JOptionPane.OK_CANCEL_OPTION);
        if (res == JOptionPane.OK_OPTION && !area.getText().trim().isEmpty()) {
            try {
                int newRating = 5 - cmb.getSelectedIndex();
                db.saveEpilogue(currentUser.userId, ep.bookId, newRating, area.getText().trim());
                showEpiloguePage();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Hata: " + ex.getMessage());
            }
        }
    }

    // =========================================================================
    // SAYFA 6: TBR SAYFASI
    // =========================================================================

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

    // =========================================================================
    // SAYFA 7: FAVORİLERİM SAYFASI
    // =========================================================================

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

    // =========================================================================
    // SAYFA 8: ALINTILARIM SAYFASI
    // =========================================================================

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
                for (Book b : found) {
                    cmbFoundBooks.addItem(b);
                }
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
                JOptionPane.showMessageDialog(this, "Hata: " + ex.getMessage());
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

    // =========================================================================
    // SAYFA 9: ARAMA SONUÇLARI & BAŞKA KULLANICININ KİTAPLIĞIM SAYFASI
    // =========================================================================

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
                for (Book b : matchedBooks) {
                    grid.add(createBookCard(b, null));
                }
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
                    for (Book b : books) {
                        grid.add(createBookCard(b, null));
                    }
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

    // =========================================================================
    // SAYFA 10: KİTAP YÖNETİMİ (CRUD)
    // =========================================================================

    public void showBookCrudPage() {
        bookCrudPage.removeAll();
        bookCrudPage.setBackground(Theme.BG_MINT_WHITE);

        JPanel wrapper = new JPanel(new BorderLayout(14, 14));
        wrapper.setBackground(Theme.BG_MINT_WHITE);
        wrapper.setBorder(BorderFactory.createEmptyBorder(16, 20, 20, 20));

        JPanel formCard = new JPanel();
        formCard.setLayout(new BoxLayout(formCard, BoxLayout.Y_AXIS));
        formCard.setBackground(Color.WHITE);
        formCard.setBorder(Theme.cardBorder());
        formCard.setPreferredSize(new Dimension(330, 0));

        JLabel lblFormTitle = new JLabel("Kitap Yönetimi (CRUD)",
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
        JButton btnCreate = Theme.createPrimaryButton("+ Ekle");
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

        JTextField txtFilter = Theme.createPlaceholderTextField(20, "Kitap, yazar veya tür ara...");
        JButton btnSearchTable = Theme.createPrimaryButton("Ara");
        btnSearchTable.setIcon(PixelArtRenderer.getMenuPixelIcon("SEARCH", 15));

        JPanel searchBarInner = new JPanel(new BorderLayout(6, 0));
        searchBarInner.setOpaque(false);
        searchBarInner.add(txtFilter, BorderLayout.CENTER);
        searchBarInner.add(btnSearchTable, BorderLayout.EAST);

        String[] cols = {"ID", "ISBN-13", "Kitap Adı", "Yazar", "Tür", "Yıl", "Sayfa", "Puan"};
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
                currentBooks.addAll(db.searchBooks(txtFilter.getText().trim(), currentUser.userId, 100));
                for (Book b : currentBooks) {
                    model.addRow(new Object[]{
                            b.bookId, b.isbn13, b.title, b.authorsText, b.categoryName,
                            b.publishedYear, b.numPages, String.format("%.2f", b.averageRating)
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
            txtBookId.setText("(Yeni)");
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
                JOptionPane.showMessageDialog(this, "Kitap eklendi!");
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
                        txtDesc.getText(), currentUser.userId);
                loadTable.run();
                JOptionPane.showMessageDialog(this, "Kitap güncellendi!");
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Lütfen tablodan bir kitap seçin!");
            }
        });

        btnDelete.addActionListener(e -> {
            try {
                int bid = Integer.parseInt(txtBookId.getText().trim());
                int ans = JOptionPane.showConfirmDialog(this, "Kitap silinsin mi?", "Sil", JOptionPane.YES_NO_OPTION);
                if (ans == JOptionPane.YES_OPTION) {
                    db.deleteBook(bid);
                    btnClear.doClick();
                    loadTable.run();
                }
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Lütfen tablodan bir kitap seçin!");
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

    // =========================================================================
    // SAYFA 11: YÖNETİCİ PANELİ
    // =========================================================================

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
