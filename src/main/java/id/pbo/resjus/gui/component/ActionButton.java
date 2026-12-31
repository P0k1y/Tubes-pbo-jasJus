package id.pbo.resjus.gui.component;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.geom.RoundRectangle2D;

import javax.swing.JButton;

import id.pbo.resjus.gui.theme.ResJusTheme;

/**
 * Tombol aksi ResJus dengan varian Primary, Secondary, Danger, dan state Disabled.
 */
public class ActionButton extends JButton {

    public enum Variant {
        PRIMARY,
        SECONDARY,
        DANGER
    }

    private Variant variant;
    private int cornerRadius;

    public ActionButton(String text) {
        this(text, Variant.PRIMARY);
    }

    public ActionButton(String text, Variant variant) {
        super(text);
        this.variant = variant != null ? variant : Variant.PRIMARY;
        this.cornerRadius = ResJusTheme.RADIUS_SM;

        setFont(ResJusTheme.fontBold(ResJusTheme.FONT_SIZE_BODY));
        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setOpaque(false);
        setBorder(ResJusTheme.padding(
                ResJusTheme.SPACE_8,
                ResJusTheme.SPACE_16,
                ResJusTheme.SPACE_8,
                ResJusTheme.SPACE_16));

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

        perbaruiTampilanState();
    }

    public Variant getVariant() {
        return variant;
    }

    public void setVariant(Variant variant) {
        this.variant = variant != null ? variant : Variant.PRIMARY;
        perbaruiTampilanState();
        repaint();
    }

    public int getCornerRadius() {
        return cornerRadius;
    }

    public void setCornerRadius(int cornerRadius) {
        this.cornerRadius = Math.max(0, cornerRadius);
        repaint();
    }

    @Override
    public void setEnabled(boolean b) {
        super.setEnabled(b);
        perbaruiTampilanState();
        repaint();
    }

    @Override
    public Dimension getPreferredSize() {
        Dimension base = super.getPreferredSize();
        return new Dimension(
                base.width,
                Math.max(base.height, ResJusTheme.CONTROL_HEIGHT));
    }

    private void perbaruiTampilanState() {
        if (!isEnabled()) {
            setForeground(ResJusTheme.DISABLED_TEXT);
            setCursor(Cursor.getDefaultCursor());
            return;
        }

        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        if (variant == Variant.SECONDARY) {
            setForeground(ResJusTheme.TEXT_PRIMARY);
        } else {
            setForeground(ResJusTheme.TEXT_ON_DARK);
        }
    }

    private Color resolveBackground() {
        if (!isEnabled()) {
            return ResJusTheme.DISABLED_BG;
        }
        boolean pressed = getModel().isPressed();
        boolean hover = getModel().isRollover();

        switch (variant) {
            case SECONDARY:
                if (pressed) {
                    return ResJusTheme.BORDER_SUBTLE;
                }
                return hover ? ResJusTheme.WORKSPACE_BG : ResJusTheme.SURFACE_WHITE;
            case DANGER:
                if (pressed || hover) {
                    return ResJusTheme.DANGER_RED_HOVER;
                }
                return ResJusTheme.DANGER_RED;
            case PRIMARY:
            default:
                if (pressed || hover) {
                    return ResJusTheme.SECONDARY_GREEN;
                }
                return ResJusTheme.PRIMARY_GREEN;
        }
    }

    private Color resolveBorder() {
        if (!isEnabled()) {
            return ResJusTheme.BORDER_SUBTLE;
        }
        if (isFocusOwner()) {
            return variant == Variant.DANGER
                    ? ResJusTheme.DANGER_RED
                    : ResJusTheme.DARK_GREEN;
        }
        if (variant == Variant.SECONDARY) {
            return ResJusTheme.BORDER_SUBTLE;
        }
        return null;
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
            int strokeWidth = isFocusOwner() ? ResJusTheme.FOCUS_BORDER_WIDTH : 1;
            double offset = strokeWidth / 2.0;

            RoundRectangle2D shape = new RoundRectangle2D.Double(
                    offset,
                    offset,
                    Math.max(0, width - strokeWidth),
                    Math.max(0, height - strokeWidth),
                    cornerRadius,
                    cornerRadius);

            g2.setColor(resolveBackground());
            g2.fill(shape);

            Color borderColor = resolveBorder();
            if (borderColor != null) {
                g2.setColor(borderColor);
                g2.setStroke(new BasicStroke(strokeWidth));
                g2.draw(shape);
            }
        } finally {
            g2.dispose();
        }
        super.paintComponent(g);
    }
}
