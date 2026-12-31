package id.pbo.resjus.gui.koki.ui;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Dimension;
import java.awt.GridBagLayout;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.function.Consumer;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;

import id.pbo.resjus.gui.component.ContentStatePanel;
import id.pbo.resjus.gui.component.RoundedPanel;
import id.pbo.resjus.gui.component.StatusBadge;
import id.pbo.resjus.gui.theme.ResJusTheme;
import id.pbo.resjus.model.Pesanan;
import id.pbo.resjus.model.StatusPesanan;

/**
 * Panel kiri Koki untuk menampilkan ringkasan status, header tabel, kartu antrean,
 * state antrean kosong, maupun state gagal memuat data.
 */
public class PanelDaftarAntreanKokiUI extends RoundedPanel {

    private static final String CARD_ANTRIAN = "ANTRIAN";
    private static final String CARD_GAGAL = "GAGAL";
    private static final String CARD_ISI_LIST = "ISI_LIST";
    private static final String CARD_ISI_KOSONG = "ISI_KOSONG";

    private static final DateTimeFormatter FORMAT_TANGGAL_RINGKAS = DateTimeFormatter.ofPattern(
            "d MMM yyyy",
            Locale.forLanguageTag("id-ID"));

    private final Consumer<Pesanan> onPesananDipilih;
    private final List<KartuPesananKokiUI> kartuPesananList;

    private JLabel labelSubjudul;
    private JPanel panelBadgeRingkasan;
    private StatusBadge badgeJumlahDiproses;
    private StatusBadge badgeJumlahSiap;

    private CardLayout outerCardLayout;
    private JPanel outerCardArea;

    private CardLayout listCardLayout;
    private JPanel listCardArea;
    private JPanel panelDaftarKartu;
    private JScrollPane scrollKartu;
    private ContentStatePanel stateKosong;
    private ContentStatePanel stateErrorAtauMemuat;
    private JLabel labelFooterPetunjuk;

    private Integer idPesananTerpilih;

    public PanelDaftarAntreanKokiUI(Consumer<Pesanan> onPesananDipilih) {
        super(
                ResJusTheme.SURFACE_WHITE,
                ResJusTheme.BORDER_SUBTLE,
                ResJusTheme.RADIUS_MD,
                ResJusTheme.SPACE_24);
        this.onPesananDipilih = Objects.requireNonNull(
                onPesananDipilih,
                "Handler pemilihan pesanan tidak boleh null.");
        this.kartuPesananList = new ArrayList<>();

        setLayout(new BorderLayout(0, ResJusTheme.SPACE_16));
        buatKomponen();
    }

    private void buatKomponen() {
        JPanel headerPanel = new JPanel();
        headerPanel.setOpaque(false);
        headerPanel.setLayout(new BoxLayout(headerPanel, BoxLayout.Y_AXIS));

        JLabel labelJudul = new JLabel("Daftar antrean");
        labelJudul.setName("labelJudulDaftarAntrean");
        labelJudul.setFont(ResJusTheme.fontBold(ResJusTheme.FONT_SIZE_SECTION));
        labelJudul.setForeground(ResJusTheme.TEXT_PRIMARY);
        labelJudul.setAlignmentX(LEFT_ALIGNMENT);

        String tanggalRingkas = LocalDate.now().format(FORMAT_TANGGAL_RINGKAS);
        labelSubjudul = new JLabel(tanggalRingkas + " \u00B7 Hanya pesanan DIPROSES dan SIAP");
        labelSubjudul.setName("labelSubjudulDaftarAntrean");
        labelSubjudul.setFont(ResJusTheme.fontRegular(ResJusTheme.FONT_SIZE_SM));
        labelSubjudul.setForeground(ResJusTheme.TEXT_SECONDARY);
        labelSubjudul.setAlignmentX(LEFT_ALIGNMENT);

        badgeJumlahDiproses = new StatusBadge("0 DIPROSES", StatusBadge.Tone.INFO);
        badgeJumlahDiproses.setName("badgeJumlahDiproses");

        badgeJumlahSiap = new StatusBadge("0 SIAP", StatusBadge.Tone.WARNING);
        badgeJumlahSiap.setName("badgeJumlahSiap");

        panelBadgeRingkasan = new JPanel();
        panelBadgeRingkasan.setLayout(new BoxLayout(panelBadgeRingkasan, BoxLayout.X_AXIS));
        panelBadgeRingkasan.setOpaque(false);
        panelBadgeRingkasan.setAlignmentX(LEFT_ALIGNMENT);
        panelBadgeRingkasan.setBorder(ResJusTheme.padding(ResJusTheme.SPACE_12, 0, 0, 0));
        panelBadgeRingkasan.add(badgeJumlahDiproses);
        panelBadgeRingkasan.add(Box.createHorizontalStrut(ResJusTheme.SPACE_8));
        panelBadgeRingkasan.add(badgeJumlahSiap);
        panelBadgeRingkasan.add(Box.createHorizontalGlue());

        headerPanel.add(labelJudul);
        headerPanel.add(Box.createVerticalStrut(ResJusTheme.SPACE_4));
        headerPanel.add(labelSubjudul);
        headerPanel.add(panelBadgeRingkasan);

        JPanel panelKontainerAntrean = new JPanel(new BorderLayout(0, ResJusTheme.SPACE_8));
        panelKontainerAntrean.setOpaque(false);

        RoundedPanel headerKolom = buatHeaderKolom();
        panelDaftarKartu = new JPanel();
        panelDaftarKartu.setOpaque(false);
        panelDaftarKartu.setLayout(new BoxLayout(panelDaftarKartu, BoxLayout.Y_AXIS));

        JPanel wrapperAtasKartu = PanelAntreanKokiUI.wrapScrollableWidth(panelDaftarKartu);

        scrollKartu = new JScrollPane(wrapperAtasKartu);
        scrollKartu.setBorder(BorderFactory.createEmptyBorder());
        scrollKartu.setOpaque(false);
        scrollKartu.getViewport().setOpaque(false);
        scrollKartu.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scrollKartu.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);
        scrollKartu.getVerticalScrollBar().setUnitIncrement(16);
        scrollKartu.setPreferredSize(new Dimension(0, 260));

        stateKosong = new ContentStatePanel();
        stateKosong.setName("stateAntreanKosong");
        stateKosong.showEmpty(
                "Antrean aktif kosong",
                "Pesanan baru muncul setelah pembayaran berhasil.");

        JPanel wrapperKosong = new JPanel(new BorderLayout());
        wrapperKosong.setOpaque(false);
        wrapperKosong.add(stateKosong, BorderLayout.NORTH);

        listCardLayout = new CardLayout();
        listCardArea = new JPanel(listCardLayout);
        listCardArea.setOpaque(false);
        listCardArea.add(scrollKartu, CARD_ISI_LIST);
        listCardArea.add(wrapperKosong, CARD_ISI_KOSONG);

        panelKontainerAntrean.add(headerKolom, BorderLayout.NORTH);
        panelKontainerAntrean.add(listCardArea, BorderLayout.CENTER);

        stateErrorAtauMemuat = new ContentStatePanel();
        stateErrorAtauMemuat.setName("stateGagalMemuat");

        JPanel wrapperError = new JPanel(new BorderLayout());
        wrapperError.setOpaque(false);
        wrapperError.add(stateErrorAtauMemuat, BorderLayout.NORTH);

        outerCardLayout = new CardLayout();
        outerCardArea = new JPanel(outerCardLayout);
        outerCardArea.setOpaque(false);
        outerCardArea.add(panelKontainerAntrean, CARD_ANTRIAN);
        outerCardArea.add(wrapperError, CARD_GAGAL);

        labelFooterPetunjuk = new JLabel("Pilih pesanan untuk melihat rincian item dan catatan.");
        labelFooterPetunjuk.setName("labelPetunjukDaftarAntrean");
        labelFooterPetunjuk.setFont(ResJusTheme.fontRegular(ResJusTheme.FONT_SIZE_SM));
        labelFooterPetunjuk.setForeground(ResJusTheme.TEXT_SECONDARY);

        add(headerPanel, BorderLayout.NORTH);
        add(outerCardArea, BorderLayout.CENTER);
        add(labelFooterPetunjuk, BorderLayout.SOUTH);
    }

    private RoundedPanel buatHeaderKolom() {
        RoundedPanel header = new RoundedPanel(
                ResJusTheme.TABLE_HEADER_BG,
                ResJusTheme.BORDER_SUBTLE,
                ResJusTheme.RADIUS_SM,
                0);
        header.setLayout(new GridBagLayout());
        header.setBorder(ResJusTheme.padding(
                ResJusTheme.SPACE_12,
                ResJusTheme.SPACE_16,
                ResJusTheme.SPACE_12,
                ResJusTheme.SPACE_16));

        String[] judulKolom = { "ANTREAN", "WAKTU", "TIPE", "MEJA", "STATUS PESANAN" };
        for (int i = 0; i < judulKolom.length; i++) {
            JLabel label = new JLabel(judulKolom[i]);
            label.setFont(ResJusTheme.fontBold(ResJusTheme.FONT_SIZE_SM));
            label.setForeground(ResJusTheme.TEXT_SECONDARY);
            header.add(
                    KartuPesananKokiUI.wrapCell(label, KartuPesananKokiUI.LEBAR_KOLOM_DASAR[i]),
                    KartuPesananKokiUI.buatConstraintKolom(i));
        }
        return header;
    }

    public void setDaftarPesanan(List<Pesanan> daftarPesanan, Integer idTerpilih) {
        this.idPesananTerpilih = idTerpilih;

        panelDaftarKartu.removeAll();
        kartuPesananList.clear();

        int jumlahDiproses = 0;
        int jumlahSiap = 0;

        if (daftarPesanan != null) {
            for (Pesanan pesanan : daftarPesanan) {
                if (pesanan == null) {
                    continue;
                }
                if (pesanan.getStatus() == StatusPesanan.DIPROSES) {
                    jumlahDiproses++;
                } else if (pesanan.getStatus() == StatusPesanan.SIAP) {
                    jumlahSiap++;
                }

                KartuPesananKokiUI kartu = new KartuPesananKokiUI(
                        pesanan,
                        () -> onPesananDipilih.accept(pesanan));
                kartu.setSelected(idTerpilih != null && pesanan.getIdPesanan() == idTerpilih);

                if (!kartuPesananList.isEmpty()) {
                    panelDaftarKartu.add(Box.createVerticalStrut(ResJusTheme.SPACE_8));
                }
                kartuPesananList.add(kartu);
                panelDaftarKartu.add(kartu);
            }
        }

        badgeJumlahDiproses.setStatus(jumlahDiproses + " DIPROSES", StatusBadge.Tone.INFO);
        badgeJumlahSiap.setStatus(jumlahSiap + " SIAP", StatusBadge.Tone.WARNING);

        panelBadgeRingkasan.setVisible(true);
        outerCardLayout.show(outerCardArea, CARD_ANTRIAN);

        boolean kosong = kartuPesananList.isEmpty();
        if (kosong) {
            stateKosong.showEmpty(
                    "Antrean aktif kosong",
                    "Pesanan baru muncul setelah pembayaran berhasil.");
            listCardLayout.show(listCardArea, CARD_ISI_KOSONG);
            labelFooterPetunjuk.setVisible(false);
        } else {
            listCardLayout.show(listCardArea, CARD_ISI_LIST);
            labelFooterPetunjuk.setVisible(true);
        }

        revalidate();
        repaint();
    }

    public void perbaruiPilihanDanStatus(Integer idTerpilih) {
        this.idPesananTerpilih = idTerpilih;
        int jumlahDiproses = 0;
        int jumlahSiap = 0;

        for (KartuPesananKokiUI kartu : kartuPesananList) {
            Pesanan pesanan = kartu.getPesanan();
            if (pesanan.getStatus() == StatusPesanan.DIPROSES) {
                jumlahDiproses++;
            } else if (pesanan.getStatus() == StatusPesanan.SIAP) {
                jumlahSiap++;
            }
            kartu.perbaruiTampilan();
            kartu.setSelected(idTerpilih != null && pesanan.getIdPesanan() == idTerpilih);
        }

        badgeJumlahDiproses.setStatus(jumlahDiproses + " DIPROSES", StatusBadge.Tone.INFO);
        badgeJumlahSiap.setStatus(jumlahSiap + " SIAP", StatusBadge.Tone.WARNING);
        revalidate();
        repaint();
    }

    public void tampilkanGagalMemuat(String judul, String deskripsi, Runnable onRetry) {
        this.idPesananTerpilih = null;
        kartuPesananList.clear();
        panelDaftarKartu.removeAll();

        panelBadgeRingkasan.setVisible(false);
        labelFooterPetunjuk.setVisible(false);

        stateErrorAtauMemuat.showError(
                judul == null || judul.isBlank() ? "Antrean gagal dimuat" : judul,
                deskripsi == null || deskripsi.isBlank()
                        ? "Muat ulang untuk melihat pesanan yang sedang diproses atau siap."
                        : deskripsi,
                onRetry);
        outerCardLayout.show(outerCardArea, CARD_GAGAL);

        revalidate();
        repaint();
    }

    public void tampilkanMemuat() {
        this.idPesananTerpilih = null;
        panelBadgeRingkasan.setVisible(false);
        labelFooterPetunjuk.setVisible(false);

        stateErrorAtauMemuat.showLoading(
                "Memuat antrean dapur...",
                "Sedang mengambil daftar pesanan DIPROSES dan SIAP.");
        outerCardLayout.show(outerCardArea, CARD_GAGAL);

        revalidate();
        repaint();
    }

    public void setTanggalSubjudul(String tanggalRingkas) {
        String teksTanggal = (tanggalRingkas == null || tanggalRingkas.isBlank())
                ? LocalDate.now().format(FORMAT_TANGGAL_RINGKAS)
                : tanggalRingkas.trim();
        labelSubjudul.setText(teksTanggal + " \u00B7 Hanya pesanan DIPROSES dan SIAP");
    }

    public List<KartuPesananKokiUI> getKartuPesananList() {
        return Collections.unmodifiableList(kartuPesananList);
    }

    public KartuPesananKokiUI cariKartu(String nomorAntrean) {
        if (nomorAntrean == null) {
            return null;
        }
        for (KartuPesananKokiUI kartu : kartuPesananList) {
            if (nomorAntrean.equals(PanelAntreanKokiUI.nomorAntreanTampilan(kartu.getPesanan()))) {
                return kartu;
            }
        }
        return null;
    }

    public StatusBadge getBadgeJumlahDiproses() {
        return badgeJumlahDiproses;
    }

    public StatusBadge getBadgeJumlahSiap() {
        return badgeJumlahSiap;
    }

    public ContentStatePanel getStateKosong() {
        return stateKosong;
    }

    public ContentStatePanel getStateErrorAtauMemuat() {
        return stateErrorAtauMemuat;
    }

    public Integer getIdPesananTerpilih() {
        return idPesananTerpilih;
    }

    public JLabel getLabelSubjudul() {
        return labelSubjudul;
    }

    public JLabel getLabelFooterPetunjuk() {
        return labelFooterPetunjuk;
    }
}
