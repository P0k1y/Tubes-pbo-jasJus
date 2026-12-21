package id.pbo.resjus;

import javax.swing.JFrame;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;

import java.awt.Dimension;

import id.pbo.resjus.gui.PanelMenu;
import id.pbo.resjus.repository.MenuRepository;
import id.pbo.resjus.repository.MenuRepositoryDatabase;
import id.pbo.resjus.repository.KategoriRepository;
import id.pbo.resjus.repository.KategoriRepositoryDatabase;

public class Main {

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> jalankanAplikasi());
    }

    private static void jalankanAplikasi() {
        try {
            // Repository yang menggunakan database.
            MenuRepository menuRepository = new MenuRepositoryDatabase();

            KategoriRepository kategoriRepository = new KategoriRepositoryDatabase();

            // Membuat panel dengan repository database.
            PanelMenu panelMenu = new PanelMenu(
                    menuRepository,
                    kategoriRepository);

            // Membuat jendela aplikasi.
            JFrame frame = new JFrame("ResJus - Data Master");

            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setContentPane(panelMenu);
            frame.setMinimumSize(new Dimension(700, 500));
            frame.setSize(900, 600);
            frame.setLocationRelativeTo(null);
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
