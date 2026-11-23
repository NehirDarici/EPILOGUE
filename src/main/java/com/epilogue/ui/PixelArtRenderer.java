package com.epilogue.ui;

import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.net.URI;
import java.net.URL;
import java.net.URLConnection;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class PixelArtRenderer {

    public static final String[] AVATAR_TYPES = {
            "PIXEL_ELF",
            "PIXEL_MAGE",
            "PIXEL_OWL",
            "PIXEL_CAT",
            "PIXEL_KNIGHT",
            "PIXEL_BOOKWORM",
            "PIXEL_COFFEE",
            "PIXEL_DETECTIVE"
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

    // 16x16 Pixel Art Avatar Sprite Tanımları
    private static final String[] SPRITE_ELF = {
            "....GGGGGGGG....",
            "...GggggggggG...",
            "..GggmmggggggG..",
            "..GgGGGGGGGGgG..",
            ".KSSgSSSSSSgSSK.",
            ".KSSSSSSSSSSSSK.",
            "..KSWKWSSWKWSS..",
            "..KSSSSSSSSSSS..",
            "...KSSSssSSSK...",
            "...gKSSSSSSKg...",
            "..gggKKKKKKggg..",
            ".gggggYYYYggggg.",
            ".ggggGGGGGGgggg.",
            "..ggGWWWWWWGgg..",
            "..ggGWWWWWWGgg..",
            "...KKKKKKKKKK..."
    };

    private static final String[] SPRITE_MAGE = {
            "......GGGG......",
            ".....GggggG.....",
            "....GggYYggG....",
            "...GggggggggG...",
            "..GGGGGGGGGGGG..",
            ".KKKKKKKKKKKKKK.",
            "...KSSSSSSSSK...",
            "...KSWKWSSWKW...",
            "...KSSSSSSSSK...",
            "...KSSWWWWSSK...",
            "...KWWWWWWWWK...",
            "..GGWWWWWWWWGG..",
            ".GGGgWWWWWWgGGG.",
            ".GGGgYYYYYYgGGG.",
            "..GGGgWWWWgGGG..",
            "...KKKKKKKKKK..."
    };

    private static final String[] SPRITE_OWL = {
            "....KK....KK....",
            "...KGGKKKKGGK...",
            "..KGggggggggGK..",
            "..KGWWWWWWWWGK..",
            ".KGWYYKWWKYYWGK.",
            ".KGWYYKWWKYYWGK.",
            ".KGWWWWYYWWWWGK.",
            "..KGGGGYYGGGGK..",
            "..KGgmmggggmmGK.",
            ".KGggmmggggmmgGK",
            ".KGggmmmmmmmmgGK",
            "..KGgmmmmmmmmGK.",
            "..KGgggggggggGK.",
            "...KKGgggggGKK..",
            "....KYYK.KYYK...",
            "....KKK...KKK..."
    };

    private static final String[] SPRITE_CAT = {
            "..KK........KK..",
            ".KGGK......KGGK.",
            ".KGmGK....KGmGK.",
            ".KGGGKKKKKKGGGK.",
            ".KGggggggggggGK.",
            "KGgWWKggggKWWgGK",
            "KGgWWKggggKWWgGK",
            "KGgggggRRgggggGK",
            ".KGggKKggKKggGK.",
            "..KGggggggggGK..",
            "..KYYYYYYYYYYK..",
            ".KGggggggggggGK.",
            ".KGggWWWWWWggGK.",
            ".KGggWGGGGWggGK.",
            "..KGgWWWWWWgGK..",
            "...KKKKKKKKKK..."
    };

    private static final String[] SPRITE_KNIGHT = {
            "....KKKKKKKK....",
            "...KGGGGGGGGK...",
            "..KGgmmmmmmgGK..",
            "..KGggggggggGK..",
            ".KGgKKKKKKKKgGK.",
            ".KGgKWWggWWKgGK.",
            ".KGgKKKKKKKKgGK.",
            ".KGgggGGGGgggGK.",
            "..KGgGGGGGGgGK..",
            "..KGGGGGGGGGGK..",
            ".KGGgYYYYYYgGGK.",
            ".KGGgGGGGGGgGGK.",
            ".KGGgGWWWWGgGGK.",
            "..KGgGWWWWGgGK..",
            "...KGGGGGGGGK...",
            "....KKKKKKKK...."
    };

    private static final String[] SPRITE_BOOKWORM = {
            "....BBBBBBBB....",
            "...BBBBBBBBBB...",
            "..BBBBBBBBBBBB..",
            "..BSSSSSSSSSSB..",
            "..KKKKKKKKKKKK..",
            "..KWKSSKKSSKWK..",
            "..KKKKKKKKKKKK..",
            "..KSSSSSSSSSSK..",
            "...KSSSssSSSK...",
            "....KKKKKKKK....",
            "..GGgWWWWWWgGG..",
            ".GGGgWGGGGWgGGG.",
            ".GGGgWGGGGWgGGG.",
            ".GGGgWWWWWWgGGG.",
            "..GGGGGGGGGGGG..",
            "...KKKKKKKKKK..."
    };

    private static final String[] SPRITE_COFFEE = {
            "....BBBBBBBB....",
            "...BssssssssB...",
            "..BSssssssssSB..",
            "..BSSSSSSSSSSB..",
            "..KSWKWSSWKWSS..",
            "..KSSSSSSSSSSS..",
            "...KSSSssSSSK...",
            "....KKKKKKKK....",
            "..GGGGGGGGGGGG..",
            ".GGGGgWWWWgGGGG.",
            ".GGGgWmmmmWgGGG.",
            ".GGGgWWWWWWgWWK.",
            ".GGGgWWWWWWgG.K.",
            "..GGGgWWWWgWWK..",
            "...GGGGGGGGGG...",
            "....KKKKKKKK...."
    };

    private static final String[] SPRITE_DETECTIVE = {
            "....GGGGGGGG....",
            "...GggggggggG...",
            "..GggYYYYYYggG..",
            ".GGGGGGGGGGGGGG.",
            ".KKKKKKKKKKKKKK.",
            "..KSSSSSSSSSSK..",
            "..KKKKKKKKKKKK..",
            "..KWWKSSSSKWWK..",
            "..KSSSSSSSSSSK..",
            "...KSSBBBBSSK...",
            "..GBBKKKKKKBBG..",
            ".GBBBgYYYYgBBBG.",
            ".GBBBgGGGGgBBBG.",
            "..GBBgWWWWgBBG..",
            "..GBBgWWWWgBBG..",
            "...KKKKKKKKKK..."
    };

    // 12x12 Pixel Art Menü ve Buton İkonları (Bozuk Unicode sembolleri yerine %100 net Pixel Art ikonlar)
    private static String[] getMiniIconSprite(String iconName) {
        switch (iconName) {
            case "HOME":
                return new String[]{
                        ".....GG.....",
                        "....GggG....",
                        "...GggggG...",
                        "..GggggggG..",
                        ".GGGGGGGGGG.",
                        "..GWWWWWWG..",
                        "..GWGGGGWG..",
                        "..GWGGGGWG..",
                        "..GWWYYWWG..",
                        "..GWWYYWWG..",
                        "..GGGGGGGG..",
                        "............"
                };
            case "BOOK":
                return new String[]{
                        ".GGGGGGGGGG.",
                        ".GWWWWWWWWG.",
                        ".GWggggggWG.",
                        ".GWWWWWWWWG.",
                        ".GWggggggWG.",
                        ".GWWWWWWWWG.",
                        ".GWggggggWG.",
                        ".GWWWWWWWWG.",
                        ".GGGGGGGGGG.",
                        ".GWWWWWWWWG.",
                        ".GGGGGGGGGG.",
                        "............"
                };
            case "PEN":
                return new String[]{
                        "........GGG.",
                        ".......GggG.",
                        "......GgggG.",
                        ".....GgggG..",
                        "....GgggG...",
                        "...GgggG....",
                        "..GgggG.....",
                        ".GYYgG......",
                        ".GYYG.......",
                        "GKK.........",
                        "GGGGGGGGGGG.",
                        "............"
                };
            case "BOOKMARK":
                return new String[]{
                        "..GGGGGGGG..",
                        "..GggggggG..",
                        "..GgYYYYgG..",
                        "..GggggggG..",
                        "..GggggggG..",
                        "..GggggggG..",
                        "..GggggggG..",
                        "..GggggggG..",
                        "..GggGGggG..",
                        "..GgG..GgG..",
                        "..GG....GG..",
                        "............"
                };
            case "HEART":
                return new String[]{
                        "............",
                        ".GGG....GGG.",
                        "GgggG..GgggG",
                        "GgmggGGggggG",
                        "GgmggggggggG",
                        "GggggggggggG",
                        ".GggggggggG.",
                        "..GggggggG..",
                        "...GggggG...",
                        "....GggG....",
                        ".....GG.....",
                        "............"
                };
            case "QUOTE":
                return new String[]{
                        ".GGGGGGGGGG.",
                        "GWWWWWWWWWWG",
                        "GWKKWWWWKKWG",
                        "GWKKWWWWKKWG",
                        "GWWKWWWWKWWG",
                        "GWWWWWWWWWWG",
                        "GWggggggggWG",
                        "GWWWWWWWWWWG",
                        ".GGGGGGWWGGG",
                        "......GWG...",
                        ".....GG.....",
                        "............"
                };
            case "CARD":
                return new String[]{
                        "..GGGGGGGG..",
                        ".GWWWWWWWWG.",
                        ".GWYYYYYYWG.",
                        ".GWWWWWWWWG.",
                        ".GWggggggWG.",
                        ".GWggggggWG.",
                        ".GWWWWWWWWG.",
                        ".GWggggggWG.",
                        ".GWWWWWWWWG.",
                        "..GGGGGGGG..",
                        "............",
                        "............"
                };
            case "WRENCH":
                return new String[]{
                        "......GGGG..",
                        ".....GggggG.",
                        ".....GggGGG.",
                        ".....GgggG..",
                        "....GgggG...",
                        "...GgggG....",
                        "..GgggG.....",
                        ".GgggG......",
                        "GgggG.......",
                        "GggG........",
                        ".GG.........",
                        "............"
                };
            case "SHIELD":
                return new String[]{
                        ".GGGGGGGGGG.",
                        "GggggggggggG",
                        "GgYYYYYYYYgG",
                        "GgYggggggYgG",
                        "GgYggggggYgG",
                        "GgYggggggYgG",
                        ".GgYggggYgG.",
                        "..GgYggYgG..",
                        "...GgYYgG...",
                        "....GggG....",
                        ".....GG.....",
                        "............"
                };
            case "USER":
                return new String[]{
                        "....GGGG....",
                        "...GggggG...",
                        "...GggggG...",
                        "...GggggG...",
                        "....GGGG....",
                        "............",
                        "..GGGGGGGG..",
                        ".GggggggggG.",
                        "GggggggggggG",
                        "GggggggggggG",
                        "GGGGGGGGGGGG",
                        "............"
                };
            case "SEARCH":
                return new String[]{
                        "..GGGGGG....",
                        ".GgWWWWgG...",
                        "GgWmmmmWgG..",
                        "GgWmmmmWgG..",
                        "GgWmmmmWgG..",
                        ".GgWWWWgG...",
                        "..GGGGGGgG..",
                        ".......GggG.",
                        "........GggG",
                        ".........GGG",
                        "............",
                        "............"
                };
            case "MENU":
                return new String[]{
                        "............",
                        ".WWWWWWWWWW.",
                        ".WWWWWWWWWW.",
                        "............",
                        "............",
                        ".WWWWWWWWWW.",
                        ".WWWWWWWWWW.",
                        "............",
                        "............",
                        ".WWWWWWWWWW.",
                        ".WWWWWWWWWW.",
                        "............"
                };
            default:
                return new String[]{
                        ".....YY.....",
                        ".....YY.....",
                        "....YYYY....",
                        ".YYYYYYYYYY.",
                        "..YYYYYYYY..",
                        "...YYYYYY...",
                        "...YYYYYY...",
                        "..YYYYYYYY..",
                        "..YYY..YYY..",
                        ".YY......YY.",
                        "............",
                        "............"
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
                        raw.setRGB(x, y, mapPixelColor(ch, iconName).getRGB());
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

    private static Color mapPixelColor(char c, String type) {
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
                    raw.setRGB(x, y, mapPixelColor(ch, avatarType).getRGB());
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
                ".......GG.......",
                "......GmmG......",
                ".....GmmmmG.....",
                "....GGgmmgGG....",
                "......GggG......",
                ".KKKKKKggKKKKKK.",
                "KGWWWWWWWWWWWWGK",
                "KGWgggWKKWgggWGK",
                "KGWWWWWKKWWWWWGK",
                "KGWgggWKKWgggWGK",
                "KGWWWWWKKWWWWWGK",
                "KGWgggWKKWgggWGK",
                "KGWWWWWKKWWWWWGK",
                "KGGGGGGKKGGGGGGK",
                ".KKKKKKYYKKKKKK.",
                "......KKKK......"
        };
        BufferedImage raw = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 16; y++) {
            String row = logoSprite[y];
            for (int x = 0; x < 16; x++) {
                char ch = row.charAt(x);
                if (ch != '.') {
                    raw.setRGB(x, y, mapPixelColor(ch, "LOGO").getRGB());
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
                new Color(27, 67, 50),
                new Color(45, 106, 79),
                new Color(38, 84, 70),
                new Color(52, 116, 90),
                new Color(31, 78, 59)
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
            g2.drawString(catShort, Math.max(16, w / 7), 24);
        }

        g2.setColor(Color.WHITE);
        g2.setFont(new Font("Segoe UI", Font.BOLD, Math.max(11, w / 10)));
        String safeTitle = (title != null && !title.isEmpty()) ? title : "Epilogue Kitabı";
        FontMetrics fm = g2.getFontMetrics();
        int maxLineW = w - Math.max(28, w / 4);
        int startX = Math.max(16, w / 7);
        int curY = 46;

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
            String authShort = author.length() > 18 ? author.substring(0, 17) + "." : author;
            g2.drawString(authShort, startX, h - 16);
        }

        g2.dispose();
        return img;
    }
}
