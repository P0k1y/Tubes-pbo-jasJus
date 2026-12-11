package id.pbo.resjus.gui;

import id.pbo.resjus.model.KategoriMenu;
import id.pbo.resjus.model.MenuItem;
import id.pbo.resjus.repository.MenuRepository;
import id.pbo.resjus.service.KategoriService;
import id.pbo.resjus.service.MenuService;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.math.BigDecimal;
import java.util.Objects;

import id.pbo.resjus.repository.KategoriRepository;
import id.pbo.resjus.repository.KategoriRepositoryMemori;

public class PanelMenu extends JPanel {
    private final MenuRepository repo;

    private final KategoriRepository kategoriRepo;
    private final KategoriService kategoriService;
    private final MenuService menuService;
    private JButton btnKelolaKategori;

    private JTable tabelMenu;
    private DefaultTableModel modelTabel;

    private JTextField txtKode;
    private JTextField txtNama;
    private JTextField txtHarga;
    private JTextField txtStok;
    private JTextField txtCari;

    private JComboBox<KategoriMenu> cmbKategori;
    private JCheckBox chkTersedia;

    private JButton btnCari;
    private JButton btnTambah;
    private JButton btnUbah;
    private JButton btnHapus;
    private JButton btnBersihkan;

    public PanelMenu(MenuRepository repo) {
        this(repo, buatKategoriDefault());
    }

    public PanelMenu(
            MenuRepository repo,
            KategoriRepository kategoriRepo) {
        this.repo = Objects.requireNonNull(repo);
        this.kategoriRepo = Objects.requireNonNull(kategoriRepo);

        this.kategoriService = new KategoriService(
                this.kategoriRepo,
                this.repo);
        this.menuService = new MenuService(
                this.repo,
                this.kategoriRepo);

        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        buatKomponen();
        pasangEvent();
        muatData();
    }

    private static KategoriRepository buatKategoriDefault() {
        KategoriRepositoryMemori repository = new KategoriRepositoryMemori();

        repository.simpan("Makanan");
        repository.simpan("Minuman");

        return repository;
    }

    private void buatKomponen() {
        // Panel pencarian
        txtCari = new JTextField(20);
        btnCari = new JButton("Cari");

        JPanel panelCari = new JPanel(new FlowLayout(FlowLayout.LEFT));
        panelCari.add(new JLabel("Cari menu:"));
        panelCari.add(txtCari);
        panelCari.add(btnCari);

        add(panelCari, BorderLayout.NORTH);

        // Tabel menu
        modelTabel = new DefaultTableModel(
                new String[] {
                        "ID", "Kode", "Nama",
                        "Kategori", "Harga", "Stok", "Tersedia"
                }, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        tabelMenu = new JTable(modelTabel);
        tabelMenu.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        add(new JScrollPane(tabelMenu), BorderLayout.CENTER);

        // Form menu
        txtKode = new JTextField();
        txtNama = new JTextField();
        txtHarga = new JTextField();
        txtStok = new JTextField();

        cmbKategori = new JComboBox<>();
        muatKategoriCombo();

        chkTersedia = new JCheckBox("Tersedia", true);

        JPanel panelForm = new JPanel(new GridLayout(0, 4, 8, 8));
        panelForm.setBorder(
                BorderFactory.createTitledBorder("Form Data Menu"));

        panelForm.add(new JLabel("Kode Menu"));
        panelForm.add(txtKode);

        panelForm.add(new JLabel("Nama Menu"));
        panelForm.add(txtNama);

        panelForm.add(new JLabel("Kategori"));
        panelForm.add(cmbKategori);

        panelForm.add(new JLabel("Harga"));
        panelForm.add(txtHarga);

        panelForm.add(new JLabel("Stok"));
        panelForm.add(txtStok);

        panelForm.add(new JLabel("Ketersediaan"));
        panelForm.add(chkTersedia);

        // Tombol
        btnTambah = new JButton("Tambah");
        btnKelolaKategori = new JButton("Kelola Kategori");
        btnUbah = new JButton("Ubah");
        btnHapus = new JButton("Hapus");
        btnBersihkan = new JButton("Bersihkan");

        JPanel panelTombol = new JPanel(
                new FlowLayout(FlowLayout.CENTER));

        panelTombol.add(btnTambah);
        panelTombol.add(btnUbah);
        panelTombol.add(btnHapus);
        panelTombol.add(btnBersihkan);
        panelTombol.add(btnKelolaKategori);

        JPanel panelBawah = new JPanel(new BorderLayout(8, 8));
        panelBawah.add(panelForm, BorderLayout.CENTER);
        panelBawah.add(panelTombol, BorderLayout.SOUTH);

        add(panelBawah, BorderLayout.SOUTH);
    }

    private void pasangEvent() {
        btnTambah.addActionListener(e -> onTambah());
        btnUbah.addActionListener(e -> onUbah());
        btnHapus.addActionListener(e -> onHapus());
        btnBersihkan.addActionListener(e -> bersihkanForm());
        btnKelolaKategori.addActionListener(e -> onKelolaKategori());

        btnCari.addActionListener(e -> onCari());

        txtCari.addActionListener(e -> onCari());

        tabelMenu.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                onPilihBaris();
            }
        });
    }

    private MenuItem ambilMenuDariForm(int id) {
        String kode = txtKode.getText().trim();
        String nama = txtNama.getText().trim();
        String hargaText = txtHarga.getText().trim();
        String stokText = txtStok.getText().trim();

        if (kode.isEmpty() || nama.isEmpty()
                || hargaText.isEmpty() || stokText.isEmpty()) {
            throw new IllegalArgumentException(
                    "Semua kolom wajib diisi");
        }

        BigDecimal harga = new BigDecimal(
                hargaText.replace(",", "."));

        int stok = Integer.parseInt(stokText);

        KategoriMenu kategori = (KategoriMenu) cmbKategori.getSelectedItem();

        return new MenuItem(
                id,
                kode,
                nama,
                kategori,
                harga,
                stok,
                chkTersedia.isSelected());
    }

    private int buatIdBaru() {
        return repo.semuaMenu()
                .stream()
                .mapToInt(MenuItem::getIdMenu)
                .max()
                .orElse(0) + 1;
    }

    private void onTambah() {
        try {
            KategoriMenu kategori = (KategoriMenu) cmbKategori.getSelectedItem();

            if (kategori == null) {
                throw new IllegalArgumentException(
                        "Silakan pilih kategori menu.");
            }

            menuService.tambahMenu(
                    txtKode.getText(),
                    txtNama.getText(),
                    kategori.getIdKategori(),
                    new BigDecimal(txtHarga.getText().trim().replace(",", ".")),
                    Integer.parseInt(txtStok.getText().trim()),
                    chkTersedia.isSelected());

            muatData();
            bersihkanForm();

            JOptionPane.showMessageDialog(
                    this,
                    "Menu berhasil ditambahkan.");

        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(
                    this,
                    "Harga harus berupa angka dan stok harus berupa bilangan bulat.",
                    "Input tidak valid",
                    JOptionPane.WARNING_MESSAGE);

        } catch (IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(
                    this,
                    ex.getMessage(),
                    "Gagal menambahkan menu",
                    JOptionPane.WARNING_MESSAGE);
        }
    }

    private void onUbah() {
        int baris = tabelMenu.getSelectedRow();

        if (baris < 0) {
            JOptionPane.showMessageDialog(
                    this,
                    "Pilih menu yang ingin diubah.");
            return;
        }

        try {
            int modelRow = tabelMenu.convertRowIndexToModel(baris);

            String kodeLama = modelTabel.getValueAt(
                    modelRow, 1).toString();

            KategoriMenu kategori = (KategoriMenu) cmbKategori.getSelectedItem();

            if (kategori == null) {
                throw new IllegalArgumentException(
                        "Silakan pilih kategori menu.");
            }

            menuService.ubahMenu(
                    kodeLama,
                    txtNama.getText(),
                    kategori.getIdKategori(),
                    new BigDecimal(txtHarga.getText().trim().replace(",", ".")),
                    Integer.parseInt(txtStok.getText().trim()),
                    chkTersedia.isSelected());

            muatData();
            bersihkanForm();

            JOptionPane.showMessageDialog(
                    this,
                    "Menu berhasil diperbarui.");

        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(
                    this,
                    "Harga atau stok tidak valid.");

        } catch (IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(
                    this,
                    ex.getMessage());
        }
    }

    private void onHapus() {
        int baris = tabelMenu.getSelectedRow();

        if (baris < 0) {
            JOptionPane.showMessageDialog(
                    this,
                    "Pilih menu yang ingin dihapus.");
            return;
        }

        int pilihan = JOptionPane.showConfirmDialog(
                this,
                "Apakah kamu yakin ingin menghapus menu ini?",
                "Konfirmasi Hapus",
                JOptionPane.YES_NO_OPTION);

        if (pilihan != JOptionPane.YES_OPTION) {
            return;
        }

        try {
            int modelRow = tabelMenu.convertRowIndexToModel(baris);

            String kode = modelTabel.getValueAt(
                    modelRow, 1).toString();

            menuService.hapusMenu(kode);

            muatData();
            bersihkanForm();

            JOptionPane.showMessageDialog(
                    this,
                    "Menu berhasil dihapus.");

        } catch (IllegalArgumentException e) {
            JOptionPane.showMessageDialog(
                    this,
                    e.getMessage());
        }
    }

    private void onCari() {
        String kataKunci = txtCari.getText().trim();

        modelTabel.setRowCount(0);

        for (MenuItem menu : menuService.cariMenu(kataKunci)) {
            tambahBaris(menu);
        }
    }

    private void onPilihBaris() {
        int baris = tabelMenu.getSelectedRow();

        if (baris < 0) {
            return;
        }

        int modelRow = tabelMenu.convertRowIndexToModel(baris);

        String kode = modelTabel.getValueAt(
                modelRow, 1).toString();

        MenuItem menu = menuService.cariKode(kode);

        if (menu == null) {
            return;
        }

        txtKode.setText(menu.getKodeMenu());
        txtNama.setText(menu.getNama());
        txtHarga.setText(menu.getHarga().toPlainString());
        txtStok.setText(String.valueOf(menu.getStok()));

        chkTersedia.setSelected(menu.isTersedia());

        pilihKategori(menu.getKategori());

        txtKode.setEditable(false);
    }

    private void pilihKategori(KategoriMenu kategori) {
        for (int i = 0; i < cmbKategori.getItemCount(); i++) {
            KategoriMenu item = cmbKategori.getItemAt(i);

            if (item.getIdKategori() == kategori.getIdKategori()) {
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
        if (cmbKategori.getItemCount() > 0) {
            cmbKategori.setSelectedIndex(0);
        } else {
            cmbKategori.setSelectedIndex(-1);
        }

        txtKode.setEditable(true);

        tabelMenu.clearSelection();
    }

    private void tambahBaris(MenuItem menu) {
        modelTabel.addRow(new Object[] {
                menu.getIdMenu(),
                menu.getKodeMenu(),
                menu.getNama(),
                menu.getKategori().getNamaKategori(),
                menu.getHarga(),
                menu.getStok(),
                menu.isTersedia() ? "Ya" : "Tidak"
        });
    }

    public void muatData() {
        modelTabel.setRowCount(0);

        for (MenuItem menu : menuService.semuaMenu()) {
            tambahBaris(menu);
        }
    }

    private void onKelolaKategori() {
        DialogKategori dialog = new DialogKategori(
                SwingUtilities.getWindowAncestor(this),
                kategoriService);

        dialog.setVisible(true);

        muatKategoriCombo();
        muatData();
    }

    private void muatKategoriCombo() {
        Integer idTerpilih = null;

        Object pilihan = cmbKategori.getSelectedItem();

        if (pilihan instanceof KategoriMenu kategori) {
            idTerpilih = kategori.getIdKategori();
        }

        cmbKategori.removeAllItems();

        KategoriMenu kategoriTerpilih = null;

        for (KategoriMenu kategori : kategoriRepo.semuaKategori()) {
            cmbKategori.addItem(kategori);

            if (idTerpilih != null
                    && kategori.getIdKategori() == idTerpilih) {
                kategoriTerpilih = kategori;
            }
        }

        if (kategoriTerpilih != null) {
            cmbKategori.setSelectedItem(kategoriTerpilih);
        } else if (cmbKategori.getItemCount() > 0) {
            cmbKategori.setSelectedIndex(0);
        }
    }
}