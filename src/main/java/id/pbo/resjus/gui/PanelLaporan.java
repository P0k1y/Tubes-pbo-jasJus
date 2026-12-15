package id.pbo.resjus.gui;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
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

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.SpinnerDateModel;
import javax.swing.table.DefaultTableModel;

import id.pbo.resjus.model.LaporanTransaksi;
import id.pbo.resjus.model.MenuTerlaris;
import id.pbo.resjus.service.LaporanService;

public class PanelLaporan extends JPanel {

    private final LaporanService laporanService;

    private final JSpinner tanggalAwal;
    private final JSpinner tanggalAkhir;

    private final JLabel labelPendapatan;

    private final DefaultTableModel modelTransaksi;
    private final DefaultTableModel modelMenuTerlaris;

    private final DateTimeFormatter formatTanggal = DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm");

    private final NumberFormat formatRupiah = NumberFormat.getCurrencyInstance(new Locale("id", "ID"));

    public PanelLaporan(LaporanService laporanService) {

        this.laporanService = Objects.requireNonNull(
                laporanService,
                "Service laporan tidak boleh kosong.");

        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));

        LocalDate hariIni = LocalDate.now();
        LocalDate awalBulan = hariIni.withDayOfMonth(1);

        tanggalAwal = buatSpinnerTanggal(awalBulan);
        tanggalAkhir = buatSpinnerTanggal(hariIni);

        labelPendapatan = new JLabel("Total Pendapatan: Rp0");

        modelTransaksi = buatModelTabel(
                new String[] {
                        "Nomor Pesanan",
                        "Tanggal",
                        "Total",
                        "Status Pembayaran"
                });

        modelMenuTerlaris = buatModelTabel(
                new String[] {
                        "Nama Menu",
                        "Jumlah Terjual"
                });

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

    private void buatTampilan() {

        JPanel panelAtas = new JPanel(new BorderLayout(10, 10));

        JPanel panelFilter = new JPanel(new FlowLayout(FlowLayout.LEFT));

        panelFilter.add(new JLabel("Tanggal Awal:"));
        panelFilter.add(tanggalAwal);

        panelFilter.add(new JLabel("Tanggal Akhir:"));
        panelFilter.add(tanggalAkhir);

        JButton btnTampilkan = new JButton("Tampilkan Laporan");
        btnTampilkan.addActionListener(e -> muatLaporan());

        panelFilter.add(btnTampilkan);

        JPanel panelPendapatan = new JPanel(new FlowLayout(FlowLayout.LEFT));
        panelPendapatan.add(labelPendapatan);

        panelAtas.add(panelFilter, BorderLayout.NORTH);
        panelAtas.add(panelPendapatan, BorderLayout.SOUTH);

        JTable tabelTransaksi = new JTable(modelTransaksi);
        JTable tabelMenuTerlaris = new JTable(modelMenuTerlaris);

        JPanel panelTransaksi = new JPanel(new BorderLayout());
        panelTransaksi.setBorder(
                BorderFactory.createTitledBorder("Riwayat Transaksi"));

        panelTransaksi.add(
                new JScrollPane(tabelTransaksi),
                BorderLayout.CENTER);

        JPanel panelMenu = new JPanel(new BorderLayout());
        panelMenu.setBorder(
                BorderFactory.createTitledBorder("Menu Terlaris"));

        panelMenu.add(
                new JScrollPane(tabelMenuTerlaris),
                BorderLayout.CENTER);

        JPanel panelTabel = new JPanel(new GridLayout(2, 1, 10, 10));
        panelTabel.add(panelTransaksi);
        panelTabel.add(panelMenu);

        add(panelAtas, BorderLayout.NORTH);
        add(panelTabel, BorderLayout.CENTER);
    }

    private void muatLaporan() {

        try {
            LocalDate awal = ambilTanggal(tanggalAwal);
            LocalDate akhir = ambilTanggal(tanggalAkhir);

            List<LaporanTransaksi> transaksi = laporanService.semuaTransaksi(awal, akhir);

            BigDecimal pendapatan = laporanService.totalPendapatan(awal, akhir);

            List<MenuTerlaris> menu = laporanService.menuTerlaris(awal, akhir);

            tampilkanTransaksi(transaksi);
            tampilkanPendapatan(pendapatan);
            tampilkanMenuTerlaris(menu);

        } catch (IllegalArgumentException e) {

            JOptionPane.showMessageDialog(
                    this,
                    e.getMessage(),
                    "Peringatan",
                    JOptionPane.WARNING_MESSAGE);
        }
    }

    private LocalDate ambilTanggal(JSpinner spinner) {

        Date tanggal = (Date) spinner.getValue();

        return tanggal.toInstant()
                .atZone(ZoneId.systemDefault())
                .toLocalDate();
    }

    private void tampilkanTransaksi(
            List<LaporanTransaksi> transaksi) {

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
    }

    private void tampilkanPendapatan(BigDecimal pendapatan) {

        labelPendapatan.setText(
                "Total Pendapatan (LUNAS): "
                        + formatRupiah.format(pendapatan));
    }

    private void tampilkanMenuTerlaris(List<MenuTerlaris> menu) {

        modelMenuTerlaris.setRowCount(0);

        for (MenuTerlaris data : menu) {

            modelMenuTerlaris.addRow(new Object[] {
                    data.getNamaMenu(),
                    data.getJumlahTerjual()
            });
        }
    }
}
