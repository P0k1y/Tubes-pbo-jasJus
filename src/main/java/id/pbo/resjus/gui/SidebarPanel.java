package id.pbo.resjus.gui;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.geom.RoundRectangle2D;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

import id.pbo.resjus.gui.theme.ResJusTheme;

/**
 * Sidebar navigasi utama berwarna hijau gelap sesuai desain Figma ResJus.
 */
public class SidebarPanel extends JPanel {

    private final JPanel navListPanel;
    private final Map<String, NavButton> navButtons;
    private final NavButton logoutButton;
    private final JPanel logoutRow;

    private String activeKey;

    public SidebarPanel() {
        this.navButtons = new LinkedHashMap<>();

        setLayout(new BorderLayout());
        setBackground(ResJusTheme.DARK_GREEN);
        setPreferredSize(new Dimension(ResJusTheme.SIDEBAR_WIDTH, 0));
        setMinimumSize(new Dimension(ResJusTheme.SIDEBAR_WIDTH, 0));
        setBorder(ResJusTheme.padding(
                ResJusTheme.SPACE_24,
                ResJusTheme.SPACE_16,
                ResJusTheme.SPACE_16,
                ResJusTheme.SPACE_16));

        add(buatBrandHeader(), BorderLayout.NORTH);

        JPanel tengahPanel = new JPanel();
        tengahPanel.setOpaque(false);
        tengahPanel.setLayout(new BoxLayout(tengahPanel, BoxLayout.Y_AXIS));
        tengahPanel.setBorder(ResJusTheme.padding(ResJusTheme.SPACE_32, 0, ResJusTheme.SPACE_16, 0));

        JLabel labelMenuSection = new JLabel("RUANG KERJA");
        labelMenuSection.setFont(ResJusTheme.fontBold(ResJusTheme.FONT_SIZE_SM));
        labelMenuSection.setForeground(ResJusTheme.TEXT_ON_DARK_MUTED);
        labelMenuSection.setAlignmentX(Component.LEFT_ALIGNMENT);
        labelMenuSection.setBorder(ResJusTheme.padding(0, ResJusTheme.SPACE_8, ResJusTheme.SPACE_8, 0));

        navListPanel = new JPanel();
        navListPanel.setOpaque(false);
        navListPanel.setLayout(new BoxLayout(navListPanel, BoxLayout.Y_AXIS));
        navListPanel.setAlignmentX(Component.LEFT_ALIGNMENT);

        tengahPanel.add(labelMenuSection);
        tengahPanel.add(navListPanel);
        tengahPanel.add(Box.createVerticalGlue());

        add(tengahPanel, BorderLayout.CENTER);

        logoutButton = new NavButton("Keluar");
        logoutRow = new JPanel(new BorderLayout());
        logoutRow.setOpaque(false);
        logoutRow.add(logoutButton, BorderLayout.CENTER);
        logoutRow.setVisible(false);

        add(buatFooter(), BorderLayout.SOUTH);
    }

    private JPanel buatBrandHeader() {
        JPanel brandPanel = new JPanel(new BorderLayout(ResJusTheme.SPACE_12, 0));
        brandPanel.setOpaque(false);

        JPanel logoBadge = new JPanel() {
            @Override
            public Dimension getPreferredSize() {
                return new Dimension(36, 36);
            }

            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                try {
                    g2.setRenderingHint(
                            RenderingHints.KEY_ANTIALIASING,
                            RenderingHints.VALUE_ANTIALIAS_ON);

                    g2.setColor(ResJusTheme.ACCENT_YELLOW);
                    g2.fill(new RoundRectangle2D.Double(
                            0, 0, getWidth(), getHeight(),
                            ResJusTheme.RADIUS_SM, ResJusTheme.RADIUS_SM));

                    g2.setColor(ResJusTheme.DARK_GREEN);
                    g2.setStroke(new BasicStroke(1.8f));
                    int cx = getWidth() / 2;
                    int cy = getHeight() / 2;
                    g2.drawRoundRect(cx - 5, cy - 4, 10, 11, 3, 3);
                    g2.drawLine(cx - 6, cy - 4, cx + 6, cy - 4);
                    g2.drawLine(cx + 2, cy - 8, cx, cy - 4);
                } finally {
                    g2.dispose();
                }
            }
        };
        logoBadge.setOpaque(false);

        JPanel textPanel = new JPanel();
        textPanel.setOpaque(false);
        textPanel.setLayout(new BoxLayout(textPanel, BoxLayout.Y_AXIS));

        JLabel title = new JLabel("ResJus");
        title.setFont(ResJusTheme.fontBold(ResJusTheme.FONT_SIZE_SECTION));
        title.setForeground(ResJusTheme.TEXT_ON_DARK);

        JLabel subtitle = new JLabel("JAS JUS / POS");
        subtitle.setFont(ResJusTheme.fontBold(10));
        subtitle.setForeground(ResJusTheme.TEXT_ON_DARK_MUTED);

        textPanel.add(title);
        textPanel.add(subtitle);

        brandPanel.add(logoBadge, BorderLayout.WEST);
        brandPanel.add(textPanel, BorderLayout.CENTER);
        return brandPanel;
    }

    private JPanel buatFooter() {
        JPanel footer = new JPanel();
        footer.setOpaque(false);
        footer.setLayout(new BoxLayout(footer, BoxLayout.Y_AXIS));
        footer.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, ResJusTheme.SIDEBAR_DIVIDER),
                ResJusTheme.padding(ResJusTheme.SPACE_12, 0, 0, 0)));

        logoutRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        footer.add(logoutRow);
        footer.add(Box.createVerticalStrut(ResJusTheme.SPACE_8));

        JLabel labelFooter = new JLabel("POS DESKTOP / JAS JUS");
        labelFooter.setFont(ResJusTheme.fontBold(10));
        labelFooter.setForeground(ResJusTheme.TEXT_ON_DARK_MUTED);
        labelFooter.setBorder(ResJusTheme.padding(0, ResJusTheme.SPACE_8, 0, 0));
        labelFooter.setAlignmentX(Component.LEFT_ALIGNMENT);
        footer.add(labelFooter);

        return footer;
    }

    public void addNavItem(String key, String label, Runnable onClick) {
        if (key == null || key.isBlank()) {
            throw new IllegalArgumentException("Key navigasi tidak boleh kosong.");
        }
        Objects.requireNonNull(onClick, "Handler navigasi tidak boleh null.");

        if (navButtons.containsKey(key)) {
            NavButton existing = navButtons.get(key);
            existing.setText(label);
            return;
        }

        NavButton button = new NavButton(label);
        button.addActionListener(e -> onClick.run());
        button.setAlignmentX(Component.LEFT_ALIGNMENT);

        navButtons.put(key, button);
        if (navListPanel.getComponentCount() > 0) {
            navListPanel.add(Box.createVerticalStrut(ResJusTheme.SPACE_4));
        }
        navListPanel.add(button);
        navListPanel.revalidate();
        navListPanel.repaint();
    }

    public void clearNavItems() {
        navButtons.clear();
        navListPanel.removeAll();
        activeKey = null;
        navListPanel.revalidate();
        navListPanel.repaint();
    }

    public void setActiveKey(String key) {
        this.activeKey = key;
        for (Map.Entry<String, NavButton> entry : navButtons.entrySet()) {
            entry.getValue().setActive(entry.getKey().equals(key));
        }
    }

    public String getActiveKey() {
        return activeKey;
    }

    public int getNavItemCount() {
        return navButtons.size();
    }

    public void setLogoutAction(Runnable onLogout) {
        for (java.awt.event.ActionListener listener : logoutButton.getActionListeners()) {
            logoutButton.removeActionListener(listener);
        }
        if (onLogout == null) {
            logoutRow.setVisible(false);
        } else {
            logoutButton.addActionListener(e -> onLogout.run());
            logoutRow.setVisible(true);
        }
        revalidate();
        repaint();
    }

    private static final class NavButton extends JButton {

        private boolean active;

        private NavButton(String text) {
            super(text);
            setHorizontalAlignment(SwingConstants.LEFT);
            setFont(ResJusTheme.fontBold(ResJusTheme.FONT_SIZE_BODY));
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setBorder(ResJusTheme.padding(
                    ResJusTheme.SPACE_8,
                    ResJusTheme.SPACE_12,
                    ResJusTheme.SPACE_8,
                    ResJusTheme.SPACE_12));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, ResJusTheme.CONTROL_HEIGHT + 2));

            addFocusListener(new FocusAdapter() {
                @Override
                public void focusGained(FocusEvent e) {
                    repaint();
                }

                @Override
                public void focusLost(FocusEvent e) {
                    repaint();
                }
            });

            perbaruiTampilan();
        }

        private void setActive(boolean active) {
            if (this.active != active) {
                this.active = active;
                perbaruiTampilan();
                repaint();
            }
        }

        private void perbaruiTampilan() {
            setForeground(active ? ResJusTheme.DARK_GREEN : ResJusTheme.TEXT_ON_DARK);
        }

        @Override
        public Dimension getPreferredSize() {
            Dimension base = super.getPreferredSize();
            return new Dimension(
                    Math.max(base.width, 160),
                    Math.max(base.height, ResJusTheme.CONTROL_HEIGHT + 2));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setRenderingHint(
                        RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON);

                Color fill = null;
                if (active) {
                    fill = ResJusTheme.ACCENT_YELLOW;
                } else if (getModel().isPressed() || getModel().isRollover()) {
                    fill = ResJusTheme.SECONDARY_GREEN;
                }

                RoundRectangle2D shape = new RoundRectangle2D.Double(
                        1,
                        1,
                        Math.max(0, getWidth() - 2),
                        Math.max(0, getHeight() - 2),
                        ResJusTheme.RADIUS_SM,
                        ResJusTheme.RADIUS_SM);

                if (fill != null) {
                    g2.setColor(fill);
                    g2.fill(shape);
                }

                if (isFocusOwner()) {
                    g2.setColor(active ? ResJusTheme.TEXT_ON_DARK : ResJusTheme.ACCENT_YELLOW);
                    g2.setStroke(new BasicStroke(ResJusTheme.FOCUS_BORDER_WIDTH));
                    g2.draw(shape);
                }
            } finally {
                g2.dispose();
            }
            super.paintComponent(g);
        }
    }
}
