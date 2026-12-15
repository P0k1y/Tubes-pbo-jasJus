package id.pbo.resjus.gui;

import java.math.BigDecimal;

import javax.swing.JFrame;
import javax.swing.SwingUtilities;

import id.pbo.resjus.model.KategoriMenu;
import id.pbo.resjus.model.MenuItem;
import id.pbo.resjus.repository.KategoriRepository;
import id.pbo.resjus.repository.KategoriRepositoryMemori;
import id.pbo.resjus.repository.MenuRepository;
import id.pbo.resjus.repository.MenuRepositoryMemori;

public class TesPanel {

    public static void main(String[] args) {

        // Repository kategori digunakan bersama.
        KategoriRepository kategoriRepo = new KategoriRepositoryMemori();

        // Tambahkan kategori awal.
        KategoriMenu makanan = kategoriRepo.simpan("Makanan");

        KategoriMenu minuman = kategoriRepo.simpan("Minuman");

        // Repository menu.
        MenuRepository menuRepo = new MenuRepositoryMemori();

        // Tambahkan data menu percobaan.
        menuRepo.simpan(new MenuItem(
                1,
                "M001",
                "Nasi Goreng",
                makanan,
                new BigDecimal("25000"),
                10,
                true));

        menuRepo.simpan(new MenuItem(
                2,
                "D001",
                "Es Teh",
                minuman,
                new BigDecimal("8000"),
                20,
                true));

        // Tampilkan GUI.
        SwingUtilities.invokeLater(() -> {
            JFrame frame = new JFrame("ResJus - Data Master");

            frame.add(new PanelMenu(menuRepo, kategoriRepo));

            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setMinimumSize(new java.awt.Dimension(700, 500));
            frame.pack();
            frame.setSize(900, 600);
            frame.setLocationRelativeTo(null);
            frame.setVisible(true);
        });
    }
}
