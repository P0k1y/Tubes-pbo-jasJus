package id.pbo.resjus;

import java.awt.GridLayout;

import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

import id.pbo.resjus.gui.MainFrame;
import id.pbo.resjus.gui.PanelAntrean;
import id.pbo.resjus.gui.PanelKasir;
import id.pbo.resjus.gui.PanelLaporan;
import id.pbo.resjus.gui.PanelMenu;
import id.pbo.resjus.model.Admin;
import id.pbo.resjus.model.Kasir;
import id.pbo.resjus.model.Koki;
import id.pbo.resjus.model.Pengguna;
import id.pbo.resjus.repository.KategoriRepository;
import id.pbo.resjus.repository.KategoriRepositoryDatabase;
import id.pbo.resjus.repository.KoneksiDatabase;
import id.pbo.resjus.repository.LaporanRepository;
import id.pbo.resjus.repository.LaporanRepositoryDatabase;
import id.pbo.resjus.repository.MenuRepository;
import id.pbo.resjus.repository.MenuRepositoryDatabase;
import id.pbo.resjus.repository.PembayaranRepository;
import id.pbo.resjus.repository.PembayaranRepositoryDatabase;
import id.pbo.resjus.repository.PenggunaRepository;
import id.pbo.resjus.repository.PenggunaRepositoryJdbc;
import id.pbo.resjus.repository.PesananRepository;
import id.pbo.resjus.repository.PesananRepositoryDatabase;
import id.pbo.resjus.service.AntreanService;
import id.pbo.resjus.service.LaporanService;
import id.pbo.resjus.service.PembayaranService;

public class Main {

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> jalankanAplikasi());
    }

    private static void jalankanAplikasi() {
        try {
            // Autentikasi akun nyata dari tabel MySQL `pengguna` (tanpa akun hardcoded).
            PenggunaRepository penggunaRepository =
                    new PenggunaRepositoryJdbc(new KoneksiDatabase());
            Pengguna penggunaAktif = tampilkanLogin(penggunaRepository);
            if (penggunaAktif == null) {
                return;
            }

            // Seluruh repository dan service terhubung langsung ke MySQL.
            KoneksiDatabase koneksi = new KoneksiDatabase();
            MenuRepository menuRepository = new MenuRepositoryDatabase();
            KategoriRepository kategoriRepository = new KategoriRepositoryDatabase();
            LaporanRepository laporanRepository = new LaporanRepositoryDatabase();
            LaporanService laporanService = new LaporanService(laporanRepository);
            PembayaranRepository pembayaranRepository =
                    new PembayaranRepositoryDatabase(koneksi);
            PembayaranService pembayaranService =
                    new PembayaranService(pembayaranRepository);
            PesananRepository pesananRepository =
                    new PesananRepositoryDatabase(koneksi);
            AntreanService antreanService = new AntreanService(pesananRepository);

            // Merangkai jendela utama dan ruang kerja sesuai peran pengguna login.
            MainFrame frame = new MainFrame("ResJus - POS Desktop");
            frame.setUserDisplay(penggunaAktif.getNama() + " (" + penggunaAktif.getPeran() + ")");

            PanelAntrean panelAntrean = null;
            String halamanAwal = null;

            if (penggunaAktif instanceof Admin) {
                PanelMenu panelMenu = new PanelMenu(menuRepository, kategoriRepository);
                frame.registerWorkspacePage(
                        "menu",
                        "Menu",
                        "Ruang kerja / Menu",
                        "DATA MASTER / POS DESKTOP",
                        "Kelola menu",
                        "Cari, tambah, ubah, dan hapus menu. Kelola kategori dari tempat yang sama.",
                        "Validasi: harga > Rp0, stok >= 0, dan kode tidak boleh dipakai ulang.",
                        panelMenu);
                halamanAwal = "menu";
            }

            if (penggunaAktif instanceof Kasir kasirAktif) {
                PanelKasir panelKasir = new PanelKasir(
                        menuRepository, pembayaranService, kasirAktif);
                panelAntrean = new PanelAntrean(antreanService, kasirAktif);
                panelKasir.setOnPembayaranBerhasil(panelAntrean::muatData);

                frame.registerWorkspacePage(
                        "kasir",
                        "Kasir",
                        "Ruang kerja / Kasir",
                        "KASIR / POS DESKTOP",
                        "Pemesanan & pembayaran",
                        "Buat keranjang pesanan, pilih tunai atau non-tunai manual, dan cetak struk.",
                        "Tersimpan langsung ke MySQL; pajak dan service charge sementara Rp0.",
                        panelKasir);
                frame.registerWorkspacePage(
                        "antrean",
                        "Antrean",
                        "Ruang kerja / Antrean",
                        "KASIR / POS DESKTOP",
                        "Antrean pesanan",
                        "Pantau pesanan DIPROSES dan serahkan pesanan berstatus SIAP.",
                        "Kasir hanya dapat mengubah status SIAP -> SELESAI.",
                        panelAntrean);
                halamanAwal = "kasir";
            }

            if (penggunaAktif instanceof Koki kokiAktif) {
                panelAntrean = new PanelAntrean(antreanService, kokiAktif);
                frame.registerWorkspacePage(
                        "antrean",
                        "Antrean",
                        "Ruang kerja / Antrean",
                        "DAPUR / POS DESKTOP",
                        "Antrean dapur",
                        "Pantau pesanan DIPROSES dan tandai SIAP setelah selesai dimasak.",
                        "Koki hanya dapat mengubah status DIPROSES -> SIAP.",
                        panelAntrean);
                halamanAwal = "antrean";
            }

            if (penggunaAktif instanceof Admin || penggunaAktif instanceof Kasir) {
                PanelLaporan panelLaporan = new PanelLaporan(laporanService);
                frame.registerWorkspacePage(
                        "laporan",
                        "Laporan",
                        "Ruang kerja / Laporan",
                        "LAPORAN / POS DESKTOP",
                        "Laporan penjualan",
                        "Lihat riwayat, pendapatan LUNAS, dan menu terlaris berdasarkan waktu bayar.",
                        "Ringkasan hanya menghitung pembayaran berstatus LUNAS.",
                        panelLaporan);
                if (halamanAwal == null) {
                    halamanAwal = "laporan";
                }
            }

            frame.showWorkspacePage(halamanAwal);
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

    private static Pengguna tampilkanLogin(PenggunaRepository penggunaRepository) {
        JTextField fieldUsername = new JTextField(16);
        JPasswordField fieldPassword = new JPasswordField(16);
        JPanel form = new JPanel(new GridLayout(0, 1, 0, 6));
        form.add(new JLabel("Username:"));
        form.add(fieldUsername);
        form.add(new JLabel("Password:"));
        form.add(fieldPassword);

        while (true) {
            int pilihan = JOptionPane.showConfirmDialog(
                    null,
                    form,
                    "Login ResJus",
                    JOptionPane.OK_CANCEL_OPTION,
                    JOptionPane.PLAIN_MESSAGE);
            if (pilihan != JOptionPane.OK_OPTION) {
                return null;
            }

            String username = fieldUsername.getText().trim();
            String password = new String(fieldPassword.getPassword());
            if (username.isEmpty() || password.isEmpty()) {
                JOptionPane.showMessageDialog(
                        null,
                        "Username dan password tidak boleh kosong.",
                        "Login Gagal",
                        JOptionPane.WARNING_MESSAGE);
                continue;
            }

            Pengguna pengguna = penggunaRepository.cariByUsername(username);
            if (pengguna != null && pengguna.cekLogin(username, password)) {
                return pengguna;
            }

            JOptionPane.showMessageDialog(
                    null,
                    "Username atau password salah, atau akun tidak aktif.",
                    "Login Gagal",
                    JOptionPane.ERROR_MESSAGE);
            fieldPassword.setText("");
        }
    }
}
