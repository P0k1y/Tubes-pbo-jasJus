package id.pbo.resjus.gui;

import java.awt.CardLayout;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

import javax.swing.JPanel;

import id.pbo.resjus.gui.theme.ResJusTheme;

/**
 * Container halaman berbasis CardLayout untuk menampilkan JPanel halaman secara bergantian.
 */
public class ContentPanel extends JPanel {

    private final CardLayout cardLayout;
    private final Map<String, JPanel> pages;
    private String activeKey;

    public ContentPanel() {
        this.cardLayout = new CardLayout();
        this.pages = new LinkedHashMap<>();

        setLayout(cardLayout);
        setBackground(ResJusTheme.WORKSPACE_BG);
    }

    public void addPage(String key, JPanel panel) {
        if (key == null || key.isBlank()) {
            throw new IllegalArgumentException("Key halaman tidak boleh kosong.");
        }
        Objects.requireNonNull(panel, "Panel halaman tidak boleh null.");

        if (pages.containsKey(key)) {
            remove(pages.get(key));
        }

        pages.put(key, panel);
        add(panel, key);

        if (activeKey == null) {
            showPage(key);
        }
    }

    public void showPage(String key) {
        if (!pages.containsKey(key)) {
            throw new IllegalArgumentException("Halaman tidak ditemukan: " + key);
        }
        cardLayout.show(this, key);
        activeKey = key;
        revalidate();
        repaint();
    }

    public boolean containsPage(String key) {
        return pages.containsKey(key);
    }

    public JPanel getPage(String key) {
        return pages.get(key);
    }

    public String getActiveKey() {
        return activeKey;
    }

    public int getPageCount() {
        return pages.size();
    }

    public void clearPages() {
        removeAll();
        pages.clear();
        activeKey = null;
        revalidate();
        repaint();
    }
}
