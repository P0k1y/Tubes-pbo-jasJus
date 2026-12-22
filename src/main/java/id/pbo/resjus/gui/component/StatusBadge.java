package id.pbo.resjus.gui.component;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import java.util.Locale;

import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.table.TableCellRenderer;

import id.pbo.resjus.gui.theme.ResJusTheme;

/**
 * Pill badge status dengan teks eksplisit dan warna semantik untuk transaksi/menu.
 */
public class StatusBadge extends JLabel {

    public enum Tone {
        INFO,
        WARNING,
        SUCCESS,
        DANGER,
        NEUTRAL
    }

    private Color badgeBackground;
    private Color badgeBorder;
    private Tone tone;

    public StatusBadge(String text) {
        this(text, resolveTone(text));
    }

    public StatusBadge(String text, Tone tone) {
        super(text == null ? "" : text.trim(), SwingConstants.CENTER);
        this.tone = tone != null ? tone : Tone.NEUTRAL;

        setOpaque(false);
        setFont(ResJusTheme.fontBold(ResJusTheme.FONT_SIZE_SM));
        setBorder(ResJusTheme.padding(
                ResJusTheme.SPACE_4,
                ResJusTheme.SPACE_12,
                ResJusTheme.SPACE_4,
                ResJusTheme.SPACE_12));
        terapkanWarna();
    }

    public static Tone resolveTone(String statusText) {
        if (statusText == null || statusText.isBlank()) {
            return Tone.NEUTRAL;
        }
        String normalized = statusText.trim().toUpperCase(Locale.ROOT);
        switch (normalized) {
            case "DIPROSES":
                return Tone.INFO;
            case "SIAP":
            case "MENUNGGU":
                return Tone.WARNING;
            case "SELESAI":
            case "LUNAS":
            case "TERSEDIA":
                return Tone.SUCCESS;
            case "DIBATALKAN":
            case "GAGAL":
                return Tone.DANGER;
            case "HABIS":
            case "TIDAK TERSEDIA":
            default:
                return Tone.NEUTRAL;
        }
    }

    public void setStatus(String text) {
        setStatus(text, resolveTone(text));
    }

    public void setStatus(String text, Tone tone) {
        setText(text == null ? "" : text.trim());
        this.tone = tone != null ? tone : Tone.NEUTRAL;
        terapkanWarna();
        repaint();
    }

    public Tone getTone() {
        return tone;
    }

    private void terapkanWarna() {
        switch (tone) {
            case INFO:
                badgeBackground = ResJusTheme.SOFT_BLUE_BG;
                badgeBorder = ResJusTheme.SOFT_BLUE_TEXT;
                setForeground(ResJusTheme.SOFT_BLUE_TEXT);
                break;
            case WARNING:
                badgeBackground = ResJusTheme.SOFT_YELLOW_BG;
                badgeBorder = null;
                setForeground(ResJusTheme.SOFT_YELLOW_TEXT);
                break;
            case SUCCESS:
                badgeBackground = ResJusTheme.SOFT_GREEN_BG;
                badgeBorder = null;
                setForeground(ResJusTheme.PRIMARY_GREEN);
                break;
            case DANGER:
                badgeBackground = ResJusTheme.SOFT_RED_BG;
                badgeBorder = null;
                setForeground(ResJusTheme.DANGER_RED);
                break;
            case NEUTRAL:
            default:
                badgeBackground = ResJusTheme.DISABLED_BG;
                badgeBorder = null;
                setForeground(ResJusTheme.TEXT_SECONDARY);
                break;
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(
                    RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);

            int width = getWidth();
            int height = getHeight();
            int radius = Math.max(ResJusTheme.RADIUS_MD, height - 2);
            RoundRectangle2D shape = new RoundRectangle2D.Double(
                    0.5,
                    0.5,
                    Math.max(0, width - 1),
                    Math.max(0, height - 1),
                    radius,
                    radius);

            g2.setColor(badgeBackground);
            g2.fill(shape);

            if (badgeBorder != null && tone == Tone.INFO) {
                g2.setColor(new Color(
                        badgeBorder.getRed(),
                        badgeBorder.getGreen(),
                        badgeBorder.getBlue(),
                        70));
                g2.setStroke(new BasicStroke(1f));
                g2.draw(shape);
            }
        } finally {
            g2.dispose();
        }
        super.paintComponent(g);
    }

    /**
     * Renderer sel JTable yang menampilkan teks status sebagai StatusBadge.
     */
    public static TableCellRenderer createTableCellRenderer() {
        return new BadgeTableCellRenderer();
    }

    private static final class BadgeTableCellRenderer extends JPanel implements TableCellRenderer {

        private final StatusBadge badge;

        private BadgeTableCellRenderer() {
            setLayout(new java.awt.GridBagLayout());
            setOpaque(true);
            this.badge = new StatusBadge("");
            add(this.badge);
        }

        @Override
        public Component getTableCellRendererComponent(
                JTable table,
                Object value,
                boolean isSelected,
                boolean hasFocus,
                int row,
                int column) {
            String teks = value == null ? "" : value.toString();
            badge.setStatus(teks);
            setBackground(isSelected
                    ? table.getSelectionBackground()
                    : table.getBackground());
            return this;
        }
    }
}
