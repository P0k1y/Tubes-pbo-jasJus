package id.pbo.resjus.gui.component;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.geom.RoundRectangle2D;

import javax.swing.JTextField;

import id.pbo.resjus.gui.theme.ResJusTheme;

/**
 * Input teks ResJus dengan sudut membulat, focus state 2 px, dan invalid state.
 */
public class StyledTextField extends JTextField {

    private String placeholder;
    private boolean invalid;
    private int cornerRadius;

    public StyledTextField() {
        this(0, null);
    }

    public StyledTextField(int columns) {
        this(columns, null);
    }

    public StyledTextField(int columns, String placeholder) {
        super(columns);
        this.placeholder = placeholder;
        this.invalid = false;
        this.cornerRadius = ResJusTheme.RADIUS_SM;

        setOpaque(false);
        setFont(ResJusTheme.fontRegular(ResJusTheme.FONT_SIZE_BODY));
        setForeground(ResJusTheme.TEXT_PRIMARY);
        setCaretColor(ResJusTheme.PRIMARY_GREEN);
        setBorder(ResJusTheme.padding(
                ResJusTheme.SPACE_8,
                ResJusTheme.SPACE_12,
                ResJusTheme.SPACE_8,
                ResJusTheme.SPACE_12));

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
    }

    public String getPlaceholder() {
        return placeholder;
    }

    public void setPlaceholder(String placeholder) {
        this.placeholder = placeholder;
        repaint();
    }

    public boolean isInvalid() {
        return invalid;
    }

    public void setInvalid(boolean invalid) {
        if (this.invalid != invalid) {
            this.invalid = invalid;
            repaint();
        }
    }

    public int getCornerRadius() {
        return cornerRadius;
    }

    public void setCornerRadius(int cornerRadius) {
        this.cornerRadius = Math.max(0, cornerRadius);
        repaint();
    }

    @Override
    public Dimension getPreferredSize() {
        Dimension base = super.getPreferredSize();
        return new Dimension(
                base.width,
                Math.max(base.height, ResJusTheme.CONTROL_HEIGHT));
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(
                    RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);

            Color fillColor = (!isEnabled() || !isEditable())
                    ? ResJusTheme.DISABLED_BG
                    : (invalid ? ResJusTheme.SOFT_RED_BG : ResJusTheme.SURFACE_WHITE);

            RoundRectangle2D backgroundShape = new RoundRectangle2D.Double(
                    1,
                    1,
                    Math.max(0, getWidth() - 2),
                    Math.max(0, getHeight() - 2),
                    cornerRadius,
                    cornerRadius);
            g2.setColor(fillColor);
            g2.fill(backgroundShape);
        } finally {
            g2.dispose();
        }

        super.paintComponent(g);

        if ((getText() == null || getText().isEmpty())
                && placeholder != null
                && !placeholder.isBlank()) {
            Graphics2D gPlaceholder = (Graphics2D) g.create();
            try {
                gPlaceholder.setRenderingHint(
                        RenderingHints.KEY_TEXT_ANTIALIASING,
                        RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                gPlaceholder.setFont(getFont());
                gPlaceholder.setColor(invalid ? ResJusTheme.DANGER_RED : ResJusTheme.TEXT_SECONDARY);
                FontMetrics fm = gPlaceholder.getFontMetrics();
                int x = getInsets().left;
                int y = (getHeight() - fm.getHeight()) / 2 + fm.getAscent();
                gPlaceholder.drawString(placeholder, x, y);
            } finally {
                gPlaceholder.dispose();
            }
        }
    }

    @Override
    protected void paintBorder(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(
                    RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);

            boolean focused = isFocusOwner() && isEnabled() && isEditable();
            int strokeWidth = (focused || invalid) ? ResJusTheme.FOCUS_BORDER_WIDTH : 1;
            Color borderColor = invalid
                    ? ResJusTheme.DANGER_RED
                    : (focused ? ResJusTheme.PRIMARY_GREEN : ResJusTheme.BORDER_SUBTLE);

            double offset = strokeWidth / 2.0;
            RoundRectangle2D borderShape = new RoundRectangle2D.Double(
                    offset,
                    offset,
                    Math.max(0, getWidth() - strokeWidth),
                    Math.max(0, getHeight() - strokeWidth),
                    cornerRadius,
                    cornerRadius);

            g2.setColor(borderColor);
            g2.setStroke(new BasicStroke(strokeWidth));
            g2.draw(borderShape);
        } finally {
            g2.dispose();
        }
    }
}
