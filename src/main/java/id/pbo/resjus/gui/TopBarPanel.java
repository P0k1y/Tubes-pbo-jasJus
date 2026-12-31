package id.pbo.resjus.gui;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSeparator;
import javax.swing.SwingConstants;

import id.pbo.resjus.gui.theme.ResJusTheme;

/**
 * Top bar putih yang menampilkan breadcrumb ruang kerja, tanggal aktif, dan identitas pengguna.
 */
public class TopBarPanel extends JPanel {

    private static final DateTimeFormatter FORMAT_TANGGAL = DateTimeFormatter.ofPattern(
            "d MMMM yyyy",
            Locale.forLanguageTag("id-ID"));

    private final JLabel labelBreadcrumb;
    private final JLabel labelTanggal;
    private final JLabel labelPengguna;

    public TopBarPanel() {
        setLayout(new BorderLayout(ResJusTheme.SPACE_16, 0));
        setBackground(ResJusTheme.SURFACE_WHITE);
        setPreferredSize(new Dimension(0, ResJusTheme.TOPBAR_HEIGHT));
        setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, ResJusTheme.BORDER_SUBTLE),
                ResJusTheme.padding(
                        ResJusTheme.SPACE_12,
                        ResJusTheme.SPACE_24,
                        ResJusTheme.SPACE_12,
                        ResJusTheme.SPACE_24)));

        labelBreadcrumb = new JLabel("Ruang kerja");
        labelBreadcrumb.setFont(ResJusTheme.fontBold(ResJusTheme.FONT_SIZE_BODY));
        labelBreadcrumb.setForeground(ResJusTheme.TEXT_PRIMARY);
        add(labelBreadcrumb, BorderLayout.WEST);

        JPanel panelKanan = new JPanel(new FlowLayout(FlowLayout.RIGHT, ResJusTheme.SPACE_12, 0));
        panelKanan.setOpaque(false);

        labelTanggal = new JLabel(formatTanggalHariIni());
        labelTanggal.setFont(ResJusTheme.fontBold(ResJusTheme.FONT_SIZE_SM));
        labelTanggal.setForeground(ResJusTheme.TEXT_SECONDARY);

        JSeparator separator = new JSeparator(SwingConstants.VERTICAL);
        separator.setPreferredSize(new Dimension(1, 20));
        separator.setForeground(ResJusTheme.BORDER_SUBTLE);

        labelPengguna = new JLabel("Ruang Kerja Desktop");
        labelPengguna.setFont(ResJusTheme.fontBold(ResJusTheme.FONT_SIZE_BODY));
        labelPengguna.setForeground(ResJusTheme.TEXT_PRIMARY);

        panelKanan.add(labelTanggal);
        panelKanan.add(separator);
        panelKanan.add(labelPengguna);

        add(panelKanan, BorderLayout.EAST);
    }

    private static String formatTanggalHariIni() {
        return LocalDate.now()
                .format(FORMAT_TANGGAL)
                .toUpperCase(Locale.forLanguageTag("id-ID"));
    }

    public void setBreadcrumb(String breadcrumb) {
        labelBreadcrumb.setText(breadcrumb == null || breadcrumb.isBlank()
                ? "Ruang kerja"
                : breadcrumb);
    }

    public String getBreadcrumb() {
        return labelBreadcrumb.getText();
    }

    public void setUserDisplay(String userDisplay) {
        labelPengguna.setText(userDisplay == null || userDisplay.isBlank()
                ? "Ruang Kerja Desktop"
                : userDisplay);
    }

    public String getUserDisplay() {
        return labelPengguna.getText();
    }

    public void setDateDisplay(String dateText) {
        labelTanggal.setText(dateText == null || dateText.isBlank()
                ? formatTanggalHariIni()
                : dateText);
    }
}
