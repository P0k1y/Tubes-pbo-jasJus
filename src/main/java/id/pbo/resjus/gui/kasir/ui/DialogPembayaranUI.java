package id.pbo.resjus.gui.kasir.ui;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Window;
import java.math.BigDecimal;
import java.util.Objects;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

import id.pbo.resjus.gui.component.ActionButton;
import id.pbo.resjus.gui.component.AlertBanner;
import id.pbo.resjus.gui.component.RoundedPanel;
import id.pbo.resjus.gui.component.StatusBadge;
import id.pbo.resjus.gui.component.StyledTextField;
import id.pbo.resjus.gui.theme.ResJusTheme;

/**
 * Dialog demonstrasi pembayaran tunai.
 */
public class DialogPembayaranUI extends JDialog {

    private final BigDecimal totalTagihan;

    private StyledTextField txtUangDiterima;
    private JLabel labelKembalian;
    private AlertBanner bannerValidasi;
    private ActionButton btnBatal;
    private ActionButton btnKonfirmasi;

    private boolean dikonfirmasi;
    private BigDecimal uangDiterimaValid;
    private BigDecimal kembalianValid;

    public DialogPembayaranUI(Window owner, BigDecimal totalTagihan) {
        super(owner, "Pembayaran Tunai (Simulasi UI)", ModalityType.APPLICATION_MODAL);
        Objects.requireNonNull(totalTagihan, "Total tagihan tidak boleh null.");

        if (totalTagihan.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Total tagihan tidak boleh negatif.");
        }

        this.totalTagihan = totalTagihan;
        this.dikonfirmasi = false;
        this.uangDiterimaValid = BigDecimal.ZERO;
        this.kembalianValid = BigDecimal.ZERO;

        buatKomponen();
        pasangEvent();
        perbaruiKembalian();

        setMinimumSize(new Dimension(460, 440));
        setSize(new Dimension(480, 460));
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

        JLabel labelJudul = new JLabel("Pembayaran Tunai");
        labelJudul.setFont(ResJusTheme.fontBold(ResJusTheme.FONT_SIZE_SECTION));
        labelJudul.setForeground(ResJusTheme.TEXT_PRIMARY);
        labelJudul.setAlignmentX(LEFT_ALIGNMENT);

        JLabel labelSub = new JLabel("Demonstrasi input pembayaran tunai di lapisan UI.");
        labelSub.setFont(ResJusTheme.fontRegular(ResJusTheme.FONT_SIZE_SM));
        labelSub.setForeground(ResJusTheme.TEXT_SECONDARY);
        labelSub.setAlignmentX(LEFT_ALIGNMENT);

        AlertBanner bannerSimulasi = new AlertBanner(
                "Simulasi UI: proses ini belum terhubung ke backend dan tidak menyimpan transaksi.",
                AlertBanner.Type.WARNING);
        bannerSimulasi.setName("bannerSimulasiPembayaran");
        bannerSimulasi.setAlignmentX(LEFT_ALIGNMENT);

        header.add(labelJudul);
        header.add(Box.createVerticalStrut(ResJusTheme.SPACE_4));
        header.add(labelSub);
        header.add(Box.createVerticalStrut(ResJusTheme.SPACE_12));
        header.add(bannerSimulasi);

        JPanel body = new JPanel();
        body.setOpaque(false);
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));

        // Kartu total tagihan & metode pembayaran
        RoundedPanel kartuTagihan = RoundedPanel.createSoftGreenCard(new BorderLayout(ResJusTheme.SPACE_12, 0));
        kartuTagihan.setAlignmentX(LEFT_ALIGNMENT);

        JPanel kiriTagihan = new JPanel();
        kiriTagihan.setOpaque(false);
        kiriTagihan.setLayout(new BoxLayout(kiriTagihan, BoxLayout.Y_AXIS));

        JLabel lblEyebrowTagihan = new JLabel("TOTAL TAGIHAN");
        lblEyebrowTagihan.setFont(ResJusTheme.fontBold(ResJusTheme.FONT_SIZE_SM));
        lblEyebrowTagihan.setForeground(ResJusTheme.PRIMARY_GREEN);

        JLabel lblNilaiTagihan = new JLabel(KasirMockData.formatRupiah(totalTagihan));
        lblNilaiTagihan.setName("labelTotalTagihanDialog");
        lblNilaiTagihan.setFont(ResJusTheme.fontBold(ResJusTheme.FONT_SIZE_SECTION + 4));
        lblNilaiTagihan.setForeground(ResJusTheme.DARK_GREEN);

        kiriTagihan.add(lblEyebrowTagihan);
        kiriTagihan.add(Box.createVerticalStrut(ResJusTheme.SPACE_4));
        kiriTagihan.add(lblNilaiTagihan);

        StatusBadge badgeMetode = new StatusBadge("TUNAI", StatusBadge.Tone.INFO);
        badgeMetode.setName("badgeMetodePembayaran");
        JPanel kananTagihan = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        kananTagihan.setOpaque(false);
        kananTagihan.add(badgeMetode);

        kartuTagihan.add(kiriTagihan, BorderLayout.WEST);
        kartuTagihan.add(kananTagihan, BorderLayout.EAST);

        // Kartu input uang diterima & kembalian
        RoundedPanel kartuInput = RoundedPanel.createCard(new BorderLayout(0, ResJusTheme.SPACE_12));
        kartuInput.setAlignmentX(LEFT_ALIGNMENT);

        JPanel blokInput = new JPanel();
        blokInput.setOpaque(false);
        blokInput.setLayout(new BoxLayout(blokInput, BoxLayout.Y_AXIS));

        JLabel lblMetode = new JLabel("Metode pembayaran: Tunai");
        lblMetode.setFont(ResJusTheme.fontBold(ResJusTheme.FONT_SIZE_SM));
        lblMetode.setForeground(ResJusTheme.TEXT_SECONDARY);
        lblMetode.setAlignmentX(LEFT_ALIGNMENT);

        JLabel lblUang = new JLabel("Uang diterima (Rp)");
        lblUang.setFont(ResJusTheme.fontBold(ResJusTheme.FONT_SIZE_SM));
        lblUang.setForeground(ResJusTheme.TEXT_PRIMARY);
        lblUang.setAlignmentX(LEFT_ALIGNMENT);

        txtUangDiterima = new StyledTextField(16, "Masukkan nominal tunai, misal 50000");
        txtUangDiterima.setName("txtUangDiterima");
        txtUangDiterima.setAlignmentX(LEFT_ALIGNMENT);

        JPanel panelNominalCepat = new JPanel(new FlowLayout(FlowLayout.LEFT, ResJusTheme.SPACE_8, 0));
        panelNominalCepat.setOpaque(false);
        panelNominalCepat.setAlignmentX(LEFT_ALIGNMENT);

        ActionButton btnUangPas = new ActionButton("Uang Pas", ActionButton.Variant.SECONDARY);
        btnUangPas.setName("btnUangPas");
        btnUangPas.addActionListener(e -> txtUangDiterima.setText(totalTagihan.toPlainString()));

        ActionButton btn50k = new ActionButton("Rp50.000", ActionButton.Variant.SECONDARY);
        btn50k.addActionListener(e -> txtUangDiterima.setText("50000"));

        ActionButton btn100k = new ActionButton("Rp100.000", ActionButton.Variant.SECONDARY);
        btn100k.addActionListener(e -> txtUangDiterima.setText("100000"));

        panelNominalCepat.add(btnUangPas);
        panelNominalCepat.add(btn50k);
        panelNominalCepat.add(btn100k);

        JPanel barisKembalian = new JPanel(new BorderLayout(ResJusTheme.SPACE_8, 0));
        barisKembalian.setOpaque(false);
        barisKembalian.setAlignmentX(LEFT_ALIGNMENT);

        JLabel lblJudulKembalian = new JLabel("Kembalian");
        lblJudulKembalian.setFont(ResJusTheme.fontRegular(ResJusTheme.FONT_SIZE_BODY));
        lblJudulKembalian.setForeground(ResJusTheme.TEXT_SECONDARY);

        labelKembalian = new JLabel("Rp0", SwingConstants.RIGHT);
        labelKembalian.setName("labelKembalianDialog");
        labelKembalian.setFont(ResJusTheme.fontBold(ResJusTheme.FONT_SIZE_SECTION));
        labelKembalian.setForeground(ResJusTheme.PRIMARY_GREEN);

        barisKembalian.add(lblJudulKembalian, BorderLayout.WEST);
        barisKembalian.add(labelKembalian, BorderLayout.EAST);

        bannerValidasi = new AlertBanner();
        bannerValidasi.setName("bannerValidasiPembayaran");
        bannerValidasi.setAlignmentX(LEFT_ALIGNMENT);
        bannerValidasi.setVisible(false);

        blokInput.add(lblMetode);
        blokInput.add(Box.createVerticalStrut(ResJusTheme.SPACE_12));
        blokInput.add(lblUang);
        blokInput.add(Box.createVerticalStrut(ResJusTheme.SPACE_4));
        blokInput.add(txtUangDiterima);
        blokInput.add(Box.createVerticalStrut(ResJusTheme.SPACE_8));
        blokInput.add(panelNominalCepat);
        blokInput.add(Box.createVerticalStrut(ResJusTheme.SPACE_12));
        blokInput.add(barisKembalian);
        blokInput.add(Box.createVerticalStrut(ResJusTheme.SPACE_8));
        blokInput.add(bannerValidasi);

        kartuInput.add(blokInput, BorderLayout.CENTER);

        body.add(kartuTagihan);
        body.add(Box.createVerticalStrut(ResJusTheme.SPACE_12));
        body.add(kartuInput);

        btnBatal = new ActionButton("Batal", ActionButton.Variant.SECONDARY);
        btnBatal.setName("btnBatalBayar");

        btnKonfirmasi = new ActionButton("Konfirmasi", ActionButton.Variant.PRIMARY);
        btnKonfirmasi.setName("btnKonfirmasiBayar");

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, ResJusTheme.SPACE_8, 0));
        footer.setOpaque(false);
        footer.add(btnBatal);
        footer.add(btnKonfirmasi);

        root.add(header, BorderLayout.NORTH);
        root.add(body, BorderLayout.CENTER);
        root.add(footer, BorderLayout.SOUTH);

        setContentPane(root);
        getRootPane().setDefaultButton(btnKonfirmasi);
    }

    private void pasangEvent() {
        txtUangDiterima.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                perbaruiKembalian();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                perbaruiKembalian();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                perbaruiKembalian();
            }
        });

        btnBatal.addActionListener(e -> {
            dikonfirmasi = false;
            dispose();
        });

        btnKonfirmasi.addActionListener(e -> konfirmasiSimulasi());
    }

    private BigDecimal parseNominalUang() {
        String teks = txtUangDiterima.getText() == null ? "" : txtUangDiterima.getText().trim();
        if (teks.isEmpty()) {
            return null;
        }
        String bersih = teks.replace(".", "").replace(",", "").replace("Rp", "").replace("rp", "").trim();
        if (bersih.isEmpty()) {
            return null;
        }
        try {
            BigDecimal nilai = new BigDecimal(bersih);
            if (nilai.compareTo(BigDecimal.ZERO) < 0) {
                return null;
            }
            return nilai;
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private void perbaruiKembalian() {
        String teksMentah = txtUangDiterima.getText() == null ? "" : txtUangDiterima.getText().trim();
        if (teksMentah.isEmpty()) {
            txtUangDiterima.setInvalid(false);
            bannerValidasi.setVisible(false);
            labelKembalian.setForeground(ResJusTheme.TEXT_SECONDARY);
            labelKembalian.setText("Rp0");
            return;
        }

        BigDecimal uang = parseNominalUang();
        if (uang == null) {
            txtUangDiterima.setInvalid(true);
            labelKembalian.setForeground(ResJusTheme.DANGER_RED);
            labelKembalian.setText("-");
            bannerValidasi.setAlert("Nominal uang diterima harus berupa angka positif.", AlertBanner.Type.ERROR);
            bannerValidasi.setVisible(true);
            return;
        }

        BigDecimal selisih = uang.subtract(totalTagihan);
        if (selisih.compareTo(BigDecimal.ZERO) < 0) {
            txtUangDiterima.setInvalid(true);
            labelKembalian.setForeground(ResJusTheme.DANGER_RED);
            labelKembalian.setText("Kurang " + KasirMockData.formatRupiah(selisih.abs()));
            bannerValidasi.setAlert("Uang diterima masih kurang dari total tagihan.", AlertBanner.Type.ERROR);
            bannerValidasi.setVisible(true);
        } else {
            txtUangDiterima.setInvalid(false);
            labelKembalian.setForeground(ResJusTheme.PRIMARY_GREEN);
            labelKembalian.setText(KasirMockData.formatRupiah(selisih));
            bannerValidasi.setVisible(false);
        }
    }

    private void konfirmasiSimulasi() {
        BigDecimal uang = parseNominalUang();
        if (uang == null) {
            txtUangDiterima.setInvalid(true);
            bannerValidasi.setAlert("Masukkan nominal uang diterima yang valid sebelum konfirmasi.",
                    AlertBanner.Type.ERROR);
            bannerValidasi.setVisible(true);
            txtUangDiterima.requestFocusInWindow();
            return;
        }
        if (uang.compareTo(totalTagihan) < 0) {
            txtUangDiterima.setInvalid(true);
            bannerValidasi.setAlert(
                    "Pembayaran ditolak: uang diterima kurang dari total tagihan ("
                            + KasirMockData.formatRupiah(totalTagihan) + ").",
                    AlertBanner.Type.ERROR);
            bannerValidasi.setVisible(true);
            txtUangDiterima.requestFocusInWindow();
            return;
        }

        this.uangDiterimaValid = uang;
        this.kembalianValid = uang.subtract(totalTagihan);
        this.dikonfirmasi = true;
        dispose();
    }

    public boolean isDikonfirmasi() {
        return dikonfirmasi;
    }

    public BigDecimal getUangDiterimaValid() {
        return uangDiterimaValid;
    }

    public BigDecimal getKembalianValid() {
        return kembalianValid;
    }

    public StyledTextField getTxtUangDiterima() {
        return txtUangDiterima;
    }

    public JLabel getLabelKembalian() {
        return labelKembalian;
    }

    public AlertBanner getBannerValidasi() {
        return bannerValidasi;
    }

    public ActionButton getBtnBatal() {
        return btnBatal;
    }

    public ActionButton getBtnKonfirmasi() {
        return btnKonfirmasi;
    }
}
