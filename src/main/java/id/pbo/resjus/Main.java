package id.pbo.resjus;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;

import id.pbo.resjus.gui.MainFrame;
import id.pbo.resjus.gui.PanelAntrean;
import id.pbo.resjus.gui.PanelKasir;
import id.pbo.resjus.gui.PanelLaporan;
import id.pbo.resjus.gui.PanelMenu;
import id.pbo.resjus.model.Kasir;
import id.pbo.resjus.repository.KategoriRepository;
import id.pbo.resjus.repository.KategoriRepositoryDatabase;
import id.pbo.resjus.repository.LaporanRepository;
import id.pbo.resjus.repository.LaporanRepositoryDatabase;
import id.pbo.resjus.repository.MenuRepository;
import id.pbo.resjus.repository.MenuRepositoryDatabase;
import id.pbo.resjus.repository.PembayaranRepositoryMemori;
import id.pbo.resjus.repository.PesananRepository;
import id.pbo.resjus.repository.PesananRepositoryMemori;
import id.pbo.resjus.service.AntreanService;
import id.pbo.resjus.service.LaporanService;
import id.pbo.resjus.service.PembayaranService;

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

            // Demo sementara in-memory untuk pesanan, pembayaran, dan antrean
            // sebelum LoginDialog menyediakan objek Kasir/Koki ber-ID database.
            PembayaranRepositoryMemori pembayaranRepositoryMemori =
                    new PembayaranRepositoryMemori();
            PembayaranService pembayaranService =
                    new PembayaranService(pembayaranRepositoryMemori);
            PesananRepository pesananRepository =
                    new PesananRepositoryMemori(pembayaranRepositoryMemori);
            AntreanService antreanService = new AntreanService(pesananRepository);

            // Membuat panel yang sudah tersedia.
            PanelMenu panelMenu = new PanelMenu(menuRepository, kategoriRepository);
            PanelKasir panelKasir = new PanelKasir(
                    menuRepository,
                    pembayaranService,
                    new Kasir("K001", "Budi Kasir"));
            PanelAntrean panelAntrean = new PanelAntrean(antreanService);
            PanelLaporan panelLaporan = new PanelLaporan(laporanService);

            // Refresh antrean otomatis setiap kali pembayaran di kasir berhasil.
            panelKasir.setOnPembayaranBerhasil(panelAntrean::muatData);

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
                    "kasir",
                    "Kasir",
                    "Ruang kerja / Kasir",
                    "KASIR / POS DESKTOP",
                    "Pemesanan & pembayaran",
                    "Buat keranjang pesanan, pilih metode tunai atau non-tunai manual, dan cetak struk.",
                    "Tidak ada payment gateway; QRIS dan Transfer dikonfirmasi manual oleh kasir.",
                    panelKasir);
            frame.registerWorkspacePage(
                    "antrean",
                    "Antrean",
                    "Ruang kerja / Antrean",
                    "DAPUR / POS DESKTOP",
                    "Antrean dapur",
                    "Pantau pesanan DIPROSES dan SIAP, lalu tandai selesai saat diserahkan.",
                    "Urutan status: DIPROSES -> SIAP (Koki) -> SELESAI (Kasir).",
                    panelAntrean);
            frame.registerWorkspacePage(
                    "laporan",
                    "Laporan",
                    "Ruang kerja / Laporan",
                    "LAPORAN / POS DESKTOP",
                    "Laporan penjualan",
                    "Lihat riwayat, pendapatan LUNAS, dan menu terlaris berdasarkan waktu bayar.",
                    "Ringkasan hanya menghitung pembayaran berstatus LUNAS.",
                    panelLaporan);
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
}
