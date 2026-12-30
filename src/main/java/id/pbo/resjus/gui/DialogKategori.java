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
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingWorker;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableColumnModel;
import javax.swing.JTable;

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
    private SwingWorker<?, ?> workerAktif;
    private boolean operasiAktif;
    private boolean dialogDibuang;

    public DialogKategori(
            Window owner,
            KategoriService service) {
        super(
                owner,
                "Kelola kategori",
                Dialog.ModalityType.APPLICATION_MODAL);

        this.service = Objects.requireNonNull(service, "KategoriService tidak boleh null.");

        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent event) {
                tutupDialog();
            }
        });

        buatKomponen();
        pasangEvent();
        perbaruiModeForm(false);
        muatData();

        setMinimumSize(new Dimension(560, 620));
        setSize(new Dimension(600, 680));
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

        tabelKategori.setAutoResizeMode(JTable.AUTO_RESIZE_LAST_COLUMN);

        columns.getColumn(COL_ID).setMinWidth(48);
        columns.getColumn(COL_ID).setPreferredWidth(64);
        columns.getColumn(COL_ID).setMaxWidth(76);

        columns.getColumn(COL_NAMA).setMinWidth(120);
        columns.getColumn(COL_NAMA).setPreferredWidth(260);

        JScrollPane scrollTabel = tabelKategori.wrapInScrollPane();

        scrollTabel.setHorizontalScrollBarPolicy(
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);

        scrollTabel.setVerticalScrollBarPolicy(
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);

        scrollTabel.getVerticalScrollBar().setUnitIncrement(16);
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
        btnTutup.addActionListener(e -> tutupDialog());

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
        if (operasiAktif || dialogDibuang) {
            return;
        }

        txtNama.setInvalid(false);
        String nama = txtNama.getText();
        jalankanMutasi(
                "Menambahkan kategori...",
                "Kategori berhasil ditambahkan.",
                () -> service.tambahKategori(nama),
                this::tanganiErrorTambah);
    }

    private void ubahKategori() {
        if (operasiAktif || dialogDibuang) {
            return;
        }
        if (idTerpilih == null) {
            tampilkanFeedback("Pilih kategori yang ingin diubah.", AlertBanner.Type.WARNING);
            return;
        }

        txtNama.setInvalid(false);
        int id = idTerpilih;
        String nama = txtNama.getText();
        jalankanMutasi(
                "Memperbarui kategori...",
                "Perubahan kategori berhasil disimpan.",
                () -> service.ubahKategori(id, nama),
                this::tanganiErrorUbah);
    }

    private void hapusKategori() {
        if (operasiAktif || dialogDibuang) {
            return;
        }
        if (idTerpilih == null) {
            tampilkanFeedback("Pilih kategori yang ingin dihapus.", AlertBanner.Type.WARNING);
            return;
        }

        int id = idTerpilih;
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

        jalankanMutasi(
                "Menghapus kategori...",
                "Kategori berhasil dihapus.",
                () -> service.hapusKategori(id),
                this::tanganiErrorHapus);
    }

    public void muatData() {
        if (operasiAktif || dialogDibuang) {
            return;
        }

        mulaiPemuatan("Memuat daftar kategori...");
    }

    private void mulaiPemuatan(String pesanMemuat) {
        mulaiOperasi(pesanMemuat);
        SwingWorker<List<KategoriMenu>, Void> worker = new SwingWorker<>() {
            @Override
            protected List<KategoriMenu> doInBackground() {
                return service.semuaKategori();
            }

            @Override
            protected void done() {
                try {
                    if (dialogDibuang) {
                        return;
                    }
                    tampilkanDataKategori(get());
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    if (!dialogDibuang) {
                        tampilkanErrorMuat("Pemuatan kategori terinterupsi.");
                    }
                } catch (ExecutionException exception) {
                    if (!dialogDibuang) {
                        tampilkanErrorMuat(pesanError(exception.getCause()));
                    }
                } finally {
                    selesaikanWorker(this);
                }
            }
        };
        jalankanWorker(worker);
    }

    private void jalankanMutasi(
            String pesanMemuat,
            String pesanSukses,
            Runnable operasi,
            Consumer<Throwable> penanganError) {
        mulaiOperasi(pesanMemuat);
        SwingWorker<HasilMutasi, Void> worker = new SwingWorker<>() {
            @Override
            protected HasilMutasi doInBackground() {
                operasi.run();
                try {
                    return new HasilMutasi(service.semuaKategori(), null);
                } catch (RuntimeException exception) {
                    return new HasilMutasi(null, exception);
                }
            }

            @Override
            protected void done() {
                try {
                    if (dialogDibuang) {
                        return;
                    }

                    HasilMutasi hasil = get();
                    bersihkanForm();
                    if (hasil.errorMuat != null) {
                        tampilkanErrorMuat(
                                "Operasi berhasil, tetapi daftar kategori gagal dimuat: "
                                        + pesanError(hasil.errorMuat));
                        tampilkanFeedback(
                                pesanSukses + " Namun daftar kategori tidak dapat diperbarui.",
                                AlertBanner.Type.ERROR);
                    } else {
                        tampilkanDataKategori(hasil.daftar);
                        tampilkanFeedback(pesanSukses, AlertBanner.Type.SUCCESS);
                    }
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    pulihkanDaftarSetelahOperasiGagal();
                    tampilkanFeedback(
                            "Operasi kategori terinterupsi.",
                            AlertBanner.Type.ERROR);
                } catch (ExecutionException exception) {
                    if (!dialogDibuang) {
                        pulihkanDaftarSetelahOperasiGagal();
                        penanganError.accept(exception.getCause());
                    }
                } finally {
                    selesaikanWorker(this);
                }
            }
        };
        jalankanWorker(worker);
    }

    private void mulaiOperasi(String pesanMemuat) {
        operasiAktif = true;
        perbaruiModeForm(idTerpilih != null);
        tabelKategori.setEnabled(false);
        btnReset.setEnabled(false);
        btnTutup.setEnabled(false);
        statePanel.showLoading(pesanMemuat, null);
        listCardLayout.show(listCardArea, CARD_STATE);
    }

    private void jalankanWorker(SwingWorker<?, ?> worker) {
        workerAktif = worker;
        worker.execute();
    }

    private void selesaikanWorker(SwingWorker<?, ?> worker) {
        if (workerAktif == worker) {
            workerAktif = null;
            operasiAktif = false;
        }
        if (!dialogDibuang) {
            perbaruiModeForm(idTerpilih != null);
            tabelKategori.setEnabled(true);
            btnReset.setEnabled(true);
            btnTutup.setEnabled(true);
        }
    }

    private void tampilkanDataKategori(List<KategoriMenu> daftar) {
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
    }

    private void tampilkanErrorMuat(String detail) {
        modelTabel.setRowCount(0);
        labelRingkasanKategori.setText("Gagal memuat data kategori");
        statePanel.showError(
                "Daftar kategori tidak dapat dimuat",
                detail,
                this::muatData);
        listCardLayout.show(listCardArea, CARD_STATE);
    }

    private void pulihkanDaftarSetelahOperasiGagal() {
        if (modelTabel.getRowCount() > 0) {
            statePanel.showEmpty(
                    "Daftar kategori tersedia",
                    "Pilih kategori untuk mengubah atau menghapusnya.");
            listCardLayout.show(listCardArea, CARD_TABLE);
        } else {
            statePanel.showEmpty(
                    "Belum ada kategori",
                    "Tambahkan kategori baru melalui form di bawah.");
            listCardLayout.show(listCardArea, CARD_STATE);
        }
    }

    private void tanganiErrorTambah(Throwable error) {
        if (error instanceof IllegalArgumentException) {
            txtNama.setInvalid(true);
            tampilkanFeedback(pesanError(error), AlertBanner.Type.ERROR);
        } else {
            tampilkanFeedback(
                    "Gagal menyimpan kategori: " + pesanError(error),
                    AlertBanner.Type.ERROR);
        }
    }

    private void tanganiErrorUbah(Throwable error) {
        if (error instanceof IllegalArgumentException) {
            txtNama.setInvalid(true);
            tampilkanFeedback(pesanError(error), AlertBanner.Type.ERROR);
        } else {
            tampilkanFeedback(
                    "Gagal memperbarui kategori: " + pesanError(error),
                    AlertBanner.Type.ERROR);
        }
    }

    private void tanganiErrorHapus(Throwable error) {
        String pesan = pesanError(error);
        if (error instanceof IllegalArgumentException
                && pesan.toLowerCase(Locale.ROOT).contains("digunakan oleh menu")) {
            tampilkanFeedback(pesan, AlertBanner.Type.ERROR);
            AppDialog.showError(
                    this,
                    "Kategori tidak dapat dihapus",
                    "Kategori masih digunakan",
                    pesan,
                    "Pindahkan atau hapus menu pada kategori ini terlebih dahulu.",
                    "Kembali ke kelola kategori");
        } else {
            tampilkanFeedback(
                    "Gagal menghapus kategori: " + pesan,
                    AlertBanner.Type.ERROR);
        }
    }

    private String pesanError(Throwable error) {
        if (error == null || error.getMessage() == null || error.getMessage().isBlank()) {
            return "Terjadi kesalahan yang tidak diketahui.";
        }
        return error.getMessage();
    }

    private void tutupDialog() {
        if (dialogDibuang) {
            return;
        }
        if (operasiAktif) {
            tampilkanFeedback(
                    "Tunggu sampai proses kategori selesai sebelum menutup dialog.",
                    AlertBanner.Type.WARNING);
            return;
        }
        dispose();
    }

    @Override
    public void dispose() {
        dialogDibuang = true;
        super.dispose();
    }

    private void bersihkanForm() {
        idTerpilih = null;
        txtNama.setText("");
        txtNama.setInvalid(false);
        tabelKategori.clearSelection();
        perbaruiModeForm(false);
    }

    private void perbaruiModeForm(boolean modeEdit) {
        btnTambah.setEnabled(!operasiAktif && !modeEdit);
        btnTambah.setVariant(modeEdit ? ActionButton.Variant.SECONDARY : ActionButton.Variant.PRIMARY);

        btnSimpan.setEnabled(!operasiAktif && modeEdit);
        btnSimpan.setVariant(modeEdit ? ActionButton.Variant.PRIMARY : ActionButton.Variant.SECONDARY);

        btnHapus.setEnabled(!operasiAktif && modeEdit);
        txtNama.setEnabled(!operasiAktif);
    }

    private static final class HasilMutasi {
        private final List<KategoriMenu> daftar;
        private final RuntimeException errorMuat;

        private HasilMutasi(List<KategoriMenu> daftar, RuntimeException errorMuat) {
            this.daftar = daftar;
            this.errorMuat = errorMuat;
        }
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
