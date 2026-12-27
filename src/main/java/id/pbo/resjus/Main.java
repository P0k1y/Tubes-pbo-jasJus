package id.pbo.resjus;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;

import id.pbo.resjus.gui.MainFrame;
import id.pbo.resjus.gui.PanelLaporan;
import id.pbo.resjus.gui.PanelMenu;
import id.pbo.resjus.gui.PanelPembayaran;
import id.pbo.resjus.model.DetailPesanan;
import id.pbo.resjus.model.Kasir;
import id.pbo.resjus.model.MenuItem;
import id.pbo.resjus.model.Pesanan;
import id.pbo.resjus.model.TipePesanan;
import id.pbo.resjus.repository.KategoriRepository;
import id.pbo.resjus.repository.KategoriRepositoryDatabase;
import id.pbo.resjus.repository.LaporanRepository;
import id.pbo.resjus.repository.LaporanRepositoryDatabase;
import id.pbo.resjus.repository.MenuRepository;
import id.pbo.resjus.repository.MenuRepositoryDatabase;
import id.pbo.resjus.repository.PembayaranRepositoryMemori;
import id.pbo.resjus.service.LaporanService;
import id.pbo.resjus.service.PembayaranService;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class Main {

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> jalankanAplikasi());
    }

    private static void jalankanAplikasi() {
        try {
            // Repository dan service disiapkan di entry point (dependency injection).
            MenuRepository menuRepository = new MenuRepositoryDatabase();
            KategoriRepository kategoriRepository = new KategoriRepositoryDatabase();
            LaporanRepository laporanRepository = new LaporanRepositoryDatabase();
            LaporanService laporanService = new LaporanService(laporanRepository);

            // Membuat panel yang sudah tersedia.
            PanelMenu panelMenu = new PanelMenu(
                    menuRepository,
                    kategoriRepository);
            PanelLaporan panelLaporan = new PanelLaporan(laporanService);
            PembayaranService pembayaranService =
                    new PembayaranService(new PembayaranRepositoryMemori());
            Pesanan pesananPembayaran = buatPesananPembayaran(
                    menuRepository,
                    new Kasir("K001", "Budi Kasir"));
            PanelPembayaran panelPembayaran =
                    new PanelPembayaran(pembayaranService, pesananPembayaran);

            // Merangkai jendela utama dan ruang kerja.
            MainFrame frame = new MainFrame("ResJus - POS Desktop");
            frame.registerWorkspacePage(
                    "menu",
                    "Menu",
                    "Ruang kerja / Menu",
                    "DATA MASTER / POS DESKTOP",
                    "Kelola menu",
                    "Cari, tambah, ubah, dan hapus menu. Kelola kategori dari tempat yang sama.",
                    "Validasi: harga > Rp0, stok >= 0, dan kode tidak boleh dipakai ulang.",
                    panelMenu);
            frame.registerWorkspacePage(
                    "laporan",
                    "Laporan",
                    "Ruang kerja / Laporan",
                    "LAPORAN / POS DESKTOP",
                    "Laporan penjualan",
                    "Lihat riwayat, pendapatan LUNAS, dan menu terlaris berdasarkan waktu bayar.",
                    "Ringkasan hanya menghitung pembayaran berstatus LUNAS.",
                    panelLaporan);
            frame.registerWorkspacePage(
                    "pembayaran",
                    "Pembayaran",
                    "Ruang kerja / Pembayaran",
                    "KASIR / POS DESKTOP",
                    "Pembayaran pesanan",
                    "Bayar tunai atau konfirmasi pembayaran non-tunai secara manual.",
                    "Sistem tidak terhubung ke payment gateway; QRIS dan transfer dikonfirmasi kasir.",
                    panelPembayaran);
            frame.showWorkspacePage("menu");
            frame.setVisible(true);

        } catch (RuntimeException ex) {
            JOptionPane.showMessageDialog(
                    null,
                    "Aplikasi gagal dijalankan.\n\n"
                            + "Periksa konfigurasi database dan koneksi MySQL.\n\n"
                            + "Detail: " + ex.getMessage(),
                    "Kesalahan Aplikasi",
                    JOptionPane.ERROR_MESSAGE);

            ex.printStackTrace();
        }
    }

    private static Pesanan buatPesananPembayaran(
            MenuRepository menuRepository,
            Kasir kasir) {
        List<MenuItem> menu = menuRepository.semuaMenu();
        if (menu.isEmpty()) {
            throw new IllegalStateException(
                    "Belum ada menu tersedia untuk demonstrasi pembayaran.");
        }

        MenuItem menuPertama = menu.stream()
                .filter(MenuItem::isTersedia)
                .filter(item -> item.getStok() > 0)
                .findFirst()
                .orElseThrow(() -> new IllegalStateException(
                        "Tidak ada menu tersedia untuk pembayaran."));

        DetailPesanan detail = new DetailPesanan(menuPertama, 1, null);
        return new Pesanan(
                1,
                kasir,
                TipePesanan.DINE_IN,
                "12",
                LocalDateTime.now(),
                new ArrayList<>(List.of(detail)));
    }
}
