package id.pbo.resjus.gui;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.table.DefaultTableModel;

import id.pbo.resjus.gui.component.ActionButton;
import id.pbo.resjus.gui.component.AlertBanner;
import id.pbo.resjus.gui.component.RoundedPanel;
import id.pbo.resjus.gui.component.StyledTable;
import id.pbo.resjus.gui.theme.ResJusTheme;
import id.pbo.resjus.model.Koki;
import id.pbo.resjus.model.Pengguna;
import id.pbo.resjus.model.Pesanan;
import id.pbo.resjus.model.StatusPesanan;
import id.pbo.resjus.service.AntreanService;

/**
 * Layar Antrean Dapur: menampilkan pesanan berstatus DIPROSES dan SIAP.
 * - Koki menandai DIPROSES -> SIAP.
 * - Kasir menyerahkan pesanan SIAP -> SELESAI.
 */
public class PanelAntrean extends JPanel {
    private static final DateTimeFormatter FORMAT_WAKTU = DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm");

    private final AntreanService antreanService;
    private Pengguna penggunaAktif;
    private List<Pesanan> daftarAktif = new ArrayList<>();

    private AlertBanner banner;
    private JLabel lblRingkasan;
    private DefaultTableModel modelTabel;
    private StyledTable tabelAntrean;
    private ActionButton btnSiap;
    private ActionButton btnSerahkan;

    public PanelAntrean(AntreanService antreanService) {
        this(antreanService, null);
    }

    public PanelAntrean(AntreanService antreanService, Pengguna penggunaAktif) {
        this.antreanService = Objects.requireNonNull(
                antreanService, "AntreanService tidak boleh null.");
        this.penggunaAktif = penggunaAktif;

        setLayout(new BorderLayout());
        setBackground(ResJusTheme.WORKSPACE_BG);
        buildComponents();
        muatData();
    }

    public void setPenggunaAktif(Pengguna penggunaAktif) {
        this.penggunaAktif = penggunaAktif;
        perbaruiStatusTombol();
    }

    private void buildComponents() {
        RoundedPanel card = RoundedPanel.createCard(new BorderLayout(0, ResJusTheme.SPACE_12));

        // Header
        JPanel top = new JPanel();
        top.setOpaque(false);
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));

        JPanel headerBar = new JPanel(new BorderLayout());
        headerBar.setOpaque(false);
        headerBar.setAlignmentX(LEFT_ALIGNMENT);

        JPanel titleBox = new JPanel();
        titleBox.setOpaque(false);
        titleBox.setLayout(new BoxLayout(titleBox, BoxLayout.Y_AXIS));
        JLabel judul = new JLabel("Antrean dapur");
        judul.setFont(ResJusTheme.fontBold(ResJusTheme.FONT_SIZE_SECTION));
        judul.setForeground(ResJusTheme.TEXT_PRIMARY);
        lblRingkasan = new JLabel("DIPROSES: 0 · SIAP: 0");
        lblRingkasan.setFont(ResJusTheme.fontRegular(ResJusTheme.FONT_SIZE_SM));
        lblRingkasan.setForeground(ResJusTheme.TEXT_SECONDARY);
        titleBox.add(judul);
        titleBox.add(lblRingkasan);

        ActionButton btnRefresh = new ActionButton("Muat Ulang", ActionButton.Variant.SECONDARY);
        btnRefresh.addActionListener(e -> muatData());

        headerBar.add(titleBox, BorderLayout.WEST);
        headerBar.add(btnRefresh, BorderLayout.EAST);
        top.add(headerBar);
        top.add(Box.createVerticalStrut(ResJusTheme.SPACE_8));

        banner = new AlertBanner();
        banner.setVisible(false);
        banner.setAlignmentX(LEFT_ALIGNMENT);
        top.add(banner);

        card.add(top, BorderLayout.NORTH);

        // Tabel antrean
        modelTabel = new DefaultTableModel(
                new String[]{"Antrean", "Tipe", "Meja", "Rincian Pesanan", "Waktu Pesan", "Status"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        tabelAntrean = new StyledTable(modelTabel);
        tabelAntrean.setAutoCreateRowSorter(false);
        tabelAntrean.useStatusBadgeRenderer(5);
        tabelAntrean.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                perbaruiStatusTombol();
            }
        });
        card.add(tabelAntrean.wrapInScrollPane(), BorderLayout.CENTER);

        // Tombol aksi
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, ResJusTheme.SPACE_8, 0));
        footer.setOpaque(false);

        btnSiap = new ActionButton("Tandai Siap", ActionButton.Variant.PRIMARY);
        btnSiap.addActionListener(e -> onTandaiSiap());

        btnSerahkan = new ActionButton("Serahkan Pesanan", ActionButton.Variant.PRIMARY);
        btnSerahkan.addActionListener(e -> onSerahkan());

        footer.add(btnSiap);
        footer.add(btnSerahkan);
        card.add(footer, BorderLayout.SOUTH);

        add(card, BorderLayout.CENTER);
    }

    public void muatData() {
        try {
            daftarAktif = new ArrayList<>(antreanService.daftarAntrean());
            modelTabel.setRowCount(0);

            long jumlahDiproses = 0;
            long jumlahSiap = 0;

            for (Pesanan p : daftarAktif) {
                if (p.getStatus() == StatusPesanan.DIPROSES) {
                    jumlahDiproses++;
                } else if (p.getStatus() == StatusPesanan.SIAP) {
                    jumlahSiap++;
                }

                String rincian = p.getDetail().stream()
                        .map(d -> d.getJumlah() + "x " + d.getMenu().getNama())
                        .collect(Collectors.joining(", "));
                String nomorAntrean = p.getNomorAntrean() == null
                        ? "-"
                        : "#" + p.getNomorAntrean();

                modelTabel.addRow(new Object[]{
                        nomorAntrean,
                        p.getTipe().name(),
                        p.getNomorMeja() == null ? "-" : p.getNomorMeja(),
                        rincian,
                        p.getWaktuPesan().format(FORMAT_WAKTU),
                        p.getStatus().name()
                });
            }

            lblRingkasan.setText("DIPROSES: " + jumlahDiproses + " · SIAP: " + jumlahSiap);
            perbaruiStatusTombol();
        } catch (RuntimeException e) {
            tampilError("Gagal memuat antrean: " + e.getMessage());
        }
    }

    public void onTandaiSiap() {
        Pesanan terpilih = ambilPesananTerpilih();
        if (terpilih == null) {
            tampilError("Pilih pesanan yang ingin ditandai SIAP.");
            return;
        }
        try {
            Koki koki = penggunaAktif instanceof Koki k ? k : null;
            antreanService.tandaiSiap(terpilih, koki);
            muatData();
            tampilSukses("Pesanan #" + terpilih.getNomorAntrean() + " ditandai SIAP.");
        } catch (RuntimeException e) {
            tampilError("Gagal menandai siap: " + e.getMessage());
        }
    }

    public void onSerahkan() {
        Pesanan terpilih = ambilPesananTerpilih();
        if (terpilih == null) {
            tampilError("Pilih pesanan yang ingin diserahkan.");
            return;
        }
        try {
            antreanService.serahkanPesanan(terpilih);
            muatData();
            tampilSukses("Pesanan #" + terpilih.getNomorAntrean() + " telah diserahkan (SELESAI).");
        } catch (RuntimeException e) {
            tampilError("Gagal menyerahkan pesanan: " + e.getMessage());
        }
    }

    private Pesanan ambilPesananTerpilih() {
        int row = tabelAntrean.getSelectedRow();
        if (row < 0 || row >= daftarAktif.size()) {
            return null;
        }
        return daftarAktif.get(row);
    }

    private void perbaruiStatusTombol() {
        Pesanan terpilih = ambilPesananTerpilih();
        boolean bolehKoki = penggunaAktif == null
                || "KOKI".equalsIgnoreCase(penggunaAktif.getPeran());
        boolean bolehKasir = penggunaAktif == null
                || "KASIR".equalsIgnoreCase(penggunaAktif.getPeran());

        btnSiap.setEnabled(bolehKoki
                && terpilih != null
                && terpilih.getStatus() == StatusPesanan.DIPROSES);
        btnSerahkan.setEnabled(bolehKasir
                && terpilih != null
                && terpilih.getStatus() == StatusPesanan.SIAP);
    }

    private void tampilError(String pesan) {
        banner.setVisible(true);
        banner.setAlert(pesan, AlertBanner.Type.ERROR);
    }

    private void tampilSukses(String pesan) {
        banner.setVisible(true);
        banner.setAlert(pesan, AlertBanner.Type.SUCCESS);
    }

    StyledTable getTabelAntrean() {
        return tabelAntrean;
    }

    ActionButton getBtnSiap() {
        return btnSiap;
    }

    ActionButton getBtnSerahkan() {
        return btnSerahkan;
    }
}
