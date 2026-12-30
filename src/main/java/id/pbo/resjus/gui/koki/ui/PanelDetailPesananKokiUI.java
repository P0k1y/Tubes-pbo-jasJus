package id.pbo.resjus.gui.koki.ui;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Dimension;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Objects;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingConstants;

import id.pbo.resjus.gui.component.ActionButton;
import id.pbo.resjus.gui.component.ContentStatePanel;
import id.pbo.resjus.gui.component.RoundedPanel;
import id.pbo.resjus.gui.component.StatusBadge;
import id.pbo.resjus.gui.theme.ResJusTheme;
import id.pbo.resjus.model.DetailPesanan;
import id.pbo.resjus.model.Pesanan;
import id.pbo.resjus.model.StatusPesanan;

/**
 * Panel kanan Koki untuk menampilkan rincian pesanan terpilih dan tombol Tandai Siap.
 */
public class PanelDetailPesananKokiUI extends RoundedPanel {

    private static final String CARD_DETAIL = "DETAIL";
    private static final String CARD_STATE = "STATE";
    private static final DateTimeFormatter FORMAT_WAKTU_PESAN = DateTimeFormatter.ofPattern(
            "d MMM yyyy, HH:mm",
            Locale.forLanguageTag("id-ID"));

    private final Runnable onTandaiSiap;

    private CardLayout centerCardLayout;
    private JPanel centerCardArea;

    private JLabel labelNomorAntrean;
    private StatusBadge badgeStatus;
    private JLabel labelInfoTipeMeja;
    private JLabel labelWaktuPesan;

    private RoundedPanel panelCatatanPesanan;
    private JTextArea txtCatatanPesanan;
    private JPanel panelDaftarItem;

    private ContentStatePanel stateDetail;

    private ActionButton btnTandaiSiap;
    private JLabel labelStatusAksi;

    private Pesanan pesananAktif;
    private boolean operasiBerlangsung;

    public PanelDetailPesananKokiUI(Runnable onTandaiSiap) {
        super(
                ResJusTheme.SURFACE_WHITE,
                ResJusTheme.BORDER_SUBTLE,
                ResJusTheme.RADIUS_MD,
                ResJusTheme.SPACE_24);
        this.onTandaiSiap = Objects.requireNonNull(
                onTandaiSiap,
                "Handler tandai siap tidak boleh null.");

        setLayout(new BorderLayout(0, ResJusTheme.SPACE_16));
        buatKomponen();
        tampilkanKosong();
    }

    private void buatKomponen() {
        JPanel headerPanel = new JPanel();
        headerPanel.setOpaque(false);
        headerPanel.setLayout(new BoxLayout(headerPanel, BoxLayout.Y_AXIS));

        JLabel labelJudul = new JLabel("Pesanan terpilih");
        labelJudul.setName("labelJudulDetailPesanan");
        labelJudul.setFont(ResJusTheme.fontBold(ResJusTheme.FONT_SIZE_SECTION));
        labelJudul.setForeground(ResJusTheme.TEXT_PRIMARY);
        labelJudul.setAlignmentX(LEFT_ALIGNMENT);

        JLabel labelSubjudul = new JLabel("Rincian untuk persiapan dan penyerahan.");
        labelSubjudul.setFont(ResJusTheme.fontRegular(ResJusTheme.FONT_SIZE_SM));
        labelSubjudul.setForeground(ResJusTheme.TEXT_SECONDARY);
        labelSubjudul.setAlignmentX(LEFT_ALIGNMENT);

        headerPanel.add(labelJudul);
        headerPanel.add(Box.createVerticalStrut(ResJusTheme.SPACE_4));
        headerPanel.add(labelSubjudul);

        JPanel detailContainer = new JPanel(new BorderLayout(0, ResJusTheme.SPACE_16));
        detailContainer.setOpaque(false);

        JPanel ringkasanAtas = new JPanel();
        ringkasanAtas.setOpaque(false);
        ringkasanAtas.setLayout(new BoxLayout(ringkasanAtas, BoxLayout.Y_AXIS));

        JPanel barisNomorDanStatus = new JPanel(new BorderLayout(ResJusTheme.SPACE_12, 0));
        barisNomorDanStatus.setOpaque(false);
        barisNomorDanStatus.setAlignmentX(LEFT_ALIGNMENT);

        labelNomorAntrean = new JLabel("000");
        labelNomorAntrean.setName("labelDetailNomorAntrean");
        labelNomorAntrean.setFont(ResJusTheme.fontBold(ResJusTheme.FONT_SIZE_HERO));
        labelNomorAntrean.setForeground(ResJusTheme.TEXT_PRIMARY);

        badgeStatus = new StatusBadge(StatusPesanan.DIPROSES.name());
        badgeStatus.setName("badgeDetailStatus");
        JPanel wrapperBadge = new JPanel(new BorderLayout());
        wrapperBadge.setOpaque(false);
        wrapperBadge.add(badgeStatus, BorderLayout.NORTH);

        barisNomorDanStatus.add(labelNomorAntrean, BorderLayout.CENTER);
        barisNomorDanStatus.add(wrapperBadge, BorderLayout.EAST);

        labelInfoTipeMeja = new JLabel("-");
        labelInfoTipeMeja.setName("labelDetailTipeMeja");
        labelInfoTipeMeja.setFont(ResJusTheme.fontRegular(ResJusTheme.FONT_SIZE_BODY));
        labelInfoTipeMeja.setForeground(ResJusTheme.TEXT_SECONDARY);
        labelInfoTipeMeja.setAlignmentX(LEFT_ALIGNMENT);

        labelWaktuPesan = new JLabel("-");
        labelWaktuPesan.setName("labelWaktuPesanDetail");
        labelWaktuPesan.setFont(ResJusTheme.fontRegular(ResJusTheme.FONT_SIZE_SM));
        labelWaktuPesan.setForeground(ResJusTheme.TEXT_SECONDARY);
        labelWaktuPesan.setAlignmentX(LEFT_ALIGNMENT);

        panelCatatanPesanan = new RoundedPanel(
                ResJusTheme.SOFT_YELLOW_BG,
                ResJusTheme.ACCENT_YELLOW,
                ResJusTheme.RADIUS_SM,
                ResJusTheme.SPACE_12);
        panelCatatanPesanan.setName("panelCatatanPesanan");
        panelCatatanPesanan.setLayout(new BorderLayout(0, ResJusTheme.SPACE_4));
        panelCatatanPesanan.setAlignmentX(LEFT_ALIGNMENT);

        JLabel labelJudulCatatan = new JLabel("Catatan pesanan");
        labelJudulCatatan.setFont(ResJusTheme.fontBold(ResJusTheme.FONT_SIZE_SM));
        labelJudulCatatan.setForeground(ResJusTheme.SOFT_YELLOW_TEXT);

        txtCatatanPesanan = new JTextArea();
        txtCatatanPesanan.setName("txtCatatanPesanan");
        txtCatatanPesanan.setFont(ResJusTheme.fontRegular(ResJusTheme.FONT_SIZE_SM));
        txtCatatanPesanan.setForeground(ResJusTheme.TEXT_PRIMARY);
        txtCatatanPesanan.setEditable(false);
        txtCatatanPesanan.setFocusable(false);
        txtCatatanPesanan.setOpaque(false);
        txtCatatanPesanan.setLineWrap(true);
        txtCatatanPesanan.setWrapStyleWord(true);
        txtCatatanPesanan.setBorder(BorderFactory.createEmptyBorder());

        panelCatatanPesanan.add(labelJudulCatatan, BorderLayout.NORTH);
        panelCatatanPesanan.add(txtCatatanPesanan, BorderLayout.CENTER);
        panelCatatanPesanan.setVisible(false);

        ringkasanAtas.add(barisNomorDanStatus);
        ringkasanAtas.add(Box.createVerticalStrut(ResJusTheme.SPACE_4));
        ringkasanAtas.add(labelInfoTipeMeja);
        ringkasanAtas.add(Box.createVerticalStrut(ResJusTheme.SPACE_4));
        ringkasanAtas.add(labelWaktuPesan);
        ringkasanAtas.add(Box.createVerticalStrut(ResJusTheme.SPACE_12));
        ringkasanAtas.add(panelCatatanPesanan);

        RoundedPanel boxDaftarItem = new RoundedPanel(
                ResJusTheme.SURFACE_WHITE,
                ResJusTheme.BORDER_SUBTLE,
                ResJusTheme.RADIUS_SM,
                0);
        boxDaftarItem.setLayout(new BorderLayout());

        JPanel headerItem = new JPanel(new BorderLayout(ResJusTheme.SPACE_12, 0));
        headerItem.setBackground(ResJusTheme.TABLE_HEADER_BG);
        headerItem.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, ResJusTheme.BORDER_SUBTLE),
                ResJusTheme.padding(
                        ResJusTheme.SPACE_12,
                        ResJusTheme.SPACE_16,
                        ResJusTheme.SPACE_12,
                        ResJusTheme.SPACE_16)));

        JLabel colItem = new JLabel("ITEM DAN CATATAN");
        colItem.setFont(ResJusTheme.fontBold(ResJusTheme.FONT_SIZE_SM));
        colItem.setForeground(ResJusTheme.TEXT_SECONDARY);

        JLabel colJml = new JLabel("JML", SwingConstants.RIGHT);
        colJml.setFont(ResJusTheme.fontBold(ResJusTheme.FONT_SIZE_SM));
        colJml.setForeground(ResJusTheme.TEXT_SECONDARY);

        headerItem.add(colItem, BorderLayout.CENTER);
        headerItem.add(colJml, BorderLayout.EAST);

        panelDaftarItem = new JPanel();
        panelDaftarItem.setOpaque(false);
        panelDaftarItem.setLayout(new BoxLayout(panelDaftarItem, BoxLayout.Y_AXIS));
        panelDaftarItem.setName("panelDaftarItemPesanan");

        JPanel wrapperAtasItem = PanelAntreanKokiUI.wrapScrollableWidth(panelDaftarItem);

        JScrollPane scrollItem = new JScrollPane(wrapperAtasItem);
        scrollItem.setBorder(BorderFactory.createEmptyBorder());
        scrollItem.setOpaque(false);
        scrollItem.getViewport().setOpaque(false);
        scrollItem.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scrollItem.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);
        scrollItem.getVerticalScrollBar().setUnitIncrement(16);
        scrollItem.setPreferredSize(new Dimension(0, 160));

        boxDaftarItem.add(headerItem, BorderLayout.NORTH);
        boxDaftarItem.add(scrollItem, BorderLayout.CENTER);

        detailContainer.add(ringkasanAtas, BorderLayout.NORTH);
        detailContainer.add(boxDaftarItem, BorderLayout.CENTER);

        stateDetail = new ContentStatePanel();
        stateDetail.setName("stateDetailPesanan");

        JPanel wrapperState = new JPanel(new BorderLayout());
        wrapperState.setOpaque(false);
        wrapperState.add(stateDetail, BorderLayout.NORTH);

        centerCardLayout = new CardLayout();
        centerCardArea = new JPanel(centerCardLayout);
        centerCardArea.setOpaque(false);
        centerCardArea.add(detailContainer, CARD_DETAIL);
        centerCardArea.add(wrapperState, CARD_STATE);

        JPanel footerAksi = new JPanel(new BorderLayout(0, ResJusTheme.SPACE_8));
        footerAksi.setOpaque(false);

        btnTandaiSiap = new ActionButton("Tandai siap", ActionButton.Variant.PRIMARY);
        btnTandaiSiap.setName("btnTandaiSiap");
        btnTandaiSiap.addActionListener(e -> onTandaiSiap.run());

        labelStatusAksi = new JLabel(" ");
        labelStatusAksi.setName("labelStatusAksiDetail");
        labelStatusAksi.setFont(ResJusTheme.fontRegular(ResJusTheme.FONT_SIZE_SM));
        labelStatusAksi.setForeground(ResJusTheme.TEXT_SECONDARY);

        footerAksi.add(btnTandaiSiap, BorderLayout.NORTH);
        footerAksi.add(labelStatusAksi, BorderLayout.SOUTH);

        add(headerPanel, BorderLayout.NORTH);
        add(centerCardArea, BorderLayout.CENTER);
        add(footerAksi, BorderLayout.SOUTH);
    }

    public void tampilkanPesanan(Pesanan pesanan) {
        if (pesanan == null) {
            tampilkanKosong();
            return;
        }
        this.pesananAktif = pesanan;

        labelNomorAntrean.setText(PanelAntreanKokiUI.nomorAntreanTampilan(pesanan));
        badgeStatus.setStatus(pesanan.getStatus().name());
        String metadataTipe = pesanan.getTipe().name();
        if (pesanan.getNomorMeja() != null) {
            metadataTipe += " \u00B7 Meja " + pesanan.getNomorMeja();
        }
        labelInfoTipeMeja.setText(metadataTipe);
        labelWaktuPesan.setText(
                "Waktu pesan \u00B7 " + pesanan.getWaktuPesan().format(FORMAT_WAKTU_PESAN));

        if (pesanan.getCatatan() != null) {
            txtCatatanPesanan.setText(pesanan.getCatatan());
            panelCatatanPesanan.setVisible(true);
        } else {
            txtCatatanPesanan.setText("");
            panelCatatanPesanan.setVisible(false);
        }

        panelDaftarItem.removeAll();
        int totalItem = pesanan.getDetail().size();
        for (int i = 0; i < totalItem; i++) {
            DetailPesanan item = pesanan.getDetail().get(i);
            boolean adaGarisBawah = i < totalItem - 1;
            panelDaftarItem.add(buatBarisItem(i, item, adaGarisBawah));
        }

        if (pesanan.getStatus() == StatusPesanan.DIPROSES) {
            btnTandaiSiap.setText("Tandai siap");
            labelStatusAksi.setText("DIPROSES \u2192 SIAP");
        } else {
            btnTandaiSiap.setText("Pesanan sudah siap");
            labelStatusAksi.setText("Menunggu penyerahan oleh Kasir.");
        }
        labelStatusAksi.setForeground(ResJusTheme.TEXT_SECONDARY);
        perbaruiStatusTombol();

        centerCardLayout.show(centerCardArea, CARD_DETAIL);
        revalidate();
        repaint();
    }

    private JPanel buatBarisItem(int index, DetailPesanan item, boolean denganGarisBawah) {
        JPanel row = new JPanel(new BorderLayout(ResJusTheme.SPACE_12, 0));
        row.setOpaque(false);
        row.setBorder(BorderFactory.createCompoundBorder(
                denganGarisBawah
                        ? BorderFactory.createMatteBorder(0, 0, 1, 0, ResJusTheme.TABLE_GRID)
                        : BorderFactory.createEmptyBorder(),
                ResJusTheme.padding(
                        ResJusTheme.SPACE_12,
                        ResJusTheme.SPACE_16,
                        ResJusTheme.SPACE_12,
                        ResJusTheme.SPACE_16)));

        String namaItem = item.getMenu().getNama();
        if (item.getCatatan() != null) {
            namaItem += " \u00B7 " + item.getCatatan();
        }
        JTextArea txtNama = new JTextArea(namaItem);
        txtNama.setName("itemNama_" + index);
        txtNama.setFont(ResJusTheme.fontBold(ResJusTheme.FONT_SIZE_BODY));
        txtNama.setForeground(ResJusTheme.TEXT_PRIMARY);
        txtNama.setEditable(false);
        txtNama.setFocusable(false);
        txtNama.setOpaque(false);
        txtNama.setLineWrap(true);
        txtNama.setWrapStyleWord(true);
        txtNama.setBorder(BorderFactory.createEmptyBorder());

        JLabel labelJumlah = new JLabel(String.valueOf(item.getJumlah()), SwingConstants.RIGHT);
        labelJumlah.setName("itemJumlah_" + index);
        labelJumlah.setFont(ResJusTheme.fontRegular(ResJusTheme.FONT_SIZE_BODY));
        labelJumlah.setForeground(ResJusTheme.TEXT_SECONDARY);
        labelJumlah.setVerticalAlignment(SwingConstants.TOP);

        row.add(txtNama, BorderLayout.CENTER);
        row.add(labelJumlah, BorderLayout.EAST);
        return row;
    }

    public void tampilkanKosong() {
        this.pesananAktif = null;
        stateDetail.showEmpty(
                "Belum ada pesanan terpilih",
                "Rincian muncul saat pesanan dipilih dari antrean.");
        btnTandaiSiap.setText("Tandai siap");
        btnTandaiSiap.setEnabled(false);
        labelStatusAksi.setText(" ");
        labelStatusAksi.setForeground(ResJusTheme.TEXT_SECONDARY);
        centerCardLayout.show(centerCardArea, CARD_STATE);
        revalidate();
        repaint();
    }

    public void tampilkanBelumTersedia() {
        this.pesananAktif = null;
        stateDetail.showEmpty(
                "Rincian belum tersedia",
                "Rincian muncul setelah antrean berhasil dimuat.");
        btnTandaiSiap.setText("Tandai siap");
        btnTandaiSiap.setEnabled(false);
        labelStatusAksi.setText(" ");
        labelStatusAksi.setForeground(ResJusTheme.TEXT_SECONDARY);
        centerCardLayout.show(centerCardArea, CARD_STATE);
        revalidate();
        repaint();
    }

    public void tampilkanMemuat() {
        this.pesananAktif = null;
        stateDetail.showLoading(
                "Memuat rincian...",
                "Tunggu sebentar hingga data antrean selesai dimuat.");
        btnTandaiSiap.setText("Tandai siap");
        btnTandaiSiap.setEnabled(false);
        labelStatusAksi.setText(" ");
        labelStatusAksi.setForeground(ResJusTheme.TEXT_SECONDARY);
        centerCardLayout.show(centerCardArea, CARD_STATE);
        revalidate();
        repaint();
    }

    public Pesanan getPesananAktif() {
        return pesananAktif;
    }

    public void setOperasiBerlangsung(boolean operasiBerlangsung) {
        this.operasiBerlangsung = operasiBerlangsung;
        perbaruiStatusTombol();
    }

    public void tampilkanStatusAksi(String pesan, boolean berhasil) {
        labelStatusAksi.setText(pesan == null || pesan.isBlank() ? " " : pesan);
        labelStatusAksi.setForeground(berhasil
                ? ResJusTheme.PRIMARY_GREEN
                : ResJusTheme.DANGER_RED);
        revalidate();
        repaint();
    }

    private void perbaruiStatusTombol() {
        btnTandaiSiap.setEnabled(!operasiBerlangsung
                && pesananAktif != null
                && pesananAktif.getStatus() == StatusPesanan.DIPROSES);
    }

    public JLabel getLabelNomorAntrean() {
        return labelNomorAntrean;
    }

    public StatusBadge getBadgeStatus() {
        return badgeStatus;
    }

    public JLabel getLabelInfoTipeMeja() {
        return labelInfoTipeMeja;
    }

    public JLabel getLabelWaktuPesan() {
        return labelWaktuPesan;
    }

    public RoundedPanel getPanelCatatanPesanan() {
        return panelCatatanPesanan;
    }

    public JTextArea getTxtCatatanPesanan() {
        return txtCatatanPesanan;
    }

    public JPanel getPanelDaftarItem() {
        return panelDaftarItem;
    }

    public ContentStatePanel getStateDetail() {
        return stateDetail;
    }

    public ActionButton getBtnTandaiSiap() {
        return btnTandaiSiap;
    }

    public JLabel getLabelStatusAksi() {
        return labelStatusAksi;
    }
}
