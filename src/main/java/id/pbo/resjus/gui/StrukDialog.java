package id.pbo.resjus.gui;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Frame;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Window;
import java.awt.print.PrinterException;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Objects;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingConstants;

import id.pbo.resjus.gui.component.ActionButton;
import id.pbo.resjus.gui.component.AlertBanner;
import id.pbo.resjus.gui.component.AppDialog;
import id.pbo.resjus.gui.component.RoundedPanel;
import id.pbo.resjus.gui.component.StatusBadge;
import id.pbo.resjus.gui.theme.ResJusTheme;
import id.pbo.resjus.service.StrukFormatter;

/**
 * Dialog struk pembayaran yang selaras dengan Design System ResJus
 * serta mempertahankan constructor teks dan fitur cetak.
 */
public class StrukDialog extends JDialog {

    private static final DateTimeFormatter FORMAT_WAKTU = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final JTextArea areaStruk;
    private final NumberFormat formatRupiah;

    private JLabel labelAntrean;
    private StatusBadge badgeStatus;
    private AlertBanner bannerStatusCetak;

    /**
     * Constructor lama untuk kompatibilitas pemanggil berbasis teks struk.
     */
    public StrukDialog(Frame parent, String teks) {
        super(parent, "Struk Pembayaran", true);

        Objects.requireNonNull(teks, "Teks struk tidak boleh null");

        this.formatRupiah = buatFormatRupiah();
        this.areaStruk = buatAreaCetak(teks);

        bangunTampilanTeks(teks);
        konfigurasiJendela(parent);
    }

    /**
     * Constructor terstruktur untuk menampilkan seluruh komponen struk dari StrukFormatter.Data.
     */
    public StrukDialog(Window parent, StrukFormatter.Data data) {
        super(parent, "Struk Pembayaran", ModalityType.APPLICATION_MODAL);

        Objects.requireNonNull(data, "Data struk tidak boleh null");

        this.formatRupiah = buatFormatRupiah();
        String teksCetak = new StrukFormatter().format(data);
        this.areaStruk = buatAreaCetak(teksCetak);

        bangunTampilanTerstruktur(data);
        konfigurasiJendela(parent);
    }

    private static NumberFormat buatFormatRupiah() {
        NumberFormat nf = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("id-ID"));
        nf.setMinimumFractionDigits(0);
        nf.setMaximumFractionDigits(2);
        return nf;
    }

    private static JTextArea buatAreaCetak(String teks) {
        JTextArea area = new JTextArea(teks);
        area.setEditable(false);
        area.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        area.setForeground(ResJusTheme.TEXT_PRIMARY);
        area.setBackground(ResJusTheme.SURFACE_WHITE);
        area.setLineWrap(false);
        area.setMargin(new Insets(
                ResJusTheme.SPACE_12,
                ResJusTheme.SPACE_12,
                ResJusTheme.SPACE_12,
                ResJusTheme.SPACE_12));
        area.setCaretPosition(0);
        return area;
    }

    private void konfigurasiJendela(Window parent) {
        setMinimumSize(new Dimension(440, 540));
        setSize(new Dimension(460, 620));
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setLocationRelativeTo(parent);
    }

    private void bangunTampilanTeks(String teks) {
        String antreanTersedia = ekstrakNilaiBaris(teks, "No. Antrean :");
        String statusTersedia = ekstrakNilaiBaris(teks, "Status Bayar   :");

        String subjudul = statusTersedia != null
                ? "Status pembayaran: " + statusTersedia + " \u00B7 struk siap dicetak."
                : "Ringkasan struk pembayaran siap dicetak.";

        JPanel root = buatRootContainer(subjudul);
        JPanel body = new JPanel();
        body.setOpaque(false);
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));

        if (antreanTersedia != null || statusTersedia != null) {
            RoundedPanel kartuAntrean = buatKartuAntrean(antreanTersedia, statusTersedia);
            kartuAntrean.setAlignmentX(LEFT_ALIGNMENT);
            body.add(kartuAntrean);
            body.add(Box.createVerticalStrut(ResJusTheme.SPACE_12));
        }

        RoundedPanel kartuStruk = RoundedPanel.createCard(new BorderLayout());
        kartuStruk.setAlignmentX(LEFT_ALIGNMENT);
        JScrollPane scroll = new JScrollPane(areaStruk);
        scroll.setBorder(null);
        scroll.getViewport().setBackground(ResJusTheme.SURFACE_WHITE);
        kartuStruk.add(scroll, BorderLayout.CENTER);
        body.add(kartuStruk);

        root.add(body, BorderLayout.CENTER);
        root.add(buatFooter(), BorderLayout.SOUTH);
        setContentPane(root);
    }

    private void bangunTampilanTerstruktur(StrukFormatter.Data data) {
        String statusBayar = data.getStatusPembayaran();
        String subjudul = "LUNAS".equalsIgnoreCase(statusBayar)
                ? "Pembayaran berhasil \u00B7 struk siap ditampilkan."
                : "Bukti transaksi pembayaran ResJus.";

        JPanel root = buatRootContainer(subjudul);

        JPanel konten = new JPanel();
        konten.setOpaque(false);
        konten.setLayout(new BoxLayout(konten, BoxLayout.Y_AXIS));

        RoundedPanel kartuAntrean = buatKartuAntrean(data.getNomorAntrean(), statusBayar);
        kartuAntrean.setAlignmentX(LEFT_ALIGNMENT);
        konten.add(kartuAntrean);
        konten.add(Box.createVerticalStrut(ResJusTheme.SPACE_12));

        RoundedPanel kartuDetail = buatKartuDetailTerstruktur(data);
        kartuDetail.setAlignmentX(LEFT_ALIGNMENT);
        konten.add(kartuDetail);

        JScrollPane scrollKonten = new JScrollPane(konten);
        scrollKonten.setBorder(null);
        scrollKonten.setOpaque(false);
        scrollKonten.getViewport().setOpaque(false);
        scrollKonten.getVerticalScrollBar().setUnitIncrement(14);

        root.add(scrollKonten, BorderLayout.CENTER);
        root.add(buatFooter(), BorderLayout.SOUTH);
        setContentPane(root);
    }

    private JPanel buatRootContainer(String subjudul) {
        JPanel root = new JPanel(new BorderLayout(0, ResJusTheme.SPACE_16));
        root.setBackground(ResJusTheme.WORKSPACE_BG);
        root.setBorder(ResJusTheme.padding(ResJusTheme.SPACE_24));

        JPanel header = new JPanel();
        header.setOpaque(false);
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));

        JLabel labelJudul = new JLabel("STRUK PEMBAYARAN");
        labelJudul.setName("labelJudulStruk");
        labelJudul.setFont(ResJusTheme.fontBold(ResJusTheme.FONT_SIZE_SECTION));
        labelJudul.setForeground(ResJusTheme.TEXT_PRIMARY);
        labelJudul.setAlignmentX(LEFT_ALIGNMENT);

        JLabel labelSub = new JLabel(subjudul);
        labelSub.setName("labelSubjudulStruk");
        labelSub.setFont(ResJusTheme.fontRegular(ResJusTheme.FONT_SIZE_SM));
        labelSub.setForeground(ResJusTheme.TEXT_SECONDARY);
        labelSub.setAlignmentX(LEFT_ALIGNMENT);

        bannerStatusCetak = new AlertBanner();
        bannerStatusCetak.setName("bannerStatusCetak");
        bannerStatusCetak.setAlignmentX(LEFT_ALIGNMENT);
        bannerStatusCetak.setVisible(false);

        header.add(labelJudul);
        header.add(Box.createVerticalStrut(ResJusTheme.SPACE_4));
        header.add(labelSub);
        header.add(Box.createVerticalStrut(ResJusTheme.SPACE_8));
        header.add(bannerStatusCetak);

        root.add(header, BorderLayout.NORTH);
        return root;
    }

    private RoundedPanel buatKartuAntrean(String nomorAntrean, String statusPembayaran) {
        RoundedPanel kartu = RoundedPanel.createSoftGreenCard(new BorderLayout(ResJusTheme.SPACE_12, 0));

        JPanel kiri = new JPanel();
        kiri.setOpaque(false);
        kiri.setLayout(new BoxLayout(kiri, BoxLayout.Y_AXIS));

        JLabel eyebrow = new JLabel("NOMOR ANTREAN");
        eyebrow.setFont(ResJusTheme.fontBold(ResJusTheme.FONT_SIZE_SM));
        eyebrow.setForeground(ResJusTheme.PRIMARY_GREEN);

        labelAntrean = new JLabel(nomorAntrean != null && !nomorAntrean.isBlank() ? nomorAntrean : "-");
        labelAntrean.setName("labelAntreanStruk");
        labelAntrean.setFont(ResJusTheme.fontBold(ResJusTheme.FONT_SIZE_HERO));
        labelAntrean.setForeground(ResJusTheme.DARK_GREEN);

        kiri.add(eyebrow);
        kiri.add(Box.createVerticalStrut(ResJusTheme.SPACE_4));
        kiri.add(labelAntrean);

        kartu.add(kiri, BorderLayout.WEST);

        if (statusPembayaran != null && !statusPembayaran.isBlank()) {
            badgeStatus = new StatusBadge(statusPembayaran);
            badgeStatus.setName("badgeStatusStruk");
            JPanel kanan = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
            kanan.setOpaque(false);
            kanan.add(badgeStatus);
            kartu.add(kanan, BorderLayout.EAST);
        }

        return kartu;
    }

    private RoundedPanel buatKartuDetailTerstruktur(StrukFormatter.Data data) {
        RoundedPanel card = RoundedPanel.createCard(new GridBagLayout());

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.weightx = 1.0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.anchor = GridBagConstraints.WEST;

        int row = 0;

        // Meta transaksi
        JLabel brandLine = new JLabel("RESJUS / JAS JUS");
        brandLine.setFont(ResJusTheme.fontBold(ResJusTheme.FONT_SIZE_SM));
        brandLine.setForeground(ResJusTheme.TEXT_PRIMARY);
        gbc.gridy = row++;
        gbc.insets = new Insets(0, 0, ResJusTheme.SPACE_4, 0);
        card.add(brandLine, gbc);

        LocalDateTime waktuUtama = data.getWaktuBayar() != null ? data.getWaktuBayar() : data.getWaktuPesan();
        String kasirText = data.getKasir() != null && data.getKasir().getNama() != null
                ? "Kasir " + data.getKasir().getNama()
                : "-";
        JLabel metaWaktuKasir = new JLabel(waktuUtama.format(FORMAT_WAKTU) + "  \u00B7  " + kasirText);
        metaWaktuKasir.setName("labelMetaWaktuKasir");
        metaWaktuKasir.setFont(ResJusTheme.fontRegular(ResJusTheme.FONT_SIZE_SM));
        metaWaktuKasir.setForeground(ResJusTheme.TEXT_SECONDARY);
        gbc.gridy = row++;
        card.add(metaWaktuKasir, gbc);

        StringBuilder tipeInfo = new StringBuilder(data.getTipePesanan());
        if (data.getNomorMeja() != null && !data.getNomorMeja().isBlank()) {
            tipeInfo.append("  \u00B7  Meja ").append(data.getNomorMeja());
        }
        JLabel metaTipe = new JLabel(tipeInfo.toString());
        metaTipe.setName("labelMetaTipe");
        metaTipe.setFont(ResJusTheme.fontRegular(ResJusTheme.FONT_SIZE_SM));
        metaTipe.setForeground(ResJusTheme.TEXT_SECONDARY);
        gbc.gridy = row++;
        gbc.insets = new Insets(0, 0, ResJusTheme.SPACE_12, 0);
        card.add(metaTipe, gbc);

        // Pemisah item
        gbc.gridy = row++;
        card.add(buatGarisPemisah(), gbc);

        // Daftar item
        for (StrukFormatter.Item item : data.getItems()) {
            JPanel barisItem = buatBarisItem(item);
            gbc.gridy = row++;
            gbc.insets = new Insets(0, 0, ResJusTheme.SPACE_8, 0);
            card.add(barisItem, gbc);
        }

        gbc.gridy = row++;
        gbc.insets = new Insets(ResJusTheme.SPACE_4, 0, ResJusTheme.SPACE_12, 0);
        card.add(buatGarisPemisah(), gbc);

        // Rincian nominal
        gbc.insets = new Insets(0, 0, ResJusTheme.SPACE_4, 0);
        gbc.gridy = row++;
        card.add(buatBarisNominal("Subtotal", formatRupiah(data.getSubtotal()), false), gbc);

        gbc.gridy = row++;
        card.add(buatBarisNominal("Diskon", formatRupiah(data.getDiskon()), false), gbc);

        gbc.gridy = row++;
        card.add(buatBarisNominal("Pajak", formatRupiah(data.getPajak()), false), gbc);

        gbc.gridy = row++;
        card.add(buatBarisNominal("Biaya layanan", formatRupiah(data.getServiceCharge()), false), gbc);

        gbc.gridy = row++;
        gbc.insets = new Insets(ResJusTheme.SPACE_8, 0, ResJusTheme.SPACE_12, 0);
        card.add(buatBarisNominal("TOTAL", formatRupiah(data.getTotal()), true), gbc);

        gbc.gridy = row++;
        gbc.insets = new Insets(0, 0, ResJusTheme.SPACE_12, 0);
        card.add(buatGarisPemisah(), gbc);

        // Metode, referensi, uang diterima & kembalian
        gbc.insets = new Insets(0, 0, ResJusTheme.SPACE_4, 0);
        gbc.gridy = row++;
        card.add(buatBarisNominal("Metode pembayaran", data.getMetodePembayaran(), false), gbc);

        if (data.getKodeReferensi() != null) {
            gbc.gridy = row++;
            card.add(buatBarisNominal("Kode referensi", data.getKodeReferensi(), false), gbc);
        }

        if (data.getUangDiterima() != null) {
            gbc.gridy = row++;
            card.add(buatBarisNominal("Uang diterima", formatRupiah(data.getUangDiterima()), false), gbc);

            gbc.gridy = row++;
            card.add(buatBarisNominal("Kembalian", formatRupiah(data.getKembalian()), false), gbc);
        }

        return card;
    }

    private JPanel buatBarisItem(StrukFormatter.Item item) {
        JPanel panel = new JPanel(new BorderLayout(ResJusTheme.SPACE_8, ResJusTheme.SPACE_4));
        panel.setOpaque(false);

        JPanel kiri = new JPanel();
        kiri.setOpaque(false);
        kiri.setLayout(new BoxLayout(kiri, BoxLayout.Y_AXIS));

        JLabel nama = new JLabel(
                item.getNamaMenu() + "  (" + item.getKodeMenu() + ")");
        nama.setFont(ResJusTheme.fontBold(ResJusTheme.FONT_SIZE_BODY));
        nama.setForeground(ResJusTheme.TEXT_PRIMARY);

        JLabel detail = new JLabel(
                item.getJumlah() + " \u00D7 " + formatRupiah(item.getHargaSatuan()));
        detail.setFont(ResJusTheme.fontRegular(ResJusTheme.FONT_SIZE_SM));
        detail.setForeground(ResJusTheme.TEXT_SECONDARY);

        kiri.add(nama);
        kiri.add(detail);

        if (item.getCatatan() != null && !item.getCatatan().isBlank()) {
            JLabel catatan = new JLabel("Catatan: " + item.getCatatan());
            catatan.setFont(ResJusTheme.fontRegular(ResJusTheme.FONT_SIZE_SM));
            catatan.setForeground(ResJusTheme.TEXT_SECONDARY);
            kiri.add(catatan);
        }

        JLabel subtotal = new JLabel(formatRupiah(item.subtotal()), SwingConstants.RIGHT);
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

    private JPanel buatFooter() {
        JPanel footer = new JPanel(new BorderLayout(0, ResJusTheme.SPACE_12));
        footer.setOpaque(false);

        JLabel terimaKasih = new JLabel("Terima kasih telah berkunjung!", SwingConstants.CENTER);
        terimaKasih.setName("labelTerimaKasihStruk");
        terimaKasih.setFont(ResJusTheme.fontRegular(ResJusTheme.FONT_SIZE_SM));
        terimaKasih.setForeground(ResJusTheme.TEXT_SECONDARY);

        ActionButton btnCetak = new ActionButton("Cetak", ActionButton.Variant.SECONDARY);
        btnCetak.setName("btnCetakStruk");
        btnCetak.addActionListener(e -> cetakStruk());

        ActionButton btnTutup = new ActionButton("Tutup", ActionButton.Variant.PRIMARY);
        btnTutup.setName("btnTutupStruk");
        btnTutup.addActionListener(e -> dispose());

        JPanel panelTombol = new JPanel(new FlowLayout(FlowLayout.RIGHT, ResJusTheme.SPACE_8, 0));
        panelTombol.setOpaque(false);
        panelTombol.add(btnCetak);
        panelTombol.add(btnTutup);

        footer.add(terimaKasih, BorderLayout.NORTH);
        footer.add(panelTombol, BorderLayout.SOUTH);

        getRootPane().setDefaultButton(btnTutup);
        return footer;
    }

    private String formatRupiah(BigDecimal nilai) {
        return formatRupiah.format(nilai == null ? BigDecimal.ZERO : nilai);
    }

    private static String ekstrakNilaiBaris(String teks, String prefix) {
        String[] lines = teks.split("\\R");
        for (String line : lines) {
            if (line.startsWith(prefix)) {
                String value = line.substring(prefix.length()).trim();
                if (!value.isEmpty()) {
                    return value;
                }
            }
        }
        return null;
    }

    /**
     * Mencetak struk menggunakan printer yang tersedia.
     */
    private void cetakStruk() {
        try {
            boolean berhasil = areaStruk.print();

            if (berhasil) {
                bannerStatusCetak.setAlert("Struk berhasil dikirim ke printer.", AlertBanner.Type.SUCCESS);
                bannerStatusCetak.setVisible(true);
            } else {
                bannerStatusCetak.setAlert("Proses pencetakan dibatalkan.", AlertBanner.Type.WARNING);
                bannerStatusCetak.setVisible(true);
            }
            getContentPane().revalidate();
            getContentPane().repaint();
        } catch (PrinterException e) {
            AppDialog.showError(
                    this,
                    "Gagal mencetak struk",
                    "Kesalahan perangkat cetak",
                    "Proses cetak gagal dijalankan.",
                    e.getMessage(),
                    "Kembali ke struk");
        }
    }

    public String getTeksCetak() {
        return areaStruk.getText();
    }
}
