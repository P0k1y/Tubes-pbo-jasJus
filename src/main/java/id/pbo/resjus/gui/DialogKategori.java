
package id.pbo.resjus.gui;

import id.pbo.resjus.model.KategoriMenu;
import id.pbo.resjus.repository.KategoriRepository;
import id.pbo.resjus.repository.MenuRepository;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;

public class DialogKategori extends JDialog {

    private final KategoriRepository kategoriRepo;
    private final MenuRepository menuRepo;

    private final DefaultTableModel modelTabel;
    private final JTable tabelKategori;
    private final JTextField txtNama;

    public DialogKategori(
            Window owner,
            MenuRepository menuRepo,
            KategoriRepository kategoriRepo) {
        super(owner, "Kelola Kategori", Dialog.ModalityType.APPLICATION_MODAL);

        this.menuRepo = menuRepo;
        this.kategoriRepo = kategoriRepo;

        setLayout(new BorderLayout(8, 8));
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);

        modelTabel = new DefaultTableModel(
                new String[] { "ID", "Nama Kategori" }, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        tabelKategori = new JTable(modelTabel);
        tabelKategori.setSelectionMode(
                ListSelectionModel.SINGLE_SELECTION);

        txtNama = new JTextField();

        buatKomponen();
        pasangEvent();
        muatData();

        setMinimumSize(new Dimension(500, 380));
        pack();
        setLocationRelativeTo(owner);
    }

    private void buatKomponen() {
        JPanel panelAtas = new JPanel(new BorderLayout(8, 8));
        panelAtas.setBorder(
                BorderFactory.createEmptyBorder(10, 10, 0, 10));

        panelAtas.add(
                new JLabel("Daftar Kategori Menu"),
                BorderLayout.NORTH);

        panelAtas.add(
                new JScrollPane(tabelKategori),
                BorderLayout.CENTER);

        JPanel panelForm = new JPanel(new BorderLayout(8, 8));
        panelForm.setBorder(
                BorderFactory.createTitledBorder("Form Kategori"));

        panelForm.add(
                new JLabel("Nama Kategori"),
                BorderLayout.WEST);

        panelForm.add(txtNama, BorderLayout.CENTER);

        JButton btnTambah = new JButton("Tambah");
        JButton btnUbah = new JButton("Ubah");
        JButton btnHapus = new JButton("Hapus");
        JButton btnBersihkan = new JButton("Bersihkan");
        JButton btnTutup = new JButton("Tutup");

        JPanel panelTombol = new JPanel(
                new FlowLayout(FlowLayout.CENTER));

        panelTombol.add(btnTambah);
        panelTombol.add(btnUbah);
        panelTombol.add(btnHapus);
        panelTombol.add(btnBersihkan);
        panelTombol.add(btnTutup);

        JPanel panelBawah = new JPanel(new BorderLayout(8, 8));
        panelBawah.setBorder(
                BorderFactory.createEmptyBorder(0, 10, 10, 10));

        panelBawah.add(panelForm, BorderLayout.CENTER);
        panelBawah.add(panelTombol, BorderLayout.SOUTH);

        add(panelAtas, BorderLayout.CENTER);
        add(panelBawah, BorderLayout.SOUTH);

        btnTambah.addActionListener(e -> tambahKategori());
        btnUbah.addActionListener(e -> ubahKategori());
        btnHapus.addActionListener(e -> hapusKategori());
        btnBersihkan.addActionListener(e -> bersihkanForm());
        btnTutup.addActionListener(e -> dispose());
    }

    private void pasangEvent() {
        tabelKategori.getSelectionModel()
                .addListSelectionListener(e -> {
                    if (!e.getValueIsAdjusting()) {
                        int baris = tabelKategori.getSelectedRow();

                        if (baris >= 0) {
                            int modelRow = tabelKategori.convertRowIndexToModel(baris);

                            txtNama.setText(
                                    modelTabel.getValueAt(modelRow, 1)
                                            .toString());
                        }
                    }
                });
    }

    private void tambahKategori() {
        try {
            KategoriMenu kategori = kategoriRepo.simpan(txtNama.getText());

            muatData();
            bersihkanForm();

            JOptionPane.showMessageDialog(
                    this,
                    "Kategori berhasil ditambahkan: "
                            + kategori.getNamaKategori());

        } catch (IllegalArgumentException ex) {
            tampilkanError(ex.getMessage());
        }
    }

    private void ubahKategori() {
        Integer id = ambilIdTerpilih();

        if (id == null) {
            tampilkanError("Pilih kategori yang ingin diubah.");
            return;
        }

        try {
            KategoriMenu kategoriBaru = new KategoriMenu(id, txtNama.getText());

            kategoriRepo.perbarui(kategoriBaru);

            muatData();
            bersihkanForm();

            JOptionPane.showMessageDialog(
                    this,
                    "Kategori berhasil diperbarui.");

        } catch (IllegalArgumentException ex) {
            tampilkanError(ex.getMessage());
        }
    }

    private void hapusKategori() {
        Integer id = ambilIdTerpilih();

        if (id == null) {
            tampilkanError("Pilih kategori yang ingin dihapus.");
            return;
        }

        boolean sedangDigunakan = menuRepo.semuaMenu()
                .stream()
                .anyMatch(menu -> menu.getKategori() != null
                        && menu.getKategori().getIdKategori() == id);

        if (sedangDigunakan) {
            tampilkanError(
                    "Kategori tidak dapat dihapus karena masih digunakan oleh menu.");
            return;
        }

        int pilihan = JOptionPane.showConfirmDialog(
                this,
                "Apakah kamu yakin ingin menghapus kategori ini?",
                "Konfirmasi Hapus",
                JOptionPane.YES_NO_OPTION);

        if (pilihan != JOptionPane.YES_OPTION) {
            return;
        }

        try {
            kategoriRepo.hapus(id);

            muatData();
            bersihkanForm();

            JOptionPane.showMessageDialog(
                    this,
                    "Kategori berhasil dihapus.");

        } catch (IllegalArgumentException ex) {
            tampilkanError(ex.getMessage());
        }
    }

    private Integer ambilIdTerpilih() {
        int baris = tabelKategori.getSelectedRow();

        if (baris < 0) {
            return null;
        }

        int modelRow = tabelKategori.convertRowIndexToModel(baris);

        return Integer.parseInt(
                modelTabel.getValueAt(modelRow, 0).toString());
    }

    private void muatData() {
        modelTabel.setRowCount(0);

        for (KategoriMenu kategori : kategoriRepo.semuaKategori()) {
            modelTabel.addRow(new Object[] {
                    kategori.getIdKategori(),
                    kategori.getNamaKategori()
            });
        }
    }

    private void bersihkanForm() {
        txtNama.setText("");
        tabelKategori.clearSelection();
    }

    private void tampilkanError(String pesan) {
        JOptionPane.showMessageDialog(
                this,
                pesan,
                "Peringatan",
                JOptionPane.WARNING_MESSAGE);
    }
}
