package id.pbo.resjus.gui;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Dialog;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Window;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableColumnModel;

import id.pbo.resjus.gui.component.ActionButton;
import id.pbo.resjus.gui.component.AlertBanner;
import id.pbo.resjus.gui.component.AppDialog;
import id.pbo.resjus.gui.component.ContentStatePanel;
import id.pbo.resjus.gui.component.RoundedPanel;
import id.pbo.resjus.gui.component.StyledTable;
import id.pbo.resjus.gui.component.StyledTextField;
import id.pbo.resjus.gui.theme.ResJusTheme;
import id.pbo.resjus.model.KategoriMenu;
import id.pbo.resjus.service.KategoriService;

/**
 * Dialog modal Kelola Kategori yang selaras dengan Design System ResJus.
 */
public class DialogKategori extends javax.swing.JDialog {

    private static final int COL_ID = 0;
    private static final int COL_NAMA = 1;

    private static final String CARD_TABLE = "TABLE";
    private static final String CARD_STATE = "STATE";

    private final KategoriService service;

    private DefaultTableModel modelTabel;
    private StyledTable tabelKategori;
    private CardLayout listCardLayout;
    private JPanel listCardArea;
    private ContentStatePanel statePanel;
    private JLabel labelRingkasanKategori;

    private AlertBanner bannerFeedback;
    private StyledTextField txtNama;

    private ActionButton btnTambah;
    private ActionButton btnSimpan;
    private ActionButton btnHapus;
    private ActionButton btnReset;
    private ActionButton btnTutup;

    private Integer idTerpilih;

    public DialogKategori(
            Window owner,
            KategoriService service) {
        super(
                owner,
                "Kelola kategori",
                Dialog.ModalityType.APPLICATION_MODAL);

        this.service = Objects.requireNonNull(service, "KategoriService tidak boleh null.");

        setDefaultCloseOperation(DISPOSE_ON_CLOSE);

        buatKomponen();
        pasangEvent();
        muatData();
        perbaruiModeForm(false);

        setMinimumSize(new Dimension(560, 500));
        setSize(new Dimension(600, 540));
        setLocationRelativeTo(owner);
    }

    private void buatKomponen() {
        JPanel root = new JPanel(new BorderLayout(0, ResJusTheme.SPACE_16));
        root.setBackground(ResJusTheme.WORKSPACE_BG);
        root.setBorder(ResJusTheme.padding(ResJusTheme.SPACE_24));

        // Header + Banner Feedback
        JPanel panelHeader = new JPanel();
        panelHeader.setOpaque(false);
        panelHeader.setLayout(new BoxLayout(panelHeader, BoxLayout.Y_AXIS));

        JLabel labelJudul = new JLabel("Kelola kategori");
        labelJudul.setFont(ResJusTheme.fontBold(ResJusTheme.FONT_SIZE_SECTION));
        labelJudul.setForeground(ResJusTheme.TEXT_PRIMARY);
        labelJudul.setAlignmentX(LEFT_ALIGNMENT);

        JLabel labelSubjudul = new JLabel("Pilih kategori untuk diubah atau dihapus.");
        labelSubjudul.setFont(ResJusTheme.fontRegular(ResJusTheme.FONT_SIZE_SM));
        labelSubjudul.setForeground(ResJusTheme.TEXT_SECONDARY);
        labelSubjudul.setAlignmentX(LEFT_ALIGNMENT);

        bannerFeedback = new AlertBanner();
        bannerFeedback.setName("bannerKategori");
        bannerFeedback.setAlignmentX(LEFT_ALIGNMENT);
        bannerFeedback.setVisible(false);

        panelHeader.add(labelJudul);
        panelHeader.add(Box.createVerticalStrut(ResJusTheme.SPACE_4));
        panelHeader.add(labelSubjudul);
        panelHeader.add(Box.createVerticalStrut(ResJusTheme.SPACE_12));
        panelHeader.add(bannerFeedback);

        // Card Daftar Kategori
        RoundedPanel listCard = RoundedPanel.createCard(new BorderLayout(0, ResJusTheme.SPACE_12));

        JLabel labelDaftar = new JLabel("Daftar kategori");
        labelDaftar.setFont(ResJusTheme.fontBold(ResJusTheme.FONT_SIZE_BODY));
        labelDaftar.setForeground(ResJusTheme.TEXT_PRIMARY);

        modelTabel = new DefaultTableModel(
                new String[] { "ID", "NAMA KATEGORI" }, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        tabelKategori = new StyledTable(modelTabel);
        tabelKategori.setName("tabelKategori");
        tabelKategori.alignRight(COL_ID);
        TableColumnModel columns = tabelKategori.getColumnModel();
        columns.getColumn(COL_ID).setPreferredWidth(64);
        columns.getColumn(COL_ID).setMaxWidth(84);
        columns.getColumn(COL_NAMA).setPreferredWidth(380);

        JScrollPane scrollTabel = tabelKategori.wrapInScrollPane();
        statePanel = new ContentStatePanel();
        statePanel.setName("statePanelKategori");

        listCardLayout = new CardLayout();
        listCardArea = new JPanel(listCardLayout);
        listCardArea.setOpaque(false);
        listCardArea.add(scrollTabel, CARD_TABLE);
        listCardArea.add(statePanel, CARD_STATE);

        labelRingkasanKategori = new JLabel("0 kategori");
        labelRingkasanKategori.setName("labelRingkasanKategori");
        labelRingkasanKategori.setFont(ResJusTheme.fontRegular(ResJusTheme.FONT_SIZE_SM));
        labelRingkasanKategori.setForeground(ResJusTheme.TEXT_SECONDARY);

        listCard.add(labelDaftar, BorderLayout.NORTH);
        listCard.add(listCardArea, BorderLayout.CENTER);
        listCard.add(labelRingkasanKategori, BorderLayout.SOUTH);

        // Card Form Kategori
        RoundedPanel formCard = RoundedPanel.createCard(new GridBagLayout());

        JLabel labelInput = new JLabel("Nama kategori");
        labelInput.setFont(ResJusTheme.fontBold(ResJusTheme.FONT_SIZE_SM));
        labelInput.setForeground(ResJusTheme.TEXT_PRIMARY);

        txtNama = new StyledTextField(20, "Contoh: Makanan");
        txtNama.setName("txtNama");

        btnTambah = new ActionButton("Tambah", ActionButton.Variant.PRIMARY);
        btnTambah.setName("btnTambah");
        btnSimpan = new ActionButton("Simpan perubahan", ActionButton.Variant.SECONDARY);
        btnSimpan.setName("btnSimpan");
        btnHapus = new ActionButton("Hapus", ActionButton.Variant.DANGER);
        btnHapus.setName("btnHapus");
        btnReset = new ActionButton("Reset", ActionButton.Variant.SECONDARY);
        btnReset.setName("btnReset");

        JPanel panelAksiForm = new JPanel(new FlowLayout(FlowLayout.LEFT, ResJusTheme.SPACE_8, 0));
        panelAksiForm.setOpaque(false);
        panelAksiForm.add(btnTambah);
        panelAksiForm.add(btnSimpan);
        panelAksiForm.add(btnHapus);
        panelAksiForm.add(btnReset);

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.weightx = 1.0;
        gbc.anchor = GridBagConstraints.WEST;

        gbc.gridy = 0;
        gbc.insets = new Insets(0, 0, ResJusTheme.SPACE_4, 0);
        formCard.add(labelInput, gbc);

        gbc.gridy = 1;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(0, 0, ResJusTheme.SPACE_12, 0);
        formCard.add(txtNama, gbc);

        gbc.gridy = 2;
        gbc.insets = new Insets(0, 0, 0, 0);
        formCard.add(panelAksiForm, gbc);

        // Bagian tengah berisi daftar + form
        JPanel panelTengah = new JPanel(new BorderLayout(0, ResJusTheme.SPACE_12));
        panelTengah.setOpaque(false);
        panelTengah.add(listCard, BorderLayout.CENTER);
        panelTengah.add(formCard, BorderLayout.SOUTH);

        // Footer dialog
        btnTutup = new ActionButton("Tutup", ActionButton.Variant.SECONDARY);
        btnTutup.setName("btnTutup");

        JPanel panelFooter = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        panelFooter.setOpaque(false);
        panelFooter.add(btnTutup);

        root.add(panelHeader, BorderLayout.NORTH);
        root.add(panelTengah, BorderLayout.CENTER);
        root.add(panelFooter, BorderLayout.SOUTH);

        setContentPane(root);
    }

    private void pasangEvent() {
        btnTambah.addActionListener(e -> tambahKategori());
        btnSimpan.addActionListener(e -> ubahKategori());
        btnHapus.addActionListener(e -> hapusKategori());
        btnReset.addActionListener(e -> {
            bersihkanForm();
            sembunyikanFeedback();
        });
        btnTutup.addActionListener(e -> dispose());

        txtNama.addActionListener(e -> {
            if (idTerpilih == null) {
                tambahKategori();
            } else {
                ubahKategori();
            }
        });

        tabelKategori.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                onPilihBaris();
            }
        });
    }

    private void onPilihBaris() {
        int baris = tabelKategori.getSelectedRow();
        if (baris < 0) {
            return;
        }

        int modelRow = tabelKategori.convertRowIndexToModel(baris);
        idTerpilih = Integer.parseInt(modelTabel.getValueAt(modelRow, COL_ID).toString());
        txtNama.setText(modelTabel.getValueAt(modelRow, COL_NAMA).toString());
        txtNama.setInvalid(false);
        sembunyikanFeedback();
        perbaruiModeForm(true);
    }

    private void tambahKategori() {
        txtNama.setInvalid(false);
        try {
            service.tambahKategori(txtNama.getText());
            muatData();
            bersihkanForm();
            tampilkanFeedback("Kategori berhasil ditambahkan.", AlertBanner.Type.SUCCESS);
        } catch (IllegalArgumentException ex) {
            txtNama.setInvalid(true);
            tampilkanFeedback(ex.getMessage(), AlertBanner.Type.ERROR);
        } catch (IllegalStateException ex) {
            tampilkanFeedback("Gagal menyimpan kategori: " + ex.getMessage(), AlertBanner.Type.ERROR);
        }
    }

    private void ubahKategori() {
        if (idTerpilih == null) {
            tampilkanFeedback("Pilih kategori yang ingin diubah.", AlertBanner.Type.WARNING);
            return;
        }

        txtNama.setInvalid(false);
        try {
            service.ubahKategori(idTerpilih, txtNama.getText());
            muatData();
            bersihkanForm();
            tampilkanFeedback("Perubahan kategori berhasil disimpan.", AlertBanner.Type.SUCCESS);
        } catch (IllegalArgumentException ex) {
            txtNama.setInvalid(true);
            tampilkanFeedback(ex.getMessage(), AlertBanner.Type.ERROR);
        } catch (IllegalStateException ex) {
            tampilkanFeedback("Gagal memperbarui kategori: " + ex.getMessage(), AlertBanner.Type.ERROR);
        }
    }

    private void hapusKategori() {
        if (idTerpilih == null) {
            tampilkanFeedback("Pilih kategori yang ingin dihapus.", AlertBanner.Type.WARNING);
            return;
        }

        String nama = txtNama.getText().trim();
        String judul = nama.isEmpty()
                ? "Hapus kategori terpilih?"
                : "Hapus kategori \"" + nama + "\"?";

        boolean dikonfirmasi = AppDialog.showConfirmDanger(
                this,
                judul,
                "Konfirmasi penghapusan kategori",
                "Kategori yang masih digunakan oleh menu tidak dapat dihapus.",
                "Kembali",
                "Hapus kategori");

        if (!dikonfirmasi) {
            return;
        }

        try {
            service.hapusKategori(idTerpilih);
            muatData();
            bersihkanForm();
            tampilkanFeedback("Kategori berhasil dihapus.", AlertBanner.Type.SUCCESS);
        } catch (IllegalArgumentException ex) {
            if (ex.getMessage() != null
                    && ex.getMessage().toLowerCase(Locale.ROOT).contains("digunakan oleh menu")) {
                tampilkanFeedback(ex.getMessage(), AlertBanner.Type.ERROR);
                AppDialog.showError(
                        this,
                        "Kategori tidak dapat dihapus",
                        "Kategori masih digunakan",
                        ex.getMessage(),
                        "Pindahkan atau hapus menu pada kategori ini terlebih dahulu.",
                        "Kembali ke kelola kategori");
            } else {
                tampilkanFeedback(ex.getMessage(), AlertBanner.Type.ERROR);
            }
        } catch (IllegalStateException ex) {
            tampilkanFeedback("Gagal menghapus kategori: " + ex.getMessage(), AlertBanner.Type.ERROR);
        }
    }

    public void muatData() {
        try {
            List<KategoriMenu> daftar = service.semuaKategori();
            modelTabel.setRowCount(0);

            for (KategoriMenu kategori : daftar) {
                modelTabel.addRow(new Object[] {
                        kategori.getIdKategori(),
                        kategori.getNamaKategori()
                });
            }

            labelRingkasanKategori.setText(daftar.size() + " kategori terdaftar");

            if (daftar.isEmpty()) {
                statePanel.showEmpty(
                        "Belum ada kategori",
                        "Tambahkan kategori baru melalui form di bawah.");
                listCardLayout.show(listCardArea, CARD_STATE);
            } else {
                listCardLayout.show(listCardArea, CARD_TABLE);
            }
        } catch (RuntimeException ex) {
            modelTabel.setRowCount(0);
            labelRingkasanKategori.setText("Gagal memuat data kategori");
            statePanel.showError(
                    "Daftar kategori tidak dapat dimuat",
                    ex.getMessage(),
                    this::muatData);
            listCardLayout.show(listCardArea, CARD_STATE);
        }
    }

    private void bersihkanForm() {
        idTerpilih = null;
        txtNama.setText("");
        txtNama.setInvalid(false);
        tabelKategori.clearSelection();
        perbaruiModeForm(false);
    }

    private void perbaruiModeForm(boolean modeEdit) {
        btnTambah.setEnabled(!modeEdit);
        btnTambah.setVariant(modeEdit ? ActionButton.Variant.SECONDARY : ActionButton.Variant.PRIMARY);

        btnSimpan.setEnabled(modeEdit);
        btnSimpan.setVariant(modeEdit ? ActionButton.Variant.PRIMARY : ActionButton.Variant.SECONDARY);

        btnHapus.setEnabled(modeEdit);
    }

    private void tampilkanFeedback(String pesan, AlertBanner.Type type) {
        bannerFeedback.setAlert(pesan, type);
        bannerFeedback.setVisible(true);
        getContentPane().revalidate();
        getContentPane().repaint();
    }

    private void sembunyikanFeedback() {
        bannerFeedback.setVisible(false);
        getContentPane().revalidate();
        getContentPane().repaint();
    }

    public StyledTable getTabelKategori() {
        return tabelKategori;
    }
}
