package com.epilogue;

import com.epilogue.db.DatabaseManager;
import com.epilogue.ui.LoginFrame;
import com.epilogue.ui.PixelArtRenderer;
import com.epilogue.ui.Theme;

import javax.swing.*;
import java.awt.*;

public class Main {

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
                // PostgreSQL şifresi db.properties içindeki varsayılan değerden farklıysa kullanıcıya sorup otomatik kurar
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
}
