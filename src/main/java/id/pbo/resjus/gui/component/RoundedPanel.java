package id.pbo.resjus.gui.component;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LayoutManager;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;

import javax.swing.JPanel;

import id.pbo.resjus.gui.theme.ResJusTheme;

/**
 * Panel kartu reusable dengan latar belakang lembut, border tipis, dan sudut membulat.
 */
public class RoundedPanel extends JPanel {

    private Color cardBackground;
    private Color borderColor;
    private int cornerRadius;
    private int borderThickness;

    public RoundedPanel() {
        this(
                ResJusTheme.SURFACE_WHITE,
                ResJusTheme.BORDER_SUBTLE,
                ResJusTheme.RADIUS_MD,
                ResJusTheme.SPACE_16);
    }

    public RoundedPanel(LayoutManager layout) {
        this();
        setLayout(layout);
    }

    public RoundedPanel(
            Color cardBackground,
            Color borderColor,
            int cornerRadius,
            int padding) {
        this.cardBackground = cardBackground != null ? cardBackground : ResJusTheme.SURFACE_WHITE;
        this.borderColor = borderColor != null ? borderColor : ResJusTheme.BORDER_SUBTLE;
        this.cornerRadius = Math.max(0, cornerRadius);
        this.borderThickness = 1;

        setOpaque(false);
        if (padding > 0) {
            setBorder(ResJusTheme.padding(padding));
        }
    }

    public static RoundedPanel createCard(LayoutManager layout) {
        RoundedPanel panel = new RoundedPanel(
                ResJusTheme.SURFACE_WHITE,
                ResJusTheme.BORDER_SUBTLE,
                ResJusTheme.RADIUS_MD,
                ResJusTheme.SPACE_16);
        if (layout != null) {
            panel.setLayout(layout);
        }
        return panel;
    }

    public static RoundedPanel createSoftGreenCard(LayoutManager layout) {
        RoundedPanel panel = new RoundedPanel(
                ResJusTheme.SOFT_GREEN_BG,
                ResJusTheme.SOFT_GREEN_BORDER,
                ResJusTheme.RADIUS_MD,
                ResJusTheme.SPACE_16);
        if (layout != null) {
            panel.setLayout(layout);
        }
        return panel;
    }

    public Color getCardBackground() {
        return cardBackground;
    }

    public void setCardBackground(Color cardBackground) {
        this.cardBackground = cardBackground != null ? cardBackground : ResJusTheme.SURFACE_WHITE;
        repaint();
    }

    public Color getBorderColor() {
        return borderColor;
    }

    public void setBorderColor(Color borderColor) {
        this.borderColor = borderColor;
        repaint();
    }

    public int getCornerRadius() {
        return cornerRadius;
    }

    public void setCornerRadius(int cornerRadius) {
        this.cornerRadius = Math.max(0, cornerRadius);
        repaint();
    }

    public int getBorderThickness() {
        return borderThickness;
    }

    public void setBorderThickness(int borderThickness) {
        this.borderThickness = Math.max(0, borderThickness);
        repaint();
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
            double inset = borderThickness > 0 ? borderThickness / 2.0 : 0.0;
            RoundRectangle2D shape = new RoundRectangle2D.Double(
                    inset,
                    inset,
                    Math.max(0, width - borderThickness),
                    Math.max(0, height - borderThickness),
                    cornerRadius,
                    cornerRadius);

            g2.setColor(cardBackground);
            g2.fill(shape);

            if (borderColor != null && borderThickness > 0) {
                g2.setColor(borderColor);
                g2.setStroke(new BasicStroke(borderThickness));
                g2.draw(shape);
            }
        } finally {
            g2.dispose();
        }
        super.paintComponent(g);
    }
}
