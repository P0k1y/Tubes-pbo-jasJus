package id.pbo.resjus.gui;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;

import id.pbo.resjus.model.KategoriMenu;
import id.pbo.resjus.model.MenuItem;
import id.pbo.resjus.repository.MenuRepository;

import java.math.BigDecimal;
import javax.swing.JOptionPane;

public class PanelMenu extends JPanel {
    private JTable tabelMenu;
    private DefaultTableModel modelTabel;
    private JTextField txtKode, txtNama, txtHarga, txtStok, txtCari;
    private JComboBox<KategoriMenu> cmbKategori;
    private JCheckBox chkTersedia;
    private JButton btnCari, btnTambah, btnUbah, btnHapus, btnBersihkan;
    private MenuRepository repo;

    public PanelMenu(MenuRepository repo) {
        this.repo = repo;
        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        // ===== NORTH: pencarian =====
        txtCari = new JTextField(20);
        btnCari = new JButton("Cari");
        JPanel panelCari = new JPanel(new FlowLayout(FlowLayout.LEFT));
        panelCari.add(new JLabel("Cari:"));
        panelCari.add(txtCari);
        panelCari.add(btnCari);
        add(panelCari, BorderLayout.NORTH);

        tabelMenu.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                onPilihBaris();
            }
        });

        // ===== CENTER: tabel =====
        modelTabel = new DefaultTableModel(
                new String[] { "Kode", "Nama", "Kategori", "Harga", "Stok", "Tersedia" }, 0) {
            @Override
            public boolean isCellEditable(int row, int col) {
                return false;
            }
        };
        tabelMenu = new JTable(modelTabel);
        add(new JScrollPane(tabelMenu), BorderLayout.CENTER);

        // ===== SOUTH: form + tombol =====
        txtKode = new JTextField();
        txtNama = new JTextField();
        txtHarga = new JTextField();
        txtStok = new JTextField();
        chkTersedia = new JCheckBox("Tersedia", true);

        cmbKategori = new JComboBox<>();
        cmbKategori.addItem(new KategoriMenu(1, "Makanan")); // sementara
        cmbKategori.addItem(new KategoriMenu(2, "Minuman")); // sementara

        JPanel panelForm = new JPanel(new GridLayout(3, 4, 8, 8));
        panelForm.add(new JLabel("Kode"));
        panelForm.add(txtKode);
        panelForm.add(new JLabel("Nama"));
        panelForm.add(txtNama);
        panelForm.add(new JLabel("Kategori"));
        panelForm.add(cmbKategori);
        panelForm.add(new JLabel("Harga"));
        panelForm.add(txtHarga);
        panelForm.add(new JLabel("Stok"));
        panelForm.add(txtStok);
        panelForm.add(new JLabel(""));
        panelForm.add(chkTersedia);

        btnTambah = new JButton("Tambah");
        btnUbah = new JButton("Ubah");
        btnHapus = new JButton("Hapus");
        btnBersihkan = new JButton("Bersihkan");
        JPanel panelTombol = new JPanel(new FlowLayout(FlowLayout.CENTER));
        panelTombol.add(btnTambah);
        panelTombol.add(btnUbah);
        panelTombol.add(btnHapus);
        panelTombol.add(btnBersihkan);

        JPanel panelBawah = new JPanel(new BorderLayout(8, 8));
        panelBawah.add(panelForm, BorderLayout.CENTER);
        panelBawah.add(panelTombol, BorderLayout.SOUTH);
        add(panelBawah, BorderLayout.SOUTH);

        btnBersihkan.addActionListener(e -> bersihkanForm());

        btnBersihkan.addActionListener(e -> bersihkanForm());
        btnTambah.addActionListener(e -> onTambah());

        muatData(); // paling akhir
    }

    private void onPilihBaris() {
        int baris = tabelMenu.getSelectedRow();
        if (baris < 0)
            return;

        String kode = modelTabel.getValueAt(baris, 0).toString();
        MenuItem m = repo.cariKode(kode);
        if (m == null)
            return;

        txtKode.setText(m.getKodeMenu());
        txtNama.setText(m.getNama());
        txtHarga.setText(m.getHarga().toPlainString());
        txtStok.setText(String.valueOf(m.getStok()));
        chkTersedia.setSelected(m.isTersedia());
        pilihKategori(m.getKategori());
        txtKode.setEditable(false);
    }

    private void pilihKategori(KategoriMenu k) {
        for (int i = 0; i < cmbKategori.getItemCount(); i++) {
            if (cmbKategori.getItemAt(i).getIdKategori() == k.getIdKategori()) {
                cmbKategori.setSelectedIndex(i);
                return;
            }
        }
    }

    private void bersihkanForm() {
        txtKode.setText("");
        txtNama.setText("");
        txtHarga.setText("");
        txtStok.setText("");
        chkTersedia.setSelected(true);
        if (cmbKategori.getItemCount() > 0)
            cmbKategori.setSelectedIndex(0);
        txtKode.setEditable(true);
        tabelMenu.clearSelection();
    }

    public void muatData() {
        modelTabel.setRowCount(0);

        for (MenuItem m : repo.semuaMenu()) {
            modelTabel.addRow(new Object[] {
                    m.getKodeMenu(),
                    m.getNama(),
                    m.getKategori().getNamaKategori(),
                    m.getHarga(),
                    m.getStok(),
                    m.isTersedia() ? "Ya" : "Tidak"
            });
        }
    }
}