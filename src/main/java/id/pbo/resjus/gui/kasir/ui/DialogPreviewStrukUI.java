package id.pbo.resjus.gui.kasir.ui;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Window;
import java.util.Objects;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingConstants;

import id.pbo.resjus.gui.component.ActionButton;
import id.pbo.resjus.gui.component.AlertBanner;
import id.pbo.resjus.gui.component.RoundedPanel;
import id.pbo.resjus.gui.component.StatusBadge;
import id.pbo.resjus.gui.kasir.ui.KasirMockData.MockCartItem;
import id.pbo.resjus.gui.kasir.ui.KasirMockData.MockReceiptSnapshot;
import id.pbo.resjus.gui.theme.ResJusTheme;

/**
 * Dialog Preview Struk khusus demonstrasi UI.
 */
public class DialogPreviewStrukUI extends JDialog {

    private final MockReceiptSnapshot snapshot;

    private JLabel labelNomorContoh;
    private JLabel labelInfoTipe;
    private JLabel labelTotalStruk;
    private ActionButton btnTutup;

    public DialogPreviewStrukUI(Window owner, MockReceiptSnapshot snapshot) {
        super(owner, "Preview Struk (Simulasi UI)", ModalityType.APPLICATION_MODAL);
        this.snapshot = Objects.requireNonNull(snapshot, "Data preview struk tidak boleh null.");

        buatKomponen();

        setMinimumSize(new Dimension(450, 560));
        setSize(new Dimension(470, 620));
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setLocationRelativeTo(owner);
    }

    private void buatKomponen() {
        JPanel root = new JPanel(new BorderLayout(0, ResJusTheme.SPACE_16));
        root.setBackground(ResJusTheme.WORKSPACE_BG);
        root.setBorder(ResJusTheme.padding(ResJusTheme.SPACE_24));

        JPanel header = new JPanel();
        header.setOpaque(false);
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));

        JLabel labelJudul = new JLabel("PREVIEW STRUK");
        labelJudul.setFont(ResJusTheme.fontBold(ResJusTheme.FONT_SIZE_SECTION));
        labelJudul.setForeground(ResJusTheme.TEXT_PRIMARY);
        labelJudul.setAlignmentX(LEFT_ALIGNMENT);

        JLabel labelSub = new JLabel("Demonstrasi tata letak struk kasir menggunakan data simulasi.");
        labelSub.setFont(ResJusTheme.fontRegular(ResJusTheme.FONT_SIZE_SM));
        labelSub.setForeground(ResJusTheme.TEXT_SECONDARY);
        labelSub.setAlignmentX(LEFT_ALIGNMENT);

        AlertBanner bannerSimulasi = new AlertBanner(
                "DATA SIMULASI UI — Struk ini hanya preview tampilan dan tidak tersimpan ke sistem.",
                AlertBanner.Type.WARNING);
        bannerSimulasi.setName("bannerSimulasiStruk");
        bannerSimulasi.setAlignmentX(LEFT_ALIGNMENT);

        header.add(labelJudul);
        header.add(Box.createVerticalStrut(ResJusTheme.SPACE_4));
        header.add(labelSub);
        header.add(Box.createVerticalStrut(ResJusTheme.SPACE_12));
        header.add(bannerSimulasi);

        JPanel konten = new JPanel();
        konten.setOpaque(false);
        konten.setLayout(new BoxLayout(konten, BoxLayout.Y_AXIS));

        RoundedPanel kartuNomor = RoundedPanel.createSoftGreenCard(new BorderLayout(ResJusTheme.SPACE_12, 0));
        kartuNomor.setAlignmentX(LEFT_ALIGNMENT);

        JPanel kiriNomor = new JPanel();
        kiriNomor.setOpaque(false);
        kiriNomor.setLayout(new BoxLayout(kiriNomor, BoxLayout.Y_AXIS));

        JLabel eyebrowNomor = new JLabel("NOMOR TRANSAKSI CONTOH");
        eyebrowNomor.setFont(ResJusTheme.fontBold(ResJusTheme.FONT_SIZE_SM));
        eyebrowNomor.setForeground(ResJusTheme.PRIMARY_GREEN);

        labelNomorContoh = new JLabel(snapshot.getNomorTransaksiContoh());
        labelNomorContoh.setName("labelNomorTransaksiContoh");
        labelNomorContoh.setFont(ResJusTheme.fontBold(ResJusTheme.FONT_SIZE_SECTION + 4));
        labelNomorContoh.setForeground(ResJusTheme.DARK_GREEN);

        kiriNomor.add(eyebrowNomor);
        kiriNomor.add(Box.createVerticalStrut(ResJusTheme.SPACE_4));
        kiriNomor.add(labelNomorContoh);

        StatusBadge badgeSimulasi = new StatusBadge("SIMULASI", StatusBadge.Tone.INFO);
        JPanel kananNomor = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        kananNomor.setOpaque(false);
        kananNomor.add(badgeSimulasi);

        kartuNomor.add(kiriNomor, BorderLayout.WEST);
        kartuNomor.add(kananNomor, BorderLayout.EAST);

        RoundedPanel kartuDetail = buatKartuDetail();
        kartuDetail.setAlignmentX(LEFT_ALIGNMENT);

        konten.add(kartuNomor);
        konten.add(Box.createVerticalStrut(ResJusTheme.SPACE_12));
        konten.add(kartuDetail);

        JScrollPane scroll = new JScrollPane(konten);
        scroll.setBorder(null);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.getVerticalScrollBar().setUnitIncrement(14);

        JPanel footer = new JPanel(new BorderLayout(0, ResJusTheme.SPACE_12));
        footer.setOpaque(false);

        JLabel labelCatatan = new JLabel(
                "Seluruh rincian di atas adalah simulasi prototype UI.",
                SwingConstants.CENTER);
        labelCatatan.setFont(ResJusTheme.fontRegular(ResJusTheme.FONT_SIZE_SM));
        labelCatatan.setForeground(ResJusTheme.TEXT_SECONDARY);

        btnTutup = new ActionButton("Tutup Preview", ActionButton.Variant.PRIMARY);
        btnTutup.setName("btnTutupPreviewStruk");
        btnTutup.addActionListener(e -> dispose());

        JPanel panelTombol = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        panelTombol.setOpaque(false);
        panelTombol.add(btnTutup);

        footer.add(labelCatatan, BorderLayout.NORTH);
        footer.add(panelTombol, BorderLayout.SOUTH);

        root.add(header, BorderLayout.NORTH);
        root.add(scroll, BorderLayout.CENTER);
        root.add(footer, BorderLayout.SOUTH);

        setContentPane(root);
        getRootPane().setDefaultButton(btnTutup);
    }

    private RoundedPanel buatKartuDetail() {
        RoundedPanel card = RoundedPanel.createCard(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.weightx = 1.0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.anchor = GridBagConstraints.WEST;

        int row = 0;

        JLabel brand = new JLabel("RESJUS / JAS JUS");
        brand.setFont(ResJusTheme.fontBold(ResJusTheme.FONT_SIZE_BODY));
        brand.setForeground(ResJusTheme.TEXT_PRIMARY);
        gbc.gridy = row++;
        gbc.insets = new Insets(0, 0, ResJusTheme.SPACE_4, 0);
        card.add(brand, gbc);

        StringBuilder infoTipe = new StringBuilder("Tipe pesanan: ").append(snapshot.getTipePesanan());
        if (snapshot.getNomorMeja() != null && !snapshot.getNomorMeja().isBlank()) {
            infoTipe.append(" \u00B7 Meja ").append(snapshot.getNomorMeja());
        }
        labelInfoTipe = new JLabel(infoTipe.toString());
        labelInfoTipe.setName("labelInfoTipeStruk");
        labelInfoTipe.setFont(ResJusTheme.fontRegular(ResJusTheme.FONT_SIZE_SM));
        labelInfoTipe.setForeground(ResJusTheme.TEXT_SECONDARY);
        gbc.gridy = row++;
        gbc.insets = new Insets(0, 0, ResJusTheme.SPACE_12, 0);
        card.add(labelInfoTipe, gbc);

        gbc.gridy = row++;
        card.add(buatGarisPemisah(), gbc);

        for (MockCartItem item : snapshot.getItems()) {
            gbc.gridy = row++;
            gbc.insets = new Insets(0, 0, ResJusTheme.SPACE_8, 0);
            card.add(buatBarisItem(item), gbc);
        }

        gbc.gridy = row++;
        gbc.insets = new Insets(ResJusTheme.SPACE_4, 0, ResJusTheme.SPACE_12, 0);
        card.add(buatGarisPemisah(), gbc);

        gbc.insets = new Insets(0, 0, ResJusTheme.SPACE_4, 0);
        gbc.gridy = row++;
        card.add(buatBarisNominal("Subtotal", KasirMockData.formatRupiah(snapshot.getSubtotal()), false), gbc);

        gbc.gridy = row++;
        card.add(buatBarisNominal(
                "Diskon (" + snapshot.getDiskonPersen() + "%)",
                KasirMockData.formatRupiah(snapshot.getNominalDiskon()),
                false), gbc);

        gbc.gridy = row++;
        card.add(buatBarisNominal("Pajak (Simulasi)", KasirMockData.formatRupiah(snapshot.getPajak()), false), gbc);

        gbc.gridy = row++;
        card.add(buatBarisNominal(
                "Service charge (Simulasi)",
                KasirMockData.formatRupiah(snapshot.getServiceCharge()),
                false), gbc);

        gbc.gridy = row++;
        gbc.insets = new Insets(ResJusTheme.SPACE_8, 0, ResJusTheme.SPACE_12, 0);
        JPanel barisTotal = buatBarisNominal("TOTAL", KasirMockData.formatRupiah(snapshot.getTotal()), true);
        card.add(barisTotal, gbc);

        gbc.gridy = row++;
        gbc.insets = new Insets(0, 0, ResJusTheme.SPACE_12, 0);
        card.add(buatGarisPemisah(), gbc);

        gbc.insets = new Insets(0, 0, ResJusTheme.SPACE_4, 0);
        gbc.gridy = row++;
        card.add(buatBarisNominal("Metode pembayaran", snapshot.getMetodePembayaran(), false), gbc);

        if (snapshot.isPembayaranSelesai()) {
            gbc.gridy = row++;
            card.add(buatBarisNominal(
                    "Uang diterima",
                    KasirMockData.formatRupiah(snapshot.getUangDiterima()),
                    false), gbc);

            gbc.gridy = row++;
            card.add(buatBarisNominal(
                    "Kembalian",
                    KasirMockData.formatRupiah(snapshot.getKembalian()),
                    false), gbc);
        } else {
            gbc.gridy = row++;
            card.add(buatBarisNominal("Uang diterima", "Belum dibayar (Preview)", false), gbc);

            gbc.gridy = row++;
            card.add(buatBarisNominal("Kembalian", "-", false), gbc);
        }

        return card;
    }

    private JPanel buatBarisItem(MockCartItem item) {
        JPanel panel = new JPanel(new BorderLayout(ResJusTheme.SPACE_8, ResJusTheme.SPACE_4));
        panel.setOpaque(false);

        JPanel kiri = new JPanel();
        kiri.setOpaque(false);
        kiri.setLayout(new BoxLayout(kiri, BoxLayout.Y_AXIS));

        JLabel nama = new JLabel(item.getMenu().getNama() + " (" + item.getMenu().getKode() + ")");
        nama.setFont(ResJusTheme.fontBold(ResJusTheme.FONT_SIZE_BODY));
        nama.setForeground(ResJusTheme.TEXT_PRIMARY);

        JLabel detail = new JLabel(
                item.getJumlah() + " \u00D7 " + KasirMockData.formatRupiah(item.getMenu().getHarga()));
        detail.setFont(ResJusTheme.fontRegular(ResJusTheme.FONT_SIZE_SM));
        detail.setForeground(ResJusTheme.TEXT_SECONDARY);

        kiri.add(nama);
        kiri.add(detail);

        JLabel subtotal = new JLabel(KasirMockData.formatRupiah(item.getSubtotal()), SwingConstants.RIGHT);
        subtotal.setFont(ResJusTheme.fontBold(ResJusTheme.FONT_SIZE_BODY));
        subtotal.setForeground(ResJusTheme.TEXT_PRIMARY);

        panel.add(kiri, BorderLayout.CENTER);
        panel.add(subtotal, BorderLayout.EAST);
        return panel;
    }

    private JPanel buatBarisNominal(String label, String value, boolean emphasized) {
        JPanel row = new JPanel(new BorderLayout(ResJusTheme.SPACE_8, 0));
        row.setOpaque(false);

        JLabel left = new JLabel(label);
        left.setFont(emphasized
                ? ResJusTheme.fontBold(ResJusTheme.FONT_SIZE_BODY)
                : ResJusTheme.fontRegular(ResJusTheme.FONT_SIZE_BODY));
        left.setForeground(emphasized ? ResJusTheme.TEXT_PRIMARY : ResJusTheme.TEXT_SECONDARY);

        JLabel right = new JLabel(value == null ? "-" : value, SwingConstants.RIGHT);
        right.setFont(emphasized
                ? ResJusTheme.fontBold(ResJusTheme.FONT_SIZE_SECTION)
                : ResJusTheme.fontBold(ResJusTheme.FONT_SIZE_BODY));
        right.setForeground(emphasized ? ResJusTheme.DARK_GREEN : ResJusTheme.TEXT_PRIMARY);

        if (emphasized) {
            labelTotalStruk = right;
            labelTotalStruk.setName("labelTotalPreviewStruk");
        }

        row.add(left, BorderLayout.WEST);
        row.add(right, BorderLayout.EAST);
        return row;
    }

    private JPanel buatGarisPemisah() {
        JPanel line = new JPanel();
        line.setOpaque(false);
        line.setPreferredSize(new Dimension(0, 1));
        line.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, ResJusTheme.BORDER_SUBTLE));
        return line;
    }

    public JLabel getLabelNomorContoh() {
        return labelNomorContoh;
    }

    public JLabel getLabelInfoTipe() {
        return labelInfoTipe;
    }

    public JLabel getLabelTotalStruk() {
        return labelTotalStruk;
    }

    public ActionButton getBtnTutup() {
        return btnTutup;
    }
}
