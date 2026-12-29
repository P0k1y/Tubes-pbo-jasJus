package id.pbo.resjus;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;

import id.pbo.resjus.config.DbConnection;
import id.pbo.resjus.gui.LoginWorkspaceController;
import id.pbo.resjus.gui.MainFrame;
import id.pbo.resjus.repository.KategoriRepository;
import id.pbo.resjus.repository.KategoriRepositoryDatabase;
import id.pbo.resjus.repository.LaporanRepository;
import id.pbo.resjus.repository.LaporanRepositoryDatabase;
import id.pbo.resjus.repository.MenuRepository;
import id.pbo.resjus.repository.MenuRepositoryDatabase;
import id.pbo.resjus.repository.PenggunaRepository;
import id.pbo.resjus.repository.PenggunaRepositoryJdbc;
import id.pbo.resjus.service.LaporanService;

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
}
