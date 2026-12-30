package id.pbo.resjus.gui.kasir.ui;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;
import java.awt.Rectangle;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JScrollPane;
import javax.swing.SwingConstants;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.Scrollable;
import javax.swing.JTextArea;

import id.pbo.resjus.gui.component.ActionButton;
import id.pbo.resjus.gui.component.AlertBanner;
import id.pbo.resjus.gui.component.RoundedPanel;
import id.pbo.resjus.gui.component.StyledTextField;
import id.pbo.resjus.gui.theme.ResJusTheme;

/**
 * Panel Informasi Tipe Pesanan dan Ringkasan Pembayaran (perhitungan sisi UI).
 */
public class PanelRingkasanUI extends RoundedPanel {

    public static final String TIPE_DINE_IN = "Dine In";
    public static final String TIPE_TAKEAWAY = "Takeaway";

    private final Runnable onBayarTunai;
    private final Runnable onPreviewStruk;

    private JRadioButton rbDineIn;
    private JRadioButton rbTakeaway;
    private StyledTextField txtNomorMeja;
    private StyledTextField txtDiskon;
    private AlertBanner bannerValidasi;

    private JLabel labelNilaiSubtotal;
    private JLabel labelJudulDiskon;
    private JLabel labelNilaiDiskon;
    private JLabel labelNilaiPajak;
    private JLabel labelNilaiServiceCharge;
    private JLabel labelNilaiTotal;

    private ActionButton btnPreviewStruk;
    private ActionButton btnBayarTunai;

    private BigDecimal subtotalSaatIni;
    private int diskonPersenSaatIni;
    private BigDecimal nominalDiskonSaatIni;
    private BigDecimal totalSaatIni;
    private boolean diskonValid;

    public PanelRingkasanUI(Runnable onBayarTunai, Runnable onPreviewStruk) {
        super(
                ResJusTheme.SURFACE_WHITE,
                ResJusTheme.BORDER_SUBTLE,
                ResJusTheme.RADIUS_MD,
                ResJusTheme.SPACE_16);
        this.onBayarTunai = Objects.requireNonNull(onBayarTunai, "Handler bayar tidak boleh null.");
        this.onPreviewStruk = Objects.requireNonNull(onPreviewStruk, "Handler preview struk tidak boleh null.");

        this.subtotalSaatIni = BigDecimal.ZERO;
        this.diskonPersenSaatIni = 0;
        this.nominalDiskonSaatIni = BigDecimal.ZERO;
        this.totalSaatIni = BigDecimal.ZERO;
        this.diskonValid = true;

        setLayout(new BorderLayout(0, ResJusTheme.SPACE_12));
        setPreferredSize(new Dimension(370, 0));
        setMinimumSize(new Dimension(330, 0));

        buatKomponen();
        pasangEvent();
        perbaruiStatusInputMeja();
        hitungUlangRingkasan();
    }

    private void buatKomponen() {
        JPanel header = new JPanel();
        header.setOpaque(false);
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));

        JLabel judul = new JLabel("Ringkasan Pembayaran");
        judul.setFont(ResJusTheme.fontBold(ResJusTheme.FONT_SIZE_SECTION));
        judul.setForeground(ResJusTheme.TEXT_PRIMARY);
        judul.setAlignmentX(LEFT_ALIGNMENT);

        JLabel subjudul = new JLabel("Atur tipe pesanan dan simulasi potongan diskon.");
        subjudul.setFont(ResJusTheme.fontRegular(ResJusTheme.FONT_SIZE_SM));
        subjudul.setForeground(ResJusTheme.TEXT_SECONDARY);
        subjudul.setAlignmentX(LEFT_ALIGNMENT);

        header.add(judul);
        header.add(Box.createVerticalStrut(ResJusTheme.SPACE_4));
        header.add(subjudul);

        bannerValidasi = new AlertBanner();
        bannerValidasi.setName("bannerValidasiRingkasan");
        bannerValidasi.setVisible(false);

        JPanel panelAtas = new JPanel();
        panelAtas.setOpaque(false);
        panelAtas.setLayout(new BoxLayout(panelAtas, BoxLayout.Y_AXIS));
        header.setAlignmentX(LEFT_ALIGNMENT);
        bannerValidasi.setAlignmentX(LEFT_ALIGNMENT);
        panelAtas.add(header);
        panelAtas.add(Box.createVerticalStrut(ResJusTheme.SPACE_8));
        panelAtas.add(bannerValidasi);

        JPanel isi = new PanelIsiScrollable();
        isi.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.weightx = 1.0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.anchor = GridBagConstraints.WEST;

        int row = 0;

        // Tipe Pesanan (Dine In / Takeaway)
        gbc.gridy = row++;
        gbc.insets = new Insets(0, 0, ResJusTheme.SPACE_4, 0);
        isi.add(buatLabelSection("Tipe pesanan"), gbc);

        rbDineIn = buatRadioButton(TIPE_DINE_IN, true);
        rbDineIn.setName("rbDineIn");
        rbTakeaway = buatRadioButton(TIPE_TAKEAWAY, false);
        rbTakeaway.setName("rbTakeaway");

        ButtonGroup groupTipe = new ButtonGroup();
        groupTipe.add(rbDineIn);
        groupTipe.add(rbTakeaway);

        JPanel panelTipe = new JPanel(new FlowLayout(FlowLayout.LEFT, ResJusTheme.SPACE_16, 0));
        panelTipe.setOpaque(false);
        panelTipe.add(rbDineIn);
        panelTipe.add(rbTakeaway);

        gbc.gridy = row++;
        gbc.insets = new Insets(0, 0, ResJusTheme.SPACE_12, 0);
        isi.add(panelTipe, gbc);

        // Input Nomor Meja + Diskon (%)
        JPanel panelInputDuaKolom = new JPanel(new GridLayout(1, 2, ResJusTheme.SPACE_12, 0));
        panelInputDuaKolom.setOpaque(false);

        txtNomorMeja = new StyledTextField(8, "Contoh: 12 (opsional)");
        txtNomorMeja.setName("txtNomorMeja");

        txtDiskon = new StyledTextField(6, "0");
        txtDiskon.setName("txtDiskonPersen");
        txtDiskon.setText("0");

        panelInputDuaKolom.add(buatBlokField("Nomor meja (opsional)", txtNomorMeja));
        panelInputDuaKolom.add(buatBlokField("Diskon (%)", txtDiskon));

        gbc.gridy = row++;
        gbc.insets = new Insets(0, 0, ResJusTheme.SPACE_12, 0);
        isi.add(panelInputDuaKolom, gbc);

        // Pemisah
        gbc.gridy = row++;
        gbc.insets = new Insets(0, 0, ResJusTheme.SPACE_12, 0);
        isi.add(buatGarisPemisah(), gbc);

        // Rincian perhitungan
        labelNilaiSubtotal = buatLabelNilai("Rp0");
        labelNilaiSubtotal.setName("labelNilaiSubtotal");

        labelJudulDiskon = buatLabelRincian("Diskon (0%)");
        labelNilaiDiskon = buatLabelNilai("Rp0");
        labelNilaiDiskon.setName("labelNilaiDiskon");

        labelNilaiPajak = buatLabelNilai("Rp0");
        labelNilaiPajak.setName("labelNilaiPajak");

        labelNilaiServiceCharge = buatLabelNilai("Rp0");
        labelNilaiServiceCharge.setName("labelNilaiServiceCharge");

        gbc.insets = new Insets(0, 0, ResJusTheme.SPACE_8, 0);
        gbc.gridy = row++;
        isi.add(buatBarisNominal(buatLabelRincian("Subtotal"), labelNilaiSubtotal), gbc);

        gbc.gridy = row++;
        isi.add(buatBarisNominal(labelJudulDiskon, labelNilaiDiskon), gbc);

        gbc.gridy = row++;
        isi.add(buatBarisNominal(buatLabelRincian("Pajak"), labelNilaiPajak), gbc);

        gbc.gridy = row++;
        isi.add(buatBarisNominal(buatLabelRincian("Service charge"), labelNilaiServiceCharge), gbc);

        JTextArea catatanTarif = new JTextArea(
                "Tarif pajak dan service charge bernilai Rp0. " +
                        "Penerapan tarif mengikuti kebijakan yang disepakati tim.");

        catatanTarif.setFont(
                ResJusTheme.fontRegular(ResJusTheme.FONT_SIZE_SM));
        catatanTarif.setForeground(ResJusTheme.TEXT_SECONDARY);
        catatanTarif.setOpaque(false);
        catatanTarif.setEditable(false);
        catatanTarif.setFocusable(false);
        catatanTarif.setLineWrap(true);
        catatanTarif.setWrapStyleWord(true);
        catatanTarif.setBorder(null);
        catatanTarif.setMargin(new Insets(0, 0, 0, 0));
        catatanTarif.setRows(2);
        gbc.gridy = row++;
        gbc.insets = new Insets(ResJusTheme.SPACE_4, 0, ResJusTheme.SPACE_12, 0);
        isi.add(catatanTarif, gbc);

        // Kotak Total Pembayaran
        RoundedPanel kartuTotal = RoundedPanel.createSoftGreenCard(
                new BorderLayout(0, ResJusTheme.SPACE_4));
        JLabel labelTotalJudul = new JLabel("TOTAL PEMBAYARAN");
        labelTotalJudul.setFont(ResJusTheme.fontBold(ResJusTheme.FONT_SIZE_SM));
        labelTotalJudul.setForeground(ResJusTheme.PRIMARY_GREEN);

        labelNilaiTotal = new JLabel("Rp0", SwingConstants.RIGHT);
        labelNilaiTotal.setName("labelNilaiTotal");
        labelNilaiTotal.setFont(ResJusTheme.fontBold(ResJusTheme.FONT_SIZE_SECTION + 4));
        labelNilaiTotal.setForeground(ResJusTheme.DARK_GREEN);

        labelNilaiTotal.setHorizontalAlignment(SwingConstants.RIGHT);

        kartuTotal.add(labelTotalJudul, BorderLayout.NORTH);
        kartuTotal.add(labelNilaiTotal, BorderLayout.CENTER);

        gbc.gridy = row++;
        gbc.insets = new Insets(0, 0, ResJusTheme.SPACE_8, 0);
        isi.add(kartuTotal, gbc);

        gbc.gridy = row;
        gbc.weighty = 1.0;
        gbc.fill = GridBagConstraints.BOTH;
        isi.add(Box.createVerticalGlue(), gbc);

        JScrollPane scrollIsi = new JScrollPane(
                isi,
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);

        scrollIsi.setBorder(null);
        scrollIsi.setOpaque(false);
        scrollIsi.getViewport().setOpaque(false);
        scrollIsi.getViewport().setBackground(ResJusTheme.SURFACE_WHITE);
        scrollIsi.getVerticalScrollBar().setUnitIncrement(16);

        btnPreviewStruk = new ActionButton("Preview Struk", ActionButton.Variant.SECONDARY);
        btnPreviewStruk.setName("btnPreviewStruk");
        btnPreviewStruk.setEnabled(false);

        btnBayarTunai = new ActionButton("Bayar Tunai", ActionButton.Variant.PRIMARY);
        btnBayarTunai.setName("btnBayarTunai");
        btnBayarTunai.setEnabled(false);

        JPanel panelTombol = new JPanel(new GridLayout(1, 2, ResJusTheme.SPACE_8, 0));
        panelTombol.setOpaque(false);
        panelTombol.add(btnPreviewStruk);
        panelTombol.add(btnBayarTunai);

        add(panelAtas, BorderLayout.NORTH);
        add(scrollIsi, BorderLayout.CENTER);
        add(panelTombol, BorderLayout.SOUTH);
    }

    private JRadioButton buatRadioButton(String teks, boolean terpilih) {
        JRadioButton radio = new JRadioButton(teks, terpilih);
        radio.setOpaque(false);
        radio.setFont(ResJusTheme.fontBold(ResJusTheme.FONT_SIZE_BODY));
        radio.setForeground(ResJusTheme.TEXT_PRIMARY);
        radio.setFocusPainted(false);
        return radio;
    }

    private JLabel buatLabelSection(String teks) {
        JLabel label = new JLabel(teks);
        label.setFont(ResJusTheme.fontBold(ResJusTheme.FONT_SIZE_SM));
        label.setForeground(ResJusTheme.TEXT_SECONDARY);
        return label;
    }

    private JPanel buatBlokField(String labelText, StyledTextField field) {
        JPanel panel = new JPanel(new BorderLayout(0, ResJusTheme.SPACE_4));
        panel.setOpaque(false);
        panel.add(buatLabelSection(labelText), BorderLayout.NORTH);
        panel.add(field, BorderLayout.CENTER);
        return panel;
    }

    private JLabel buatLabelRincian(String teks) {
        JLabel label = new JLabel(teks);
        label.setFont(ResJusTheme.fontRegular(ResJusTheme.FONT_SIZE_BODY));
        label.setForeground(ResJusTheme.TEXT_SECONDARY);
        return label;
    }

    private JLabel buatLabelNilai(String teks) {
        JLabel label = new JLabel(teks, SwingConstants.RIGHT);
        label.setFont(ResJusTheme.fontBold(ResJusTheme.FONT_SIZE_BODY));
        label.setForeground(ResJusTheme.TEXT_PRIMARY);
        return label;
    }

    private JPanel buatBarisNominal(JLabel kiri, JLabel kanan) {
        JPanel row = new JPanel(new BorderLayout(ResJusTheme.SPACE_8, 0));
        row.setOpaque(false);
        row.add(kiri, BorderLayout.WEST);
        row.add(kanan, BorderLayout.EAST);
        return row;
    }

    private JPanel buatGarisPemisah() {
        JPanel line = new JPanel();
        line.setOpaque(false);
        line.setPreferredSize(new Dimension(0, 1));
        line.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, ResJusTheme.BORDER_SUBTLE));
        return line;
    }

    private void pasangEvent() {
        rbDineIn.addActionListener(e -> perbaruiStatusInputMeja());
        rbTakeaway.addActionListener(e -> perbaruiStatusInputMeja());

        txtDiskon.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                hitungUlangRingkasan();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                hitungUlangRingkasan();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                hitungUlangRingkasan();
            }
        });

        btnPreviewStruk.addActionListener(e -> onPreviewStruk.run());
        btnBayarTunai.addActionListener(e -> onBayarTunai.run());
    }

    private void perbaruiStatusInputMeja() {
        boolean dineIn = rbDineIn.isSelected();
        txtNomorMeja.setEnabled(dineIn);
        txtNomorMeja.setEditable(dineIn);
        if (dineIn) {
            txtNomorMeja.setPlaceholder("Contoh: 12 (opsional)");
        } else {
            txtNomorMeja.setText("");
            txtNomorMeja.setPlaceholder("Tidak berlaku");
        }
    }

    public void setSubtotal(BigDecimal subtotal) {
        BigDecimal nilaiSubtotal = subtotal == null
                ? BigDecimal.ZERO
                : subtotal;

        if (nilaiSubtotal.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Subtotal tidak boleh negatif.");
        }

        this.subtotalSaatIni = nilaiSubtotal;
        hitungUlangRingkasan();
    }

    public void hitungUlangRingkasan() {
        String teksDiskon = txtDiskon.getText() == null ? "" : txtDiskon.getText().trim();

        if (teksDiskon.isEmpty()) {
            diskonPersenSaatIni = 0;
            diskonValid = true;
            txtDiskon.setInvalid(false);
            sembunyikanValidasi();
        } else {
            try {
                int parsed = Integer.parseInt(teksDiskon);
                if (parsed < 0 || parsed > 100) {
                    tandaiDiskonTidakValid("Diskon harus antara 0% sampai 100%.");
                    return;
                }
                diskonPersenSaatIni = parsed;
                diskonValid = true;
                txtDiskon.setInvalid(false);
                sembunyikanValidasi();
            } catch (NumberFormatException ex) {
                tandaiDiskonTidakValid("Diskon harus berupa bilangan bulat 0 - 100.");
                return;
            }
        }

        nominalDiskonSaatIni = subtotalSaatIni
                .multiply(BigDecimal.valueOf(diskonPersenSaatIni))
                .divide(BigDecimal.valueOf(100), 0, RoundingMode.HALF_UP);

        totalSaatIni = subtotalSaatIni.subtract(nominalDiskonSaatIni);
        if (totalSaatIni.compareTo(BigDecimal.ZERO) < 0) {
            totalSaatIni = BigDecimal.ZERO;
        }

        labelNilaiSubtotal.setText(KasirMockData.formatRupiah(subtotalSaatIni));
        labelJudulDiskon.setText("Diskon (" + diskonPersenSaatIni + "%)");
        labelNilaiDiskon.setText(
                nominalDiskonSaatIni.compareTo(BigDecimal.ZERO) > 0
                        ? "-" + KasirMockData.formatRupiah(nominalDiskonSaatIni)
                        : KasirMockData.formatRupiah(BigDecimal.ZERO));
        labelNilaiPajak.setText(KasirMockData.formatRupiah(BigDecimal.ZERO));
        labelNilaiServiceCharge.setText(KasirMockData.formatRupiah(BigDecimal.ZERO));
        labelNilaiTotal.setText(KasirMockData.formatRupiah(totalSaatIni));

        perbaruiStatusTombol();
    }

    private void tandaiDiskonTidakValid(String pesan) {
        diskonValid = false;
        txtDiskon.setInvalid(true);
        bannerValidasi.setAlert(pesan, AlertBanner.Type.ERROR);
        bannerValidasi.setVisible(true);
        perbaruiStatusTombol();
        revalidate();
        repaint();
    }

    private void sembunyikanValidasi() {
        if (bannerValidasi.isVisible()) {
            bannerValidasi.setVisible(false);
            revalidate();
            repaint();
        }
    }

    private void perbaruiStatusTombol() {
        boolean adaItem = subtotalSaatIni.compareTo(BigDecimal.ZERO) > 0;
        boolean bisaAksi = adaItem && diskonValid;
        btnPreviewStruk.setEnabled(bisaAksi);
        btnBayarTunai.setEnabled(bisaAksi);
    }

    public String getTipePesananTerpilih() {
        return rbDineIn.isSelected() ? TIPE_DINE_IN : TIPE_TAKEAWAY;
    }

    public String getNomorMeja() {
        if (!rbDineIn.isSelected()) {
            return "";
        }
        return txtNomorMeja.getText() == null ? "" : txtNomorMeja.getText().trim();
    }

    public BigDecimal getSubtotalSaatIni() {
        return subtotalSaatIni;
    }

    public int getDiskonPersenSaatIni() {
        return diskonPersenSaatIni;
    }

    public BigDecimal getNominalDiskonSaatIni() {
        return nominalDiskonSaatIni;
    }

    public BigDecimal getTotalSaatIni() {
        return totalSaatIni;
    }

    public boolean isDiskonValid() {
        return diskonValid;
    }

    public JRadioButton getRbDineIn() {
        return rbDineIn;
    }

    public JRadioButton getRbTakeaway() {
        return rbTakeaway;
    }

    public StyledTextField getTxtNomorMeja() {
        return txtNomorMeja;
    }

    public StyledTextField getTxtDiskon() {
        return txtDiskon;
    }

    public ActionButton getBtnPreviewStruk() {
        return btnPreviewStruk;
    }

    public ActionButton getBtnBayarTunai() {
        return btnBayarTunai;
    }

    private static final class PanelIsiScrollable
            extends JPanel implements Scrollable {

        private PanelIsiScrollable() {
            super(new GridBagLayout());
        }

        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }

        @Override
        public int getScrollableUnitIncrement(
                Rectangle visibleRect,
                int orientation,
                int direction) {
            return 16;
        }

        @Override
        public int getScrollableBlockIncrement(
                Rectangle visibleRect,
                int orientation,
                int direction) {
            if (orientation == SwingConstants.VERTICAL) {
                return Math.max(16, visibleRect.height - 16);
            }

            return Math.max(16, visibleRect.width - 16);
        }

        @Override
        public boolean getScrollableTracksViewportWidth() {
            return true;
        }

        @Override
        public boolean getScrollableTracksViewportHeight() {
            return false;
        }
    }
}
