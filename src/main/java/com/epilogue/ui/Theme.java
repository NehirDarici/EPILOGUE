package com.epilogue.ui;

import javax.swing.*;
import javax.swing.border.Border;
import java.awt.*;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

public class Theme {

    // Yeşil - Beyaz Renk Paleti (Green & White Palette)
    public static final Color DARK_FOREST = new Color(27, 67, 50);      // #1B4332 - Ana Koyu Yeşil
    public static final Color PRIMARY_GREEN = new Color(45, 106, 79);   // #2D6A4F - Birincil Yeşil
    public static final Color MEDIUM_GREEN = new Color(64, 145, 108);   // #40916C - Orta Yeşil
    public static final Color ACCENT_GREEN = new Color(82, 183, 136);   // #52B788 - Canlı Vurgu Yeşili
    public static final Color SOFT_MINT = new Color(216, 243, 220);     // #D8F3DC - Açık Nane Yeşili
    public static final Color BG_MINT_WHITE = new Color(243, 249, 245); // #F3F9F5 - Sayfa Arka Planı
    public static final Color CARD_WHITE = Color.WHITE;                 // #FFFFFF - Kart Beyazı
    public static final Color BORDER_GREEN = new Color(183, 228, 199);  // #B7E4C7 - İnce Yeşil Çerçeve
    public static final Color TEXT_DARK = new Color(20, 45, 34);        // Koyu Orman Metin Rengi
    public static final Color TEXT_MUTED = new Color(88, 120, 104);     // İkincil Metin Rengi
    public static final Color GOLD_STAR = new Color(230, 168, 0);       // Yıldız Puanı Rengi
    public static final Color DANGER_RED = new Color(192, 57, 43);      // Silme / Uyarı Rengi

    public static final Font FONT_TITLE = new Font("Segoe UI", Font.BOLD, 22);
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

    // Windows LookAndFeel'de buton arka planının yalnızca üzerine gelindiğinde (hover)
    // görünmesi sorununu tamamen ortadan kaldıran özel çizimli JButton:
    private static class StyledButton extends JButton {
        private Color normalBg;
        private Color hoverBg;
        private Color normalFg;
        private Color hoverFg;
        private Color borderCol;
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
            setBorder(BorderFactory.createEmptyBorder(8, 16, 8, 16));

            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    hovered = true;
                    setForeground(StyledButton.this.hoverFg);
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
            g2.setColor(hovered && isEnabled() ? hoverBg : getBackground());
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), 8, 8);
            g2.setColor(borderCol);
            g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 8, 8);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    public static JButton createPrimaryButton(String text) {
        StyledButton btn = new StyledButton(
                text,
                PRIMARY_GREEN,
                MEDIUM_GREEN,
                Color.WHITE,
                Color.WHITE,
                DARK_FOREST
        );
        btn.setFont(FONT_BOLD);
        return btn;
    }

    public static JButton createOutlineButton(String text) {
        StyledButton btn = new StyledButton(
                text,
                Color.WHITE,
                SOFT_MINT,
                DARK_FOREST,
                DARK_FOREST,
                PRIMARY_GREEN
        );
        btn.setFont(FONT_BOLD);
        return btn;
    }

    public static JButton createDangerButton(String text) {
        StyledButton btn = new StyledButton(
                text,
                new Color(253, 237, 236),
                DANGER_RED,
                DANGER_RED,
                Color.WHITE,
                new Color(215, 140, 130)
        );
        btn.setFont(FONT_SMALL_BOLD);
        btn.setBorder(BorderFactory.createEmptyBorder(6, 12, 6, 12));
        return btn;
    }

    // İçinde her zaman doğrudan görünür açıklama (placeholder) metni bulunan arama/metin kutusu:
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

        public void setPlaceholder(String placeholder) {
            this.placeholder = placeholder;
            repaint();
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

    // Tasarım Defteri (Sayfa 1) Şifre Kriterleri Kontrolleri:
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
            if (!Character.isLetterOrDigit(c) && !Character.isWhitespace(c)) {
                return true;
            }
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
        if (!hasMinLength8(pwd)) {
            return "Şifre en az 8 karakter uzunluğunda olmalıdır!";
        }
        if (!hasUpperAndLower(pwd)) {
            return "Şifre en az 1 büyük harf ve 1 küçük harf içermelidir!";
        }
        if (!hasDigit(pwd)) {
            return "Şifre en az 1 rakam (0-9) içermelidir!";
        }
        if (!hasSpecialChar(pwd)) {
            return "Şifre en az 1 özel karakter (!, @, #, $, %, ., _ vb.) içermelidir!";
        }
        return null;
    }
}
