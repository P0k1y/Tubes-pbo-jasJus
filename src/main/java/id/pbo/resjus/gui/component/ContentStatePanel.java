package id.pbo.resjus.gui.component;

import java.awt.BorderLayout;
import java.awt.FlowLayout;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;

import id.pbo.resjus.gui.theme.ResJusTheme;

/**
 * Panel reusable untuk menampilkan state konten: kosong (EMPTY), memuat (LOADING), atau gagal (ERROR).
 */
public class ContentStatePanel extends RoundedPanel {

    public enum State {
        EMPTY,
        LOADING,
        ERROR
    }

    private final JLabel labelJudul;
    private final JLabel labelDeskripsi;
    private final ActionButton tombolCobaLagi;
    private final JPanel panelAksi;

    private State state;
    private Runnable onRetry;

    public ContentStatePanel() {
        super(
                ResJusTheme.SURFACE_WHITE,
                ResJusTheme.BORDER_SUBTLE,
                ResJusTheme.RADIUS_MD,
                ResJusTheme.SPACE_16);
        setLayout(new BorderLayout(0, ResJusTheme.SPACE_12));

        JPanel panelTeks = new JPanel();
        panelTeks.setOpaque(false);
        panelTeks.setLayout(new BoxLayout(panelTeks, BoxLayout.Y_AXIS));

        labelJudul = new JLabel();
        labelJudul.setFont(ResJusTheme.fontBold(ResJusTheme.FONT_SIZE_BODY));
        labelJudul.setAlignmentX(LEFT_ALIGNMENT);

        labelDeskripsi = new JLabel();
        labelDeskripsi.setFont(ResJusTheme.fontRegular(ResJusTheme.FONT_SIZE_SM));
        labelDeskripsi.setForeground(ResJusTheme.TEXT_SECONDARY);
        labelDeskripsi.setAlignmentX(LEFT_ALIGNMENT);

        panelTeks.add(labelJudul);
        panelTeks.add(Box.createVerticalStrut(ResJusTheme.SPACE_4));
        panelTeks.add(labelDeskripsi);

        tombolCobaLagi = new ActionButton("Coba lagi", ActionButton.Variant.PRIMARY);
        tombolCobaLagi.addActionListener(e -> {
            if (onRetry != null) {
                onRetry.run();
            }
        });

        panelAksi = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        panelAksi.setOpaque(false);
        panelAksi.add(tombolCobaLagi);

        add(panelTeks, BorderLayout.CENTER);
        add(panelAksi, BorderLayout.SOUTH);

        showEmpty("Belum ada data", "Data muncul setelah proses selesai.");
    }

    public void showEmpty(String title, String description) {
        this.state = State.EMPTY;
        this.onRetry = null;
        setCardBackground(ResJusTheme.SURFACE_WHITE);
        setBorderColor(ResJusTheme.BORDER_SUBTLE);
        labelJudul.setForeground(ResJusTheme.TEXT_PRIMARY);
        labelJudul.setText(title == null ? "Belum ada data" : title);
        labelDeskripsi.setText(description == null ? "" : description);
        panelAksi.setVisible(false);
        revalidate();
        repaint();
    }

    public void showLoading(String title, String description) {
        this.state = State.LOADING;
        this.onRetry = null;
        setCardBackground(ResJusTheme.SURFACE_WHITE);
        setBorderColor(ResJusTheme.BORDER_SUBTLE);
        labelJudul.setForeground(ResJusTheme.TEXT_PRIMARY);
        labelJudul.setText(title == null ? "Sedang memuat..." : title);
        labelDeskripsi.setText(description == null ? "Tunggu sebentar." : description);
        panelAksi.setVisible(false);
        revalidate();
        repaint();
    }

    public void showError(String title, String description, Runnable onRetry) {
        this.state = State.ERROR;
        this.onRetry = onRetry;
        setCardBackground(ResJusTheme.SOFT_RED_BG);
        setBorderColor(ResJusTheme.SOFT_RED_BORDER);
        labelJudul.setForeground(ResJusTheme.DANGER_RED);
        labelJudul.setText(title == null ? "Data tidak dapat dimuat" : title);
        labelDeskripsi.setText(description == null ? "Coba lagi." : description);
        panelAksi.setVisible(onRetry != null);
        revalidate();
        repaint();
    }

    public State getState() {
        return state;
    }

    public String getTitleText() {
        return labelJudul.getText();
    }

    public String getDescriptionText() {
        return labelDeskripsi.getText();
    }
}
