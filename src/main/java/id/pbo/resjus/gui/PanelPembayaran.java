package id.pbo.resjus.gui;

import java.awt.BorderLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.concurrent.ExecutionException;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;

import id.pbo.resjus.gui.component.ActionButton;
import id.pbo.resjus.gui.component.AlertBanner;
import id.pbo.resjus.gui.component.RoundedPanel;
import id.pbo.resjus.gui.component.StyledComboBox;
import id.pbo.resjus.gui.component.StyledTextField;
import id.pbo.resjus.gui.theme.ResJusTheme;
import id.pbo.resjus.model.DetailPesanan;
import id.pbo.resjus.model.Kasir;
import id.pbo.resjus.model.MetodePembayaran;
import id.pbo.resjus.model.Pembayaran;
import id.pbo.resjus.model.PembayaranNonTunai;
import id.pbo.resjus.model.PembayaranTunai;
import id.pbo.resjus.model.Pesanan;
import id.pbo.resjus.model.StatusPesanan;
import id.pbo.resjus.model.TipePesanan;
import id.pbo.resjus.service.PembayaranService;
import id.pbo.resjus.service.StrukFormatter;

public class PanelPembayaran extends JPanel {
    private final PembayaranService service;
    private Kasir kasirAktif;
    private Pesanan pesanan;
    private Runnable onPembayaranBerhasil;
    private final NumberFormat rupiah;

    private JLabel labelSubtotal;
    private JLabel labelAntrean;
    private JLabel labelTotal;
    private StyledComboBox<MetodePembayaran> comboMetode;
    private StyledTextField fieldDiskon;
    private StyledTextField fieldPajak;
    private StyledTextField fieldService;
    private StyledTextField fieldUangDiterima;
    private StyledTextField fieldReferensi;
    private JTextArea areaPesanan;
    private ActionButton btnBayar;
    private AlertBanner banner;

    public PanelPembayaran(PembayaranService service, Pesanan pesanan) {
        this(service, pesanan, null);
    }

    public PanelPembayaran(PembayaranService service, Pesanan pesanan, Kasir kasirAktif) {
        this.service = Objects.requireNonNull(service, "PembayaranService tidak boleh null.");
        this.pesanan = pesanan;
        this.kasirAktif = kasirAktif;
        this.rupiah = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("id-ID"));
        rupiah.setMinimumFractionDigits(0);
        rupiah.setMaximumFractionDigits(2);

        setLayout(new BorderLayout());
        setBackground(ResJusTheme.WORKSPACE_BG);
        buildComponents();
        refreshPesanan();
    }

    public void setKasirAktif(Kasir kasirAktif) {
        this.kasirAktif = kasirAktif;
    }

    public void setOnPembayaranBerhasil(Runnable onPembayaranBerhasil) {
        this.onPembayaranBerhasil = onPembayaranBerhasil;
    }

    public Kasir getKasirAktif() {
        return kasirAktif;
    }

    public void setPesanan(Pesanan pesanan) {
        this.pesanan = pesanan;
        refreshPesanan();
    }

    public Pesanan getPesanan() {
        return pesanan;
    }

    private void buildComponents() {
        JPanel container = new JPanel(new GridBagLayout());
        container.setBackground(ResJusTheme.WORKSPACE_BG);

        RoundedPanel panelPesanan = RoundedPanel.createCard(new BorderLayout(0, ResJusTheme.SPACE_12));
        JPanel pesananHeader = new JPanel();
        pesananHeader.setOpaque(false);
        pesananHeader.setLayout(new BoxLayout(pesananHeader, BoxLayout.Y_AXIS));
        JLabel judulPesanan = new JLabel("Ringkasan pesanan");
        judulPesanan.setFont(ResJusTheme.fontBold(ResJusTheme.FONT_SIZE_SECTION));
        labelAntrean = new JLabel("Status: Menunggu pesanan");
        labelAntrean.setFont(ResJusTheme.fontRegular(ResJusTheme.FONT_SIZE_SM));
        pesananHeader.add(judulPesanan);
        pesananHeader.add(labelAntrean);
        panelPesanan.add(pesananHeader, BorderLayout.NORTH);

        areaPesanan = new JTextArea();
        areaPesanan.setEditable(false);
        areaPesanan.setFont(ResJusTheme.fontRegular(ResJusTheme.FONT_SIZE_BODY));
        JScrollPane scroll = new JScrollPane(areaPesanan);
        scroll.setBorder(null);
        panelPesanan.add(scroll, BorderLayout.CENTER);
        labelSubtotal = new JLabel("Subtotal Rp0");
        labelSubtotal.setFont(ResJusTheme.fontBold(ResJusTheme.FONT_SIZE_SECTION));
        panelPesanan.add(labelSubtotal, BorderLayout.SOUTH);

        RoundedPanel panelBayar = RoundedPanel.createCard(null);
        panelBayar.setLayout(new BoxLayout(panelBayar, BoxLayout.Y_AXIS));
        JLabel judulBayar = new JLabel("Pembayaran");
        judulBayar.setFont(ResJusTheme.fontBold(ResJusTheme.FONT_SIZE_SECTION));
        panelBayar.add(judulBayar);
        panelBayar.add(Box.createVerticalStrut(ResJusTheme.SPACE_12));

        banner = new AlertBanner();
        banner.setVisible(false);
        panelBayar.add(banner);

        comboMetode = new StyledComboBox<>(MetodePembayaran.values());
        fieldDiskon = new StyledTextField(12);
        fieldDiskon.setText("0");
        fieldPajak = new StyledTextField(12);
        fieldPajak.setText("0");
        fieldPajak.setEditable(false);
        fieldService = new StyledTextField(12);
        fieldService.setText("0");
        fieldService.setEditable(false);
        fieldUangDiterima = new StyledTextField(12);
        fieldReferensi = new StyledTextField(12);
        fieldReferensi.setEditable(false);

        panelBayar.add(buatField("Metode", comboMetode));
        panelBayar.add(buatField("Diskon (%)", fieldDiskon));
        panelBayar.add(buatField("Pajak (Rp) — sementara Rp0", fieldPajak));
        panelBayar.add(buatField("Service Charge (Rp) — sementara Rp0", fieldService));
        panelBayar.add(buatField("Uang diterima (Rp)", fieldUangDiterima));
        panelBayar.add(buatField("Kode referensi/bukti", fieldReferensi));

        labelTotal = new JLabel("TOTAL Rp0");
        labelTotal.setFont(ResJusTheme.fontBold(20));
        panelBayar.add(Box.createVerticalStrut(ResJusTheme.SPACE_12));
        panelBayar.add(labelTotal);

        btnBayar = new ActionButton("Konfirmasi pembayaran", ActionButton.Variant.PRIMARY);
        btnBayar.addActionListener(e -> proses());
        btnBayar.setAlignmentX(LEFT_ALIGNMENT);
        panelBayar.add(Box.createVerticalStrut(ResJusTheme.SPACE_12));
        panelBayar.add(btnBayar);

        GridBagConstraints left = new GridBagConstraints();
        left.gridx = 0;
        left.weightx = 0.58;
        left.weighty = 1;
        left.fill = GridBagConstraints.BOTH;
        left.insets = new Insets(0, 0, 0, ResJusTheme.SPACE_16);
        container.add(panelPesanan, left);
        GridBagConstraints right = new GridBagConstraints();
        right.gridx = 1;
        right.weightx = 0.42;
        right.weighty = 1;
        right.fill = GridBagConstraints.BOTH;
        container.add(panelBayar, right);

        comboMetode.addActionListener(e -> aturMetode());
        aturMetode();
        add(container, BorderLayout.CENTER);
    }

    private JPanel buatField(String labelText, javax.swing.JComponent field) {
        JPanel row = new JPanel();
        row.setOpaque(false);
        row.setLayout(new BoxLayout(row, BoxLayout.Y_AXIS));
        row.setAlignmentX(LEFT_ALIGNMENT);
        JLabel label = new JLabel(labelText);
        label.setFont(ResJusTheme.fontBold(ResJusTheme.FONT_SIZE_SM));
        field.setAlignmentX(LEFT_ALIGNMENT);
        row.add(label);
        row.add(Box.createVerticalStrut(ResJusTheme.SPACE_4));
        row.add(field);
        row.add(Box.createVerticalStrut(ResJusTheme.SPACE_8));
        return row;
    }

    private void aturMetode() {
        MetodePembayaran metode = (MetodePembayaran) comboMetode.getSelectedItem();
        boolean tunai = metode == MetodePembayaran.TUNAI;
        fieldUangDiterima.setEditable(tunai);
        fieldReferensi.setEditable(!tunai);
        if (tunai) {
            fieldReferensi.setText("");
        } else {
            fieldUangDiterima.setText("");
        }
    }

    private void refreshPesanan() {
        // Tarif pajak & service charge sementara ditetapkan Rp0 hingga disepakati kelompok.
        fieldPajak.setEditable(false);
        fieldService.setEditable(false);
        fieldPajak.setText("0");
        fieldService.setText("0");

        if (pesanan == null) {
            areaPesanan.setText(
                    "Belum ada pesanan aktif untuk dibayar.\n\n"
                            + "Pesanan dari alur Kasir akan tampil di sini setelah dibuat.");
            areaPesanan.setCaretPosition(0);
            labelSubtotal.setText("Subtotal Rp0");
            labelAntrean.setText("Status: Menunggu pesanan dari Kasir");
            labelTotal.setText("TOTAL Rp0");
            btnBayar.setEnabled(false);
            return;
        }

        StringBuilder teks = new StringBuilder();
        teks.append("Tipe: ").append(pesanan.getTipe()).append('\n');
        if (pesanan.getNomorMeja() != null) {
            teks.append("Meja: ").append(pesanan.getNomorMeja()).append('\n');
        }
        for (DetailPesanan item : pesanan.getDetail()) {
            teks.append(item.getJumlah()).append(" x ")
                    .append(item.getMenu().getNama())
                    .append(" - ")
                    .append(rupiah.format(item.hitungSubtotal())).append('\n');
        }
        areaPesanan.setText(teks.toString());
        areaPesanan.setCaretPosition(0);
        labelSubtotal.setText("Subtotal " + rupiah.format(pesanan.hitungSubtotal()));
        labelAntrean.setText("Status: " + pesanan.getStatus()
                + (pesanan.getNomorAntrean() == null ? "" : " · Antrean " + pesanan.getNomorAntrean()));
        btnBayar.setEnabled(pesanan.getStatus() == StatusPesanan.DRAFT);
        hitungPreview();
    }

    private BigDecimal hitungPreview() {
        if (pesanan == null) {
            labelTotal.setText("TOTAL Rp0");
            return BigDecimal.ZERO;
        }
        try {
            BigDecimal diskonPersen = parse(fieldDiskon.getText());
            BigDecimal pajak = BigDecimal.ZERO;
            BigDecimal service = BigDecimal.ZERO;
            BigDecimal subtotal = pesanan.hitungSubtotal();
            BigDecimal nominalDiskon = subtotal.multiply(diskonPersen)
                    .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
            BigDecimal total = subtotal.subtract(nominalDiskon).add(pajak).add(service);
            labelTotal.setText("TOTAL " + rupiah.format(total));
            return total;
        } catch (RuntimeException e) {
            labelTotal.setText("TOTAL belum valid");
            throw e;
        }
    }

    private void proses() {
        if (pesanan == null) {
            banner.setVisible(true);
            banner.setAlert("Belum ada pesanan aktif untuk dibayar.", AlertBanner.Type.ERROR);
            return;
        }
        if (kasirAktif != null && kasirAktif.getIdPengguna() <= 0) {
            banner.setVisible(true);
            banner.setAlert(
                    "Identitas kasir belum terhubung dengan akun database yang valid.",
                    AlertBanner.Type.ERROR);
            return;
        }

        try {
            BigDecimal totalPreview = hitungPreview();
            BigDecimal diskonPersen = parse(fieldDiskon.getText());
            MetodePembayaran metode = (MetodePembayaran) comboMetode.getSelectedItem();
            Pembayaran objekPembayaran;

            if (metode == MetodePembayaran.TUNAI) {
                BigDecimal uang = parseNullable(fieldUangDiterima.getText());
                objekPembayaran = new PembayaranTunai(uang);
            } else {
                int pilihan = JOptionPane.showConfirmDialog(
                        this,
                        "Pastikan pelanggan telah menyelesaikan pembayaran "
                                + metode.name() + " sebesar " + rupiah.format(totalPreview)
                                + ".\nApakah pembayaran sudah diterima?",
                        "Konfirmasi Pembayaran Non-Tunai",
                        JOptionPane.YES_NO_OPTION,
                        JOptionPane.QUESTION_MESSAGE);
                boolean dikonfirmasi = pilihan == JOptionPane.YES_OPTION;
                objekPembayaran = new PembayaranNonTunai(
                        metode, fieldReferensi.getText(), dikonfirmasi);
            }

            Pesanan targetPesanan = pesanan;
            BigDecimal serviceCharge = targetPesanan.getTipe() == TipePesanan.TAKEAWAY
                    ? BigDecimal.ZERO
                    : BigDecimal.ZERO;

            btnBayar.setEnabled(false);
            SwingWorker<Pembayaran, Void> worker = new SwingWorker<>() {
                @Override
                protected Pembayaran doInBackground() {
                    return service.prosesPembayaran(
                            targetPesanan,
                            objekPembayaran,
                            diskonPersen,
                            BigDecimal.ZERO,
                            serviceCharge);
                }

                @Override
                protected void done() {
                    try {
                        Pembayaran hasil = get();
                        banner.setVisible(false);
                        refreshPesanan();
                        tampilkanStruk(targetPesanan, hasil);
                        if (onPembayaranBerhasil != null) {
                            onPembayaranBerhasil.run();
                        }
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        banner.setVisible(true);
                        banner.setAlert("Pembayaran dibatalkan.", AlertBanner.Type.ERROR);
                        btnBayar.setEnabled(targetPesanan.getStatus() == StatusPesanan.DRAFT);
                    } catch (ExecutionException e) {
                        Throwable cause = e.getCause();
                        String pesan = cause != null && cause.getMessage() != null
                                ? cause.getMessage()
                                : e.getMessage();
                        banner.setVisible(true);
                        banner.setAlert("Pembayaran gagal: " + pesan, AlertBanner.Type.ERROR);
                        btnBayar.setEnabled(targetPesanan.getStatus() == StatusPesanan.DRAFT);
                    }
                }
            };
            worker.execute();
        } catch (RuntimeException e) {
            banner.setVisible(true);
            banner.setAlert("Pembayaran gagal: " + e.getMessage(), AlertBanner.Type.ERROR);
        }
    }

    private void tampilkanStruk(Pesanan targetPesanan, Pembayaran pembayaran) {
        List<StrukFormatter.Item> items = targetPesanan.getDetail().stream()
                .map(detail -> new StrukFormatter.Item(
                        detail.getMenu().getKodeMenu(),
                        detail.getMenu().getNama(),
                        detail.getJumlah(),
                        detail.getHargaSatuan(),
                        detail.getCatatan()))
                .toList();

        StrukFormatter.Data data = new StrukFormatter.Data(
                String.valueOf(targetPesanan.getNomorAntrean()),
                targetPesanan.getWaktuPesan(),
                targetPesanan.getKasir(),
                targetPesanan.getTipe().name(),
                targetPesanan.getNomorMeja(),
                items,
                pembayaran.getSubtotal(),
                pembayaran.getDiskonNominal(),
                pembayaran.getPajak(),
                pembayaran.getServiceCharge(),
                pembayaran.getTotalTagihan(),
                pembayaran.getNamaMetode(),
                pembayaran.getUangDiterima(),
                pembayaran.getKembalian(),
                pembayaran.getKodeReferensi(),
                pembayaran.getWaktuBayar(),
                pembayaran.getStatus().name());

        SwingUtilities.invokeLater(
                () -> new StrukDialog(SwingUtilities.getWindowAncestor(this), data).setVisible(true));
    }

    private static BigDecimal parse(String text) {
        if (text == null || text.trim().isEmpty()) {
            return BigDecimal.ZERO;
        }
        try {
            return new BigDecimal(text.trim().replace(",", "."));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Nilai nominal tidak valid.");
        }
    }

    private static BigDecimal parseNullable(String text) {
        if (text == null || text.trim().isEmpty()) {
            return null;
        }
        return parse(text);
    }
}
