package id.pbo.resjus.gui.component;

import java.awt.BorderLayout;
import java.awt.Color;

import javax.swing.JLabel;

import id.pbo.resjus.gui.theme.ResJusTheme;

/**
 * Banner notifikasi inline untuk pesan informasi, keberhasilan, peringatan, atau error.
 */
public class AlertBanner extends RoundedPanel {

    public enum Type {
        INFO,
        SUCCESS,
        WARNING,
        ERROR
    }

    private final JLabel labelPesan;
    private Type type;

    public AlertBanner() {
        this("", Type.INFO);
    }

    public AlertBanner(String message, Type type) {
        super(
                ResJusTheme.SOFT_GREEN_BG,
                ResJusTheme.SOFT_GREEN_BORDER,
                ResJusTheme.RADIUS_SM,
                ResJusTheme.SPACE_12);
        setLayout(new BorderLayout(ResJusTheme.SPACE_8, 0));

        this.labelPesan = new JLabel();
        this.labelPesan.setFont(ResJusTheme.fontBold(ResJusTheme.FONT_SIZE_BODY));
        add(this.labelPesan, BorderLayout.CENTER);

        setAlert(message, type);
    }

    public void setAlert(String message, Type type) {
        this.type = type != null ? type : Type.INFO;
        this.labelPesan.setText(message == null ? "" : message);
        terapkanWarna();
        repaint();
    }

    public String getMessage() {
        return labelPesan.getText();
    }

    public Type getType() {
        return type;
    }

    private void terapkanWarna() {
        Color bg;
        Color border;
        Color fg;
        switch (type) {
            case ERROR:
                bg = ResJusTheme.SOFT_RED_BG;
                border = ResJusTheme.SOFT_RED_BORDER;
                fg = ResJusTheme.DANGER_RED;
                break;
            case WARNING:
                bg = ResJusTheme.SOFT_YELLOW_BG;
                border = ResJusTheme.ACCENT_YELLOW;
                fg = ResJusTheme.SOFT_YELLOW_TEXT;
                break;
            case SUCCESS:
            case INFO:
            default:
                bg = ResJusTheme.SOFT_GREEN_BG;
                border = ResJusTheme.SOFT_GREEN_BORDER;
                fg = ResJusTheme.PRIMARY_GREEN;
                break;
        }
        setCardBackground(bg);
        setBorderColor(border);
        labelPesan.setForeground(fg);
    }
}
