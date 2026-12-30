package id.pbo.resjus;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;

import id.pbo.resjus.gui.LoginWorkspaceController;
import id.pbo.resjus.gui.MainFrame;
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
            // Seluruh repository dan service berbasis MySQL disiapkan sekali di entry point.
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
            PenggunaRepository penggunaRepository =
                    new PenggunaRepositoryJdbc(koneksi);

            MainFrame frame = new MainFrame("ResJus - POS Desktop");
            new LoginWorkspaceController(
                    frame,
                    penggunaRepository,
                    menuRepository,
                    kategoriRepository,
                    laporanService,
                    pembayaranService,
                    antreanService);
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
