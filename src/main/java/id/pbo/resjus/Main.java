package id.pbo.resjus;

import java.awt.GridLayout;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

import id.pbo.resjus.config.DbConnection;
import id.pbo.resjus.gui.LoginWorkspaceController;
import id.pbo.resjus.gui.MainFrame;
import id.pbo.resjus.repository.KategoriRepository;
import id.pbo.resjus.repository.KategoriRepositoryDatabase;
import id.pbo.resjus.repository.KoneksiDatabase;
import id.pbo.resjus.repository.LaporanRepository;
import id.pbo.resjus.repository.LaporanRepositoryDatabase;
import id.pbo.resjus.repository.MenuRepository;
import id.pbo.resjus.repository.MenuRepositoryDatabase;
import id.pbo.resjus.repository.PenggunaRepository;
import id.pbo.resjus.repository.PenggunaRepositoryJdbc;
import id.pbo.resjus.service.LaporanService;
import id.pbo.resjus.service.PembayaranService;

public class Main {

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> jalankanAplikasi());
    }

    private static void jalankanAplikasi() {
        try {
            // Repository dan service berbasis MySQL (dependency injection).
            PenggunaRepository penggunaRepository =
                    new PenggunaRepositoryJdbc(new KoneksiDatabase());
            Pengguna penggunaAktif = tampilkanLogin(penggunaRepository);
            if (penggunaAktif == null) {
                return;
            }

            MenuRepository menuRepository = new MenuRepositoryDatabase();
            KategoriRepository kategoriRepository = new KategoriRepositoryDatabase();
            LaporanRepository laporanRepository = new LaporanRepositoryDatabase();
            LaporanService laporanService = new LaporanService(laporanRepository);
            PenggunaRepository penggunaRepository =
                    new PenggunaRepositoryJdbc(DbConnection::getConnection);

            MainFrame frame = new MainFrame("ResJus - POS Desktop");
            new LoginWorkspaceController(
                    frame,
                    penggunaRepository,
                    menuRepository,
                    kategoriRepository,
                    laporanService);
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

    private static Pesanan buatPesananPembayaran(
            MenuRepository menuRepository,
            Kasir kasir) {
        List<MenuItem> menu = menuRepository.semuaMenu();
        if (menu.isEmpty()) {
            throw new IllegalStateException(
                    "Belum ada menu tersedia untuk pembayaran.");
        }

        MenuItem menuPertama = menu.stream()
                .filter(MenuItem::isTersedia)
                .filter(item -> item.getStok() > 0)
                .findFirst()
                .orElseThrow(() -> new IllegalStateException(
                        "Tidak ada menu tersedia untuk pembayaran."));

        DetailPesanan detail = new DetailPesanan(menuPertama, 1, null);
        return new Pesanan(
                kasir,
                TipePesanan.DINE_IN,
                "12",
                LocalDateTime.now(),
                new ArrayList<>(List.of(detail)));
    }
}
