package id.pbo.resjus.gui;

import java.math.BigDecimal;
import javax.swing.JFrame;
import javax.swing.SwingUtilities;

import id.pbo.resjus.model.KategoriMenu;
import id.pbo.resjus.model.MenuItem;
import id.pbo.resjus.repository.MenuRepository;
import id.pbo.resjus.repository.MenuRepositoryMemori;

public class TesPanel {
    public static void main(String[] args) {
        MenuRepository repo = new MenuRepositoryMemori();
        KategoriMenu makanan = new KategoriMenu(1, "Makanan");
        KategoriMenu minuman = new KategoriMenu(2, "Minuman");
        repo.simpan(new MenuItem(1, "M001", "Nasi Goreng", makanan, new BigDecimal("25000"), 10, true));
        repo.simpan(new MenuItem(2, "D001", "Es Teh", minuman, new BigDecimal("8000"), 20, true));

        SwingUtilities.invokeLater(() -> {
            JFrame f = new JFrame("Tes PanelMenu");
            f.add(new PanelMenu(repo));
            f.setSize(800, 500);
            f.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            f.setLocationRelativeTo(null);
            f.setVisible(true);
        });
    }
}