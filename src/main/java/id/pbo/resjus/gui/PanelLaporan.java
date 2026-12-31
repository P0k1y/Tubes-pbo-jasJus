package id.pbo.resjus.gui;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.concurrent.ExecutionException;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JFormattedTextField;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.SpinnerDateModel;
import javax.swing.SwingWorker;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableColumnModel;

import id.pbo.resjus.gui.component.ActionButton;
import id.pbo.resjus.gui.component.AlertBanner;
import id.pbo.resjus.gui.component.ContentStatePanel;
import id.pbo.resjus.gui.component.RoundedPanel;
import id.pbo.resjus.gui.component.StyledTable;
import id.pbo.resjus.gui.theme.ResJusTheme;
import id.pbo.resjus.model.LaporanTransaksi;
import id.pbo.resjus.model.MenuTerlaris;
import id.pbo.resjus.service.LaporanService;

/**
 * Halaman Laporan Penjualan yang selaras dengan Design System ResJus.
 */
public class PanelLaporan extends JPanel {

    private static final int COL_TX_NOMOR = 0;
    private static final int COL_TX_TANGGAL = 1;
    private static final int COL_TX_TOTAL = 2;
    private static final int COL_TX_STATUS = 3;

    private static final int COL_MENU_RANK = 0;
    private static final int COL_MENU_NAMA = 1;
    private static final int COL_MENU_TERJUAL = 2;

    private static final String CARD_TABLE = "TABLE";
    private static final String CARD_STATE = "STATE";

    private final LaporanService laporanService;

    private final JSpinner tanggalAwal;
    private final JSpinner tanggalAkhir;

    private final JLabel labelPendapatan;
    private final JLabel labelJumlahLunas;
    private final JLabel labelRentangTransaksi;
    private final JLabel labelStatus;

    private final AlertBanner bannerFilter;

    private final DefaultTableModel modelTransaksi;
    private final DefaultTableModel modelMenuTerlaris;

    private final StyledTable tabelTransaksi;
    private final StyledTable tabelMenuTerlaris;

    private final CardLayout transaksiCardLayout;
    private final JPanel transaksiCardArea;
    private final ContentStatePanel stateTransaksi;

    private final CardLayout menuCardLayout;
    private final JPanel menuCardArea;
    private final ContentStatePanel stateMenuTerlaris;

    private RoundedPanel panelFilterCard;
    private RoundedPanel panelPendapatanCard;
    private JPanel panelLaporanGrid;
    private RoundedPanel panelTransaksiCard;
    private RoundedPanel panelMenuCard;

    private ActionButton btnTerapkanFilter;
    private ActionButton btnMuatUlang;
    private SwingWorker<ReportData, Void> loadWorker;

    private final DateTimeFormatter formatTanggal = DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm");
    private final DateTimeFormatter formatRentang = DateTimeFormatter.ofPattern(
            "d MMM yyyy",
            Locale.forLanguageTag("id-ID"));
    private final NumberFormat formatRupiah = NumberFormat.getCurrencyInstance(Locale.of("id", "ID"));

    public PanelLaporan(LaporanService laporanService) {
        this.laporanService = Objects.requireNonNull(
                laporanService,
                "Service laporan tidak boleh kosong.");

        this.formatRupiah.setMinimumFractionDigits(0);
        this.formatRupiah.setMaximumFractionDigits(2);

        LocalDate hariIni = LocalDate.now();
        LocalDate awalBulan = hariIni.withDayOfMonth(1);

        tanggalAwal = buatSpinnerTanggal(awalBulan);
        tanggalAwal.setName("spinnerTanggalAwal");
        tanggalAkhir = buatSpinnerTanggal(hariIni);
        tanggalAkhir.setName("spinnerTanggalAkhir");

        labelPendapatan = new JLabel("Rp0");
        labelPendapatan.setName("labelPendapatan");
        labelJumlahLunas = new JLabel("0 transaksi LUNAS");
        labelJumlahLunas.setName("labelJumlahLunas");
        labelRentangTransaksi = new JLabel("Rentang terpilih");
        labelStatus = new JLabel(" ");
        labelStatus.setName("labelStatus");

        bannerFilter = new AlertBanner();
        bannerFilter.setName("bannerFilterLaporan");
        bannerFilter.setVisible(false);

        modelTransaksi = buatModelTabel(new String[] {
                "NOMOR PESANAN",
                "TANGGAL",
                "TOTAL PEMBAYARAN",
                "STATUS PEMBAYARAN"
        });

        modelMenuTerlaris = buatModelTabel(new String[] {
                "#",
                "MENU",
                "TERJUAL"
        });

        tabelTransaksi = buatTabel(modelTransaksi);
        tabelTransaksi.setName("tabelTransaksi");
        tabelTransaksi.alignRight(COL_TX_TOTAL);
        tabelTransaksi.useStatusBadgeRenderer(COL_TX_STATUS);
        aturLebarKolomTransaksi();

        tabelMenuTerlaris = buatTabel(modelMenuTerlaris);
        tabelMenuTerlaris.setName("tabelMenuTerlaris");
        tabelMenuTerlaris.alignRight(COL_MENU_TERJUAL);
        aturLebarKolomMenuTerlaris();

        transaksiCardLayout = new CardLayout();
        transaksiCardArea = new JPanel(transaksiCardLayout);
        transaksiCardArea.setOpaque(false);
        stateTransaksi = new ContentStatePanel();
        stateTransaksi.setName("stateTransaksi");
        transaksiCardArea.add(tabelTransaksi.wrapInScrollPane(), CARD_TABLE);
        transaksiCardArea.add(stateTransaksi, CARD_STATE);

        menuCardLayout = new CardLayout();
        menuCardArea = new JPanel(menuCardLayout);
        menuCardArea.setOpaque(false);
        stateMenuTerlaris = new ContentStatePanel();
        stateMenuTerlaris.setName("stateMenuTerlaris");
        menuCardArea.add(tabelMenuTerlaris.wrapInScrollPane(), CARD_TABLE);
        menuCardArea.add(stateMenuTerlaris, CARD_STATE);

        setLayout(new BorderLayout(0, ResJusTheme.SPACE_16));
        setBackground(ResJusTheme.WORKSPACE_BG);

        buatTampilan();
        muatLaporan();
    }

    private JSpinner buatSpinnerTanggal(LocalDate tanggal) {
        Date nilaiTanggal = Date.from(
                tanggal.atStartOfDay(ZoneId.systemDefault()).toInstant());

        JSpinner spinner = new JSpinner(
                new SpinnerDateModel(
                        nilaiTanggal,
                        null,
                        null,
                        java.util.Calendar.DAY_OF_MONTH));

        JSpinner.DateEditor editor = new JSpinner.DateEditor(spinner, "dd-MM-yyyy");
        spinner.setEditor(editor);
        spinner.setFont(ResJusTheme.fontRegular(ResJusTheme.FONT_SIZE_BODY));
        spinner.setPreferredSize(new Dimension(148, ResJusTheme.CONTROL_HEIGHT));
        spinner.setBorder(BorderFactory.createLineBorder(ResJusTheme.BORDER_SUBTLE, 1, true));

        JFormattedTextField field = editor.getTextField();
        field.setFont(ResJusTheme.fontRegular(ResJusTheme.FONT_SIZE_BODY));
        field.setForeground(ResJusTheme.TEXT_PRIMARY);
        field.setBackground(ResJusTheme.SURFACE_WHITE);
        field.setBorder(ResJusTheme.padding(
                ResJusTheme.SPACE_4,
                ResJusTheme.SPACE_8,
                ResJusTheme.SPACE_4,
                ResJusTheme.SPACE_8));

        return spinner;
    }

    private DefaultTableModel buatModelTabel(String[] kolom) {
        return new DefaultTableModel(kolom, 0) {
            @Override
            public boolean isCellEditable(int baris, int kolom) {
                return false;
            }
        };
    }

    private StyledTable buatTabel(DefaultTableModel model) {
        return new StyledTable(model);
    }

    private void aturLebarKolomTransaksi() {
        TableColumnModel columns = tabelTransaksi.getColumnModel();
        columns.getColumn(COL_TX_NOMOR).setPreferredWidth(120);
        columns.getColumn(COL_TX_TANGGAL).setPreferredWidth(150);
        columns.getColumn(COL_TX_TOTAL).setPreferredWidth(135);
        columns.getColumn(COL_TX_STATUS).setPreferredWidth(145);
    }

    private void aturLebarKolomMenuTerlaris() {
        TableColumnModel columns = tabelMenuTerlaris.getColumnModel();
        columns.getColumn(COL_MENU_RANK).setPreferredWidth(46);
        columns.getColumn(COL_MENU_RANK).setMaxWidth(60);
        columns.getColumn(COL_MENU_NAMA).setPreferredWidth(180);
        columns.getColumn(COL_MENU_TERJUAL).setPreferredWidth(80);
    }

    private void buatTampilan() {
        // Bagian A & B: Header + Filter + Kartu Pendapatan LUNAS
        JPanel panelAtas = new JPanel();
        panelAtas.setOpaque(false);
        panelAtas.setLayout(new BoxLayout(panelAtas, BoxLayout.Y_AXIS));

        panelFilterCard = buatKartuFilter();
        panelFilterCard.setAlignmentX(LEFT_ALIGNMENT);

        panelPendapatanCard = buatKartuPendapatan();
        panelPendapatanCard.setAlignmentX(LEFT_ALIGNMENT);

        panelAtas.add(panelFilterCard);
        panelAtas.add(Box.createVerticalStrut(ResJusTheme.SPACE_16));
        panelAtas.add(panelPendapatanCard);

        // Bagian C: Dua kolom laporan (65% Riwayat Transaksi, 35% Menu Terlaris)
        panelLaporanGrid = new JPanel(new GridBagLayout());
        panelLaporanGrid.setOpaque(false);

        panelTransaksiCard = buatKartuTransaksi();
        panelMenuCard = buatKartuMenuTerlaris();

        GridBagConstraints gbcLeft = new GridBagConstraints();
        gbcLeft.gridx = 0;
        gbcLeft.gridy = 0;
        gbcLeft.weightx = 0.65;
        gbcLeft.weighty = 1.0;
        gbcLeft.fill = GridBagConstraints.BOTH;
        gbcLeft.insets = new Insets(0, 0, 0, ResJusTheme.SPACE_16);
        panelLaporanGrid.add(panelTransaksiCard, gbcLeft);

        GridBagConstraints gbcRight = new GridBagConstraints();
        gbcRight.gridx = 1;
        gbcRight.gridy = 0;
        gbcRight.weightx = 0.35;
        gbcRight.weighty = 1.0;
        gbcRight.fill = GridBagConstraints.BOTH;
        panelLaporanGrid.add(panelMenuCard, gbcRight);

        // Footer status
        labelStatus.setFont(ResJusTheme.fontRegular(ResJusTheme.FONT_SIZE_SM));
        labelStatus.setForeground(ResJusTheme.TEXT_SECONDARY);

        add(panelAtas, BorderLayout.NORTH);
        add(panelLaporanGrid, BorderLayout.CENTER);
        add(labelStatus, BorderLayout.SOUTH);
    }

    private RoundedPanel buatKartuFilter() {
        RoundedPanel card = RoundedPanel.createCard(new BorderLayout(0, ResJusTheme.SPACE_12));

        JPanel headerFilter = new JPanel(new BorderLayout(ResJusTheme.SPACE_12, 0));
        headerFilter.setOpaque(false);

        JLabel judul = new JLabel("Laporan penjualan");
        judul.setFont(ResJusTheme.fontBold(ResJusTheme.FONT_SIZE_BODY + 2));
        judul.setForeground(ResJusTheme.TEXT_PRIMARY);

        JLabel deskripsi = new JLabel(
                "Filter periode berdasarkan waktu pembayaran (hanya transaksi LUNAS yang dihitung ke pendapatan).");
        deskripsi.setFont(ResJusTheme.fontRegular(ResJusTheme.FONT_SIZE_SM));
        deskripsi.setForeground(ResJusTheme.TEXT_SECONDARY);

        JPanel titleStack = new JPanel();
        titleStack.setOpaque(false);
        titleStack.setLayout(new BoxLayout(titleStack, BoxLayout.Y_AXIS));
        titleStack.add(judul);
        titleStack.add(Box.createVerticalStrut(ResJusTheme.SPACE_4));
        titleStack.add(deskripsi);
        headerFilter.add(titleStack, BorderLayout.CENTER);

        JPanel controlsRow = new JPanel(new FlowLayout(FlowLayout.LEFT, ResJusTheme.SPACE_12, 0));
        controlsRow.setOpaque(false);

        btnTerapkanFilter = new ActionButton("Terapkan filter", ActionButton.Variant.PRIMARY);
        btnTerapkanFilter.setName("btnTerapkanFilter");
        btnTerapkanFilter.addActionListener(e -> muatLaporan());

        btnMuatUlang = new ActionButton("Muat ulang", ActionButton.Variant.SECONDARY);
        btnMuatUlang.setName("btnMuatUlang");
        btnMuatUlang.addActionListener(e -> muatLaporan());

        controlsRow.add(buatBlokInput("Tanggal awal", tanggalAwal));
        controlsRow.add(buatBlokInput("Tanggal akhir", tanggalAkhir));
        controlsRow.add(buatBlokTombol(btnTerapkanFilter));
        controlsRow.add(buatBlokTombol(btnMuatUlang));

        JPanel centerPanel = new JPanel(new BorderLayout(0, ResJusTheme.SPACE_12));
        centerPanel.setOpaque(false);
        centerPanel.add(controlsRow, BorderLayout.NORTH);
        centerPanel.add(bannerFilter, BorderLayout.SOUTH);

        card.add(headerFilter, BorderLayout.NORTH);
        card.add(centerPanel, BorderLayout.CENTER);
        return card;
    }

    private JPanel buatBlokInput(String labelText, JSpinner spinner) {
        JPanel block = new JPanel(new BorderLayout(0, ResJusTheme.SPACE_4));
        block.setOpaque(false);

        JLabel label = new JLabel(labelText);
        label.setFont(ResJusTheme.fontBold(ResJusTheme.FONT_SIZE_SM));
        label.setForeground(ResJusTheme.TEXT_PRIMARY);

        block.add(label, BorderLayout.NORTH);
        block.add(spinner, BorderLayout.CENTER);
        return block;
    }

    private JPanel buatBlokTombol(ActionButton button) {
        JPanel block = new JPanel(new BorderLayout(0, ResJusTheme.SPACE_4));
        block.setOpaque(false);
        JLabel spacer = new JLabel(" ");
        spacer.setFont(ResJusTheme.fontBold(ResJusTheme.FONT_SIZE_SM));
        block.add(spacer, BorderLayout.NORTH);
        block.add(button, BorderLayout.CENTER);
        return block;
    }

    private RoundedPanel buatKartuPendapatan() {
        RoundedPanel card = RoundedPanel.createSoftGreenCard(new BorderLayout(ResJusTheme.SPACE_16, 0));

        JPanel kiri = new JPanel();
        kiri.setOpaque(false);
        kiri.setLayout(new BoxLayout(kiri, BoxLayout.Y_AXIS));

        JLabel eyebrow = new JLabel("PENDAPATAN LUNAS");
        eyebrow.setFont(ResJusTheme.fontBold(ResJusTheme.FONT_SIZE_SM));
        eyebrow.setForeground(ResJusTheme.PRIMARY_GREEN);

        labelPendapatan.setFont(ResJusTheme.fontBold(ResJusTheme.FONT_SIZE_HERO));
        labelPendapatan.setForeground(ResJusTheme.DARK_GREEN);

        kiri.add(eyebrow);
        kiri.add(Box.createVerticalStrut(ResJusTheme.SPACE_4));
        kiri.add(labelPendapatan);

        JPanel kanan = new JPanel(new BorderLayout());
        kanan.setOpaque(false);
        labelJumlahLunas.setFont(ResJusTheme.fontBold(ResJusTheme.FONT_SIZE_BODY));
        labelJumlahLunas.setForeground(ResJusTheme.PRIMARY_GREEN);
        kanan.add(labelJumlahLunas, BorderLayout.SOUTH);

        card.add(kiri, BorderLayout.WEST);
        card.add(kanan, BorderLayout.EAST);
        return card;
    }

    private RoundedPanel buatKartuTransaksi() {
        RoundedPanel card = RoundedPanel.createCard(new BorderLayout(0, ResJusTheme.SPACE_12));

        JPanel header = new JPanel();
        header.setOpaque(false);
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));

        JLabel judul = new JLabel("Riwayat transaksi");
        judul.setFont(ResJusTheme.fontBold(ResJusTheme.FONT_SIZE_SECTION));
        judul.setForeground(ResJusTheme.TEXT_PRIMARY);

        labelRentangTransaksi.setFont(ResJusTheme.fontRegular(ResJusTheme.FONT_SIZE_SM));
        labelRentangTransaksi.setForeground(ResJusTheme.TEXT_SECONDARY);

        header.add(judul);
        header.add(Box.createVerticalStrut(ResJusTheme.SPACE_4));
        header.add(labelRentangTransaksi);

        card.add(header, BorderLayout.NORTH);
        card.add(transaksiCardArea, BorderLayout.CENTER);
        return card;
    }

    private RoundedPanel buatKartuMenuTerlaris() {
        RoundedPanel card = RoundedPanel.createCard(new BorderLayout(0, ResJusTheme.SPACE_12));
        card.setPreferredSize(new Dimension(330, 0));
        card.setMinimumSize(new Dimension(260, 0));

        JPanel header = new JPanel();
        header.setOpaque(false);
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));

        JLabel judul = new JLabel("Menu terlaris");
        judul.setFont(ResJusTheme.fontBold(ResJusTheme.FONT_SIZE_SECTION));
        judul.setForeground(ResJusTheme.TEXT_PRIMARY);

        JLabel subjudul = new JLabel("Diurutkan berdasarkan jumlah terjual.");
        subjudul.setFont(ResJusTheme.fontRegular(ResJusTheme.FONT_SIZE_SM));
        subjudul.setForeground(ResJusTheme.TEXT_SECONDARY);

        header.add(judul);
        header.add(Box.createVerticalStrut(ResJusTheme.SPACE_4));
        header.add(subjudul);

        card.add(header, BorderLayout.NORTH);
        card.add(menuCardArea, BorderLayout.CENTER);
        return card;
    }

    public void muatLaporan() {
        if (loadWorker != null) {
            return;
        }

        sembunyikanBanner();

        LocalDate awal;
        LocalDate akhir;
        try {
            awal = ambilTanggal(tanggalAwal);
            akhir = ambilTanggal(tanggalAkhir);
        } catch (IllegalArgumentException e) {
            tampilkanBanner(e.getMessage(), AlertBanner.Type.WARNING);
            labelStatus.setText("Filter tanggal tidak valid: " + e.getMessage());
            return;
        }
        if (awal.isAfter(akhir)) {
            String message = "Tanggal awal tidak boleh melewati tanggal akhir.";
            tampilkanBanner(message, AlertBanner.Type.WARNING);
            labelStatus.setText("Filter tanggal tidak valid: " + message);
            return;
        }

        aturStatusMemuat(true);
        LocalDate tanggalAwalLaporan = awal;
        LocalDate tanggalAkhirLaporan = akhir;
        loadWorker = new SwingWorker<>() {
            @Override
            protected ReportData doInBackground() {
                List<LaporanTransaksi> transaksi =
                        laporanService.semuaTransaksi(tanggalAwalLaporan, tanggalAkhirLaporan);
                BigDecimal pendapatan =
                        laporanService.totalPendapatan(tanggalAwalLaporan, tanggalAkhirLaporan);
                List<MenuTerlaris> menu =
                        laporanService.menuTerlaris(tanggalAwalLaporan, tanggalAkhirLaporan);
                return new ReportData(transaksi, pendapatan, menu);
            }

            @Override
            protected void done() {
                loadWorker = null;
                aturStatusMemuat(false);
                try {
                    tampilkanLaporan(get(), tanggalAwalLaporan, tanggalAkhirLaporan);
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    tampilkanErrorLaporan("Pemuatan laporan terinterupsi.");
                } catch (ExecutionException exception) {
                    Throwable cause = exception.getCause();
                    tampilkanErrorLaporan(
                            cause == null ? "Pemuatan laporan gagal." : cause.getMessage());
                }
            }
        };
        loadWorker.execute();
    }

    private void aturStatusMemuat(boolean memuat) {
        btnTerapkanFilter.setEnabled(!memuat);
        btnMuatUlang.setEnabled(!memuat);
        tanggalAwal.setEnabled(!memuat);
        tanggalAkhir.setEnabled(!memuat);
        if (memuat) {
            labelStatus.setText("Memuat laporan...");
            stateTransaksi.showLoading(null, null);
            transaksiCardLayout.show(transaksiCardArea, CARD_STATE);
            stateMenuTerlaris.showLoading(null, null);
            menuCardLayout.show(menuCardArea, CARD_STATE);
        }
    }

    private void tampilkanLaporan(ReportData data, LocalDate awal, LocalDate akhir) {
        labelRentangTransaksi.setText(
                awal.format(formatRentang) + " \u2013 " + akhir.format(formatRentang)
                        + " \u00B7 Mengacu waktu bayar");

        tampilkanTransaksi(data.transaksi);
        tampilkanPendapatan(data.pendapatan, hitungJumlahLunas(data.transaksi));
        tampilkanMenuTerlaris(data.menu);

        labelStatus.setText(
                "Laporan berhasil dimuat \u00B7 "
                        + data.transaksi.size() + " transaksi \u00B7 "
                        + data.menu.size() + " menu terlaris");
    }

    private void tampilkanErrorLaporan(String detail) {
        bersihkanDataLaporan();
        tampilkanBanner(
                "Gagal memuat laporan dari database. Periksa koneksi MySQL lalu coba lagi.",
                AlertBanner.Type.ERROR);

        stateTransaksi.showError(
                "Riwayat transaksi tidak dapat dimuat",
                detail,
                this::muatLaporan);
        transaksiCardLayout.show(transaksiCardArea, CARD_STATE);

        stateMenuTerlaris.showError(
                "Menu terlaris tidak dapat dimuat",
                detail,
                this::muatLaporan);
        menuCardLayout.show(menuCardArea, CARD_STATE);

        labelStatus.setText("Gagal memuat laporan. Periksa koneksi database.");
    }

    public boolean isLoadingData() {
        return loadWorker != null;
    }

    private static final class ReportData {
        private final List<LaporanTransaksi> transaksi;
        private final BigDecimal pendapatan;
        private final List<MenuTerlaris> menu;

        private ReportData(
                List<LaporanTransaksi> transaksi,
                BigDecimal pendapatan,
                List<MenuTerlaris> menu) {
            this.transaksi = transaksi;
            this.pendapatan = pendapatan;
            this.menu = menu;
        }
    }

    private LocalDate ambilTanggal(JSpinner spinner) {
        Date tanggal = (Date) spinner.getValue();
        return tanggal.toInstant()
                .atZone(ZoneId.systemDefault())
                .toLocalDate();
    }

    private int hitungJumlahLunas(List<LaporanTransaksi> transaksi) {
        int jumlah = 0;
        for (LaporanTransaksi data : transaksi) {
            if ("LUNAS".equalsIgnoreCase(data.getStatusPembayaran())) {
                jumlah++;
            }
        }
        return jumlah;
    }

    private void tampilkanTransaksi(List<LaporanTransaksi> transaksi) {
        modelTransaksi.setRowCount(0);

        for (LaporanTransaksi data : transaksi) {
            LocalDateTime tanggal = data.getTanggal();
            modelTransaksi.addRow(new Object[] {
                    data.getNomorPesanan(),
                    tanggal.format(formatTanggal),
                    formatRupiah.format(data.getTotal()),
                    data.getStatusPembayaran()
            });
        }

        if (transaksi.isEmpty()) {
            stateTransaksi.showEmpty(
                    "Belum ada transaksi",
                    "Tidak ada riwayat transaksi pada rentang tanggal terpilih.");
            transaksiCardLayout.show(transaksiCardArea, CARD_STATE);
        } else {
            transaksiCardLayout.show(transaksiCardArea, CARD_TABLE);
        }
    }

    private void tampilkanPendapatan(BigDecimal pendapatan, int jumlahLunas) {
        if (pendapatan == null) {
            pendapatan = BigDecimal.ZERO;
        }
        labelPendapatan.setText(formatRupiah.format(pendapatan));
        labelJumlahLunas.setText(jumlahLunas + " transaksi LUNAS");
    }

    private void tampilkanMenuTerlaris(List<MenuTerlaris> menu) {
        modelMenuTerlaris.setRowCount(0);

        int peringkat = 1;
        for (MenuTerlaris data : menu) {
            modelMenuTerlaris.addRow(new Object[] {
                    String.format("%02d", peringkat),
                    data.getNamaMenu(),
                    data.getJumlahTerjual()
            });
            peringkat++;
        }

        if (menu.isEmpty()) {
            stateMenuTerlaris.showEmpty(
                    "Belum ada menu terjual",
                    "Daftar menu terlaris muncul setelah ada transaksi LUNAS.");
            menuCardLayout.show(menuCardArea, CARD_STATE);
        } else {
            menuCardLayout.show(menuCardArea, CARD_TABLE);
        }
    }

    private void bersihkanDataLaporan() {
        modelTransaksi.setRowCount(0);
        modelMenuTerlaris.setRowCount(0);
        tampilkanPendapatan(BigDecimal.ZERO, 0);
    }

    private void tampilkanBanner(String pesan, AlertBanner.Type type) {
        bannerFilter.setAlert(pesan, type);
        bannerFilter.setVisible(true);
        panelFilterCard.revalidate();
        panelFilterCard.repaint();
    }

    private void sembunyikanBanner() {
        if (bannerFilter.isVisible()) {
            bannerFilter.setVisible(false);
            panelFilterCard.revalidate();
            panelFilterCard.repaint();
        }
    }

    public RoundedPanel getPanelFilterCard() {
        return panelFilterCard;
    }

    public RoundedPanel getPanelPendapatanCard() {
        return panelPendapatanCard;
    }

    public JPanel getPanelLaporanGrid() {
        return panelLaporanGrid;
    }

    public RoundedPanel getPanelTransaksiCard() {
        return panelTransaksiCard;
    }

    public RoundedPanel getPanelMenuCard() {
        return panelMenuCard;
    }

    public StyledTable getTabelTransaksi() {
        return tabelTransaksi;
    }

    public StyledTable getTabelMenuTerlaris() {
        return tabelMenuTerlaris;
    }
}
