package com.epilogue.ui;

import com.epilogue.db.DatabaseManager;
import com.epilogue.model.Models.User;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.*;

public class LoginFrame extends JFrame {

    private final DatabaseManager db;
    private final CardLayout cardLayout = new CardLayout();
    private final JPanel rightCardContainer = new JPanel(cardLayout);

    private JTextField txtLoginUser;
    private JPasswordField txtLoginPass;

    public LoginFrame(DatabaseManager db) {
        this.db = db;
        setTitle("EPILOGUE - Sosyal Kütüphane ve Kitap İnceleme Platformu");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1000, 660);
        setMinimumSize(new Dimension(920, 610));
        setLocationRelativeTo(null);

        initUI();
    }

    private void initUI() {
        JPanel root = new JPanel(new GridLayout(1, 2, 0, 0));

        // SOL PANEL: Yeşil Marka & Pixel Art Logo Alanı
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

        // Pixel Art Avatar Vitrini
        JPanel avatarRow = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 0));
        avatarRow.setOpaque(false);
        avatarRow.add(new JLabel(PixelArtRenderer.getPixelAvatarIcon("PIXEL_ELF", 44)));
        avatarRow.add(new JLabel(PixelArtRenderer.getPixelAvatarIcon("PIXEL_MAGE", 44)));
        avatarRow.add(new JLabel(PixelArtRenderer.getPixelAvatarIcon("PIXEL_OWL", 44)));
        avatarRow.add(new JLabel(PixelArtRenderer.getPixelAvatarIcon("PIXEL_CAT", 44)));
        avatarRow.add(new JLabel(PixelArtRenderer.getPixelAvatarIcon("PIXEL_KNIGHT", 44)));

        JLabel lblFeatures = new JLabel("<html><div style='text-align:center; color:#D8F3DC; font-size:11px;'>" +
                "- 6.800+ Normalize Kitap, Yazar ve Tür Veritabanı (3NF)<br>" +
                "- Kişiselleştirilmiş Bugünün Önerileri ve Flashcard (Öneri'dir)<br>" +
                "- Kitaplığım, Epilogue İncelemeleri, TBR, Favorilerim ve Alıntılarım<br>" +
                "- Stored Procedure, Function ve Trigger Destekli PostgreSQL Mimarisi" +
                "</div></html>");
        lblFeatures.setAlignmentX(Component.CENTER_ALIGNMENT);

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
        brandContent.add(Box.createVerticalStrut(24));
        brandContent.add(lblFeatures);
        brandContent.add(Box.createVerticalStrut(26));
        brandContent.add(btnDbSettings);

        leftBrand.add(brandContent);

        // SAĞ PANEL: Giriş / Kayıt Ol / Şifremi Unuttum Kartları
        rightCardContainer.setBackground(Theme.BG_MINT_WHITE);
        rightCardContainer.add(buildLoginPanel(), "LOGIN");
        rightCardContainer.add(buildRegisterPanel(), "REGISTER");
        rightCardContainer.add(buildForgotPasswordPanel(), "FORGOT");

        root.add(leftBrand);
        root.add(rightCardContainer);
        setContentPane(root);
    }

    // 1. GİRİŞ EKRANI PANELİ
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
        card.setPreferredSize(new Dimension(430, 540));

        JLabel lblHeader = new JLabel("Giriş Ekranı");
        lblHeader.setFont(Theme.FONT_TITLE);
        lblHeader.setForeground(Theme.DARK_FOREST);
        lblHeader.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel lblSub = new JLabel("Kullanıcı adınız ve şifreniz ile EPILOGUE hesabınıza giriş yapın.");
        lblSub.setFont(Theme.FONT_BODY);
        lblSub.setForeground(Theme.TEXT_MUTED);
        lblSub.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel lblUser = new JLabel("Kullanıcı Adı (Username):");
        lblUser.setFont(Theme.FONT_BOLD);
        lblUser.setForeground(Theme.TEXT_DARK);
        lblUser.setAlignmentX(Component.LEFT_ALIGNMENT);

        txtLoginUser = Theme.createPlaceholderTextField(20, "Kullanıcı adınızı yazın (Örn: nehir, yazar_eren, admin)...");
        txtLoginUser.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        txtLoginUser.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel lblPass = new JLabel("Şifre (Password):");
        lblPass.setFont(Theme.FONT_BOLD);
        lblPass.setForeground(Theme.TEXT_DARK);
        lblPass.setAlignmentX(Component.LEFT_ALIGNMENT);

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

        // Hızlı Demo Giriş Butonları
        JPanel demoPanel = new JPanel(new GridLayout(2, 2, 6, 6));
        demoPanel.setBackground(Theme.BG_MINT_WHITE);
        demoPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createTitledBorder(
                        BorderFactory.createLineBorder(Theme.BORDER_GREEN),
                        "Hızlı Demo Girişi (3 Kullanıcı Tipini Deneyin)"
                ),
                BorderFactory.createEmptyBorder(6, 6, 6, 6)
        ));
        demoPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 110));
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
        card.add(Box.createVerticalStrut(4));
        card.add(lblSub);
        card.add(Box.createVerticalStrut(18));
        card.add(lblUser);
        card.add(Box.createVerticalStrut(6));
        card.add(txtLoginUser);
        card.add(Box.createVerticalStrut(14));
        card.add(lblPass);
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

    // 2. KAYIT OL PANELİ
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
        card.setPreferredSize(new Dimension(430, 565));

        JLabel lblHeader = new JLabel("Yeni Hesap Oluştur (Kayıt Ol)");
        lblHeader.setFont(Theme.FONT_SUBTITLE);
        lblHeader.setForeground(Theme.DARK_FOREST);
        lblHeader.setAlignmentX(Component.LEFT_ALIGNMENT);

        JTextField txtRegUser = Theme.createPlaceholderTextField(20, "Yeni kullanıcı adınızı yazın...");
        txtRegUser.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        txtRegUser.setAlignmentX(Component.LEFT_ALIGNMENT);

        JTextField txtRegEmail = Theme.createPlaceholderTextField(20, "E-posta adresinizi yazın (Örn: ad@epilogue.app)...");
        txtRegEmail.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        txtRegEmail.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPasswordField txtRegPass = Theme.createPasswordField(20);
        txtRegPass.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        txtRegPass.setAlignmentX(Component.LEFT_ALIGNMENT);

        String[] roleOptions = {
                "OKUR - Okur (Standart Kütüphane Kullanıcısı)",
                "ONAYLI_YAZAR - Onaylı Yazar ve Edebiyat Eleştirmeni"
        };
        JComboBox<String> cmbRole = new JComboBox<>(roleOptions);
        cmbRole.setFont(Theme.FONT_BODY);
        cmbRole.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        cmbRole.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel avatarSelectPanel = new JPanel(new BorderLayout(10, 0));
        avatarSelectPanel.setOpaque(false);
        avatarSelectPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 52));
        avatarSelectPanel.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel lblAvatarPreview = new JLabel(PixelArtRenderer.getPixelAvatarIcon(PixelArtRenderer.AVATAR_TYPES[0], 44));
        JComboBox<String> cmbAvatar = new JComboBox<>(PixelArtRenderer.AVATAR_TYPES);
        cmbAvatar.setFont(Theme.FONT_BODY);
        cmbAvatar.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean isSelected, boolean cellHasFocus) {
                JLabel l = (JLabel) super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                String code = String.valueOf(value);
                l.setText(PixelArtRenderer.getAvatarDisplayName(code));
                l.setIcon(PixelArtRenderer.getPixelAvatarIcon(code, 22));
                return l;
            }
        });
        cmbAvatar.addActionListener(e -> {
            String sel = (String) cmbAvatar.getSelectedItem();
            lblAvatarPreview.setIcon(PixelArtRenderer.getPixelAvatarIcon(sel, 44));
        });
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

        JButton btnRegister = Theme.createPrimaryButton("Kayıt Ol (sp_register_user)");
        btnRegister.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        btnRegister.setAlignmentX(Component.LEFT_ALIGNMENT);
        btnRegister.addActionListener(e -> {
            String u = txtRegUser.getText().trim();
            String em = txtRegEmail.getText().trim();
            String pw = new String(txtRegPass.getPassword());
            if (u.isEmpty() || em.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Kullanıcı adı ve e-posta alanları zorunludur!", "Uyarı", JOptionPane.WARNING_MESSAGE);
                return;
            }
            String err = Theme.validatePasswordCriteria(pw);
            if (err != null) {
                JOptionPane.showMessageDialog(this, err, "Şifre Kriterleri Sağlanmadı", JOptionPane.WARNING_MESSAGE);
                return;
            }
            String roleCode = cmbRole.getSelectedIndex() == 1 ? "ONAYLI_YAZAR" : "OKUR";
            String avatar = (String) cmbAvatar.getSelectedItem();
            try {
                db.registerUser(u, em, pw, roleCode, avatar);
                JOptionPane.showMessageDialog(this,
                        "Kayıt başarıyla tamamlandı! Şimdi giriş yapabilirsiniz.",
                        "Kayıt Başarılı", JOptionPane.INFORMATION_MESSAGE);
                txtLoginUser.setText(u);
                txtLoginPass.setText(pw);
                cardLayout.show(rightCardContainer, "LOGIN");
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this,
                        "Kayıt sırasında hata oluştu:\n" + ex.getMessage(),
                        "Veritabanı Hatası", JOptionPane.ERROR_MESSAGE);
            }
        });

        JButton btnBack = Theme.createOutlineButton("<- Giriş Ekranına Dön");
        btnBack.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        btnBack.setAlignmentX(Component.LEFT_ALIGNMENT);
        btnBack.addActionListener(e -> cardLayout.show(rightCardContainer, "LOGIN"));

        card.add(lblHeader);
        card.add(Box.createVerticalStrut(12));
        card.add(createFieldLabel("Kullanıcı Adı (Username):"));
        card.add(txtRegUser);
        card.add(Box.createVerticalStrut(8));
        card.add(createFieldLabel("E-Posta Adresi:"));
        card.add(txtRegEmail);
        card.add(Box.createVerticalStrut(8));
        card.add(createFieldLabel("Kullanıcı Tipi Seçiniz:"));
        card.add(cmbRole);
        card.add(Box.createVerticalStrut(8));
        card.add(createFieldLabel("Pixel Art Avatar Seçiniz:"));
        card.add(avatarSelectPanel);
        card.add(Box.createVerticalStrut(8));
        card.add(createFieldLabel("Şifre (Password):"));
        card.add(txtRegPass);
        card.add(Box.createVerticalStrut(6));
        card.add(lblCriteria);
        card.add(Box.createVerticalStrut(12));
        card.add(btnRegister);
        card.add(Box.createVerticalStrut(8));
        card.add(btnBack);

        outer.add(card);
        return outer;
    }

    // 3. ŞİFREMİ UNUTTUM PANELİ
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
        card.setPreferredSize(new Dimension(430, 530));

        JLabel lblHeader = new JLabel("Şifremi Unuttum");
        lblHeader.setFont(Theme.FONT_TITLE);
        lblHeader.setForeground(Theme.DARK_FOREST);
        lblHeader.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel lblSub = new JLabel("Yeni şifrenizi aşağıdaki kriterlere uygun olarak 2 kez giriniz.");
        lblSub.setFont(Theme.FONT_SMALL);
        lblSub.setForeground(Theme.TEXT_MUTED);
        lblSub.setAlignmentX(Component.LEFT_ALIGNMENT);

        JTextField txtForgotUser = Theme.createPlaceholderTextField(20, "Şifresini sıfırlayacağınız kullanıcı adını yazın...");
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

        JButton btnReset = Theme.createPrimaryButton("Şifreyi Güncelle (sp_reset_password)");
        btnReset.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        btnReset.setAlignmentX(Component.LEFT_ALIGNMENT);
        btnReset.addActionListener(e -> {
            String u = txtForgotUser.getText().trim();
            String p1 = new String(txtNewPass1.getPassword());
            String p2 = new String(txtNewPass2.getPassword());

            if (u.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Lütfen kullanıcı adınızı giriniz!", "Uyarı", JOptionPane.WARNING_MESSAGE);
                return;
            }
            String err = Theme.validatePasswordCriteria(p1);
            if (err != null) {
                JOptionPane.showMessageDialog(this, err, "Şifre Kriterleri Sağlanmadı", JOptionPane.WARNING_MESSAGE);
                return;
            }
            if (!p1.equals(p2)) {
                JOptionPane.showMessageDialog(this, "Girilen iki yeni şifre birbiriyle eşleşmiyor!", "Şifre Eşleşme Hatası", JOptionPane.WARNING_MESSAGE);
                return;
            }

            try {
                db.resetPassword(u, p1);
                JOptionPane.showMessageDialog(this,
                        "Şifreniz başarıyla güncellendi! Yeni şifrenizle giriş yapabilirsiniz.",
                        "Şifre Güncellendi", JOptionPane.INFORMATION_MESSAGE);
                txtLoginUser.setText(u);
                txtLoginPass.setText(p1);
                cardLayout.show(rightCardContainer, "LOGIN");
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this,
                        "Şifre güncellenemedi:\n" + ex.getMessage(),
                        "Hata", JOptionPane.ERROR_MESSAGE);
            }
        });

        JButton btnBack = Theme.createOutlineButton("<- Giriş Ekranına Dön");
        btnBack.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        btnBack.setAlignmentX(Component.LEFT_ALIGNMENT);
        btnBack.addActionListener(e -> cardLayout.show(rightCardContainer, "LOGIN"));

        card.add(lblHeader);
        card.add(Box.createVerticalStrut(4));
        card.add(lblSub);
        card.add(Box.createVerticalStrut(14));
        card.add(createFieldLabel("Kullanıcı Adı (Username):"));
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
        html.append(formatCrit(cUpperLower, "En az 1 büyük, 1 küçük harf içermeli")).append("<br>");
        html.append(formatCrit(cSpecial, "En az 1 özel karakter içermeli (!@#$ vb.)")).append("<br>");
        html.append(formatCrit(cLen, "En az 8 karakter olmalı")).append("<br>");
        html.append(formatCrit(cDigit, "En az 1 rakam içermeli"));
        if (p2 != null) {
            boolean match = !p1.isEmpty() && p1.equals(p2);
            html.append("<br>").append(formatCrit(match, "2 kez yazılan yeni şifreler eşleşmeli"));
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
            JOptionPane.showMessageDialog(this, "Lütfen kullanıcı adı ve şifrenizi giriniz.", "Uyarı", JOptionPane.WARNING_MESSAGE);
            return;
        }
        try {
            User user = db.authenticate(u, p);
            if (user == null) {
                JOptionPane.showMessageDialog(this,
                        "Geçersiz kullanıcı adı veya şifre!\nDemo giriş için alttaki hızlı giriş butonlarını kullanabilirsiniz.",
                        "Giriş Başarısız", JOptionPane.ERROR_MESSAGE);
                return;
            }
            MainFrame mainFrame = new MainFrame(db, user);
            mainFrame.setVisible(true);
            this.dispose();
        } catch (Exception ex) {
            int ans = JOptionPane.showConfirmDialog(this,
                    "PostgreSQL veritabanına bağlanılamadı veya tablolar henüz kurulmadı:\n" + ex.getMessage() +
                    "\n\nPostgreSQL bağlantı ayarlarını açıp veritabanını otomatik kurmak ister misiniz?",
                    "Veritabanı Bağlantı Ayarı", JOptionPane.YES_NO_OPTION);
            if (ans == JOptionPane.YES_OPTION) {
                showDatabaseSetupDialog(this, db, true);
            }
        }
    }

    public static boolean showDatabaseSetupDialog(Component parent, DatabaseManager db, boolean autoRunSetup) {
        JDialog dlg = new JDialog(parent instanceof Frame ? (Frame) parent : null,
                "EPILOGUE - PostgreSQL (pgAdmin 4) Bağlantı ve Otomatik Kurulum", true);
        dlg.setSize(520, 420);
        dlg.setLocationRelativeTo(parent);

        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBackground(Color.WHITE);
        panel.setBorder(BorderFactory.createEmptyBorder(20, 24, 20, 24));

        JLabel lblTitle = new JLabel("PostgreSQL Veritabanı Bağlantısı");
        lblTitle.setFont(Theme.FONT_SUBTITLE);
        lblTitle.setForeground(Theme.DARK_FOREST);

        JLabel lblInfo = new JLabel("<html>pgAdmin 4 / PostgreSQL şifrenizi giriniz. Uygulama <b>epilogue_db</b> veritabanını, " +
                "3NF tabloları, Stored Procedure, Trigger ve 6.800+ kitaplık veri setini otomatik kuracaktır.</html>");
        lblInfo.setFont(Theme.FONT_SMALL);
        lblInfo.setForeground(Theme.TEXT_MUTED);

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

        JButton btnConnectAndSetup = Theme.createPrimaryButton("Bağlan ve Veritabanını Otomatik Kur");
        btnConnectAndSetup.addActionListener(e -> {
            db.saveProperties(
                    txtHost.getText(),
                    txtPort.getText(),
                    txtDbName.getText(),
                    txtUser.getText(),
                    new String(txtPass.getPassword())
            );
            btnConnectAndSetup.setEnabled(false);
            lblStatus.setText("Bağlanılıyor ve veritabanı kuruluyor, lütfen bekleyin (yaklaşık 3-5 sn)...");
            new Thread(() -> {
                try {
                    db.ensureDatabaseAndSchemaSetup(msg ->
                            SwingUtilities.invokeLater(() -> lblStatus.setText(msg))
                    );
                    success[0] = true;
                    SwingUtilities.invokeLater(() -> {
                        JOptionPane.showMessageDialog(dlg,
                                "PostgreSQL bağlantısı ve EPILOGUE veritabanı kurulumu başarıyla tamamlandı!",
                                "Kurulum Başarılı", JOptionPane.INFORMATION_MESSAGE);
                        dlg.dispose();
                    });
                } catch (Exception ex) {
                    SwingUtilities.invokeLater(() -> {
                        btnConnectAndSetup.setEnabled(true);
                        lblStatus.setText("Hata: " + ex.getMessage());
                        JOptionPane.showMessageDialog(dlg,
                                "PostgreSQL bağlantısı veya kurulumu başarısız:\n" + ex.getMessage() +
                                "\n\nLütfen PostgreSQL şifrenizi kontrol edin.",
                                "Bağlantı Hatası", JOptionPane.ERROR_MESSAGE);
                    });
                }
            }).start();
        });

        panel.add(lblTitle);
        panel.add(Box.createVerticalStrut(6));
        panel.add(lblInfo);
        panel.add(Box.createVerticalStrut(14));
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
