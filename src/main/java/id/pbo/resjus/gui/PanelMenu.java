package id.pbo.resjus.gui;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.concurrent.CancellationException;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.Timer;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableColumnModel;

import id.pbo.resjus.gui.component.ActionButton;
import id.pbo.resjus.gui.component.AlertBanner;
import id.pbo.resjus.gui.component.AppDialog;
import id.pbo.resjus.gui.component.ContentStatePanel;
import id.pbo.resjus.gui.component.RoundedPanel;
import id.pbo.resjus.gui.component.StyledComboBox;
import id.pbo.resjus.gui.component.StyledTable;
import id.pbo.resjus.gui.component.StyledTextField;
import id.pbo.resjus.gui.theme.ResJusTheme;
import id.pbo.resjus.model.KategoriMenu;
import id.pbo.resjus.model.MenuItem;
import id.pbo.resjus.repository.KategoriRepository;
import id.pbo.resjus.repository.KategoriRepositoryMemori;
import id.pbo.resjus.repository.MenuRepository;
import id.pbo.resjus.service.KategoriService;
import id.pbo.resjus.service.MenuService;

/**
 * Halaman Admin — Kelola Menu dengan tata letak dua kolom (Daftar Menu & Data
 * Menu).
 */
public class PanelMenu extends JPanel {

    private static final int COL_KODE = 0;
    private static final int COL_NAMA = 1;
    private static final int COL_KATEGORI = 2;
    private static final int COL_HARGA = 3;
    private static final int COL_STOK = 4;
    private static final int COL_KETERSEDIAAN = 5;

    private static final String CARD_TABLE = "TABLE";
    private static final String CARD_STATE = "STATE";
    private static final String OPSI_SEMUA_KATEGORI = "Semua kategori";
    private static final String OPSI_TERSEDIA = "Tersedia";
    private static final String OPSI_TIDAK_TERSEDIA = "Tidak tersedia";

    private final MenuRepository repo;
    private final KategoriRepository kategoriRepo;
    private final KategoriService kategoriService;
    private final MenuService menuService;

    private final NumberFormat formatRupiah;
    private final Timer filterDebounceTimer;

    private JPanel mainMenuContainer;
    private RoundedPanel menuListPanel;
    private RoundedPanel menuFormPanel;

    private StyledTextField txtCari;
    private StyledComboBox<Object> cmbFilterKategori;
    private ActionButton btnKelolaKategori;

    private DefaultTableModel modelTabel;
    private StyledTable tabelMenu;
    private CardLayout listCardLayout;
    private JPanel listCardArea;
    private ContentStatePanel statePanel;
    private JLabel labelRingkasanMenu;

    private AlertBanner formBanner;
    private StyledTextField txtKode;
    private StyledTextField txtNama;
    private StyledComboBox<KategoriMenu> cmbKategori;
    private StyledTextField txtHarga;
    private StyledTextField txtStok;
    private StyledComboBox<String> cmbKetersediaan;

    private ActionButton btnTambah;
    private ActionButton btnSimpan;
    private ActionButton btnHapus;
    private ActionButton btnReset;

    private boolean sedangMemuatCombo;
    private boolean sedangMemperbaruiTabel;
    private String kodeTerpilih;
    private SwingWorker<InitialMenuData, Void> initialLoadWorker;
    private SwingWorker<List<MenuItem>, Void> searchWorker;
    private SwingWorker<MenuItem, Void> detailWorker;
    private SwingWorker<MutationResult, Void> mutationWorker;
    private long searchRequestId;
    private long detailRequestId;
    private boolean searchPending;
    private boolean mutationInProgress;
    private boolean detailLoaded;
    private boolean initialLoadComplete;

    public PanelMenu(MenuRepository repo) {
        this(repo, buatKategoriDefault());
    }

    public PanelMenu(
            MenuRepository repo,
            KategoriRepository kategoriRepo) {
        this.repo = Objects.requireNonNull(repo, "Repository menu tidak boleh null.");
        this.kategoriRepo = Objects.requireNonNull(kategoriRepo, "Repository kategori tidak boleh null.");

        this.kategoriService = new KategoriService(this.kategoriRepo, this.repo);
        this.menuService = new MenuService(this.repo, this.kategoriRepo);

        this.formatRupiah = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("id-ID"));
        this.formatRupiah.setMinimumFractionDigits(0);
        this.formatRupiah.setMaximumFractionDigits(2);

        this.filterDebounceTimer = new Timer(200, e -> muatData());
        this.filterDebounceTimer.setRepeats(false);

        setLayout(new BorderLayout());
        setBackground(ResJusTheme.WORKSPACE_BG);

        buatKomponen();
        pasangEvent();
        perbaruiModeForm(false);
        muatAwalAsync();
    }

    private static KategoriRepository buatKategoriDefault() {
        KategoriRepositoryMemori repository = new KategoriRepositoryMemori();
        repository.simpan("Makanan");
        repository.simpan("Minuman");
        return repository;
    }

    private void buatKomponen() {
        mainMenuContainer = new JPanel(new GridBagLayout());
        mainMenuContainer.setBackground(ResJusTheme.WORKSPACE_BG);

        menuListPanel = buatPanelDaftarMenu();
        menuFormPanel = buatPanelFormMenu();

        GridBagConstraints gbcLeft = new GridBagConstraints();
        gbcLeft.gridx = 0;
        gbcLeft.gridy = 0;
        gbcLeft.weightx = 0.64;
        gbcLeft.weighty = 1.0;
        gbcLeft.fill = GridBagConstraints.BOTH;
        gbcLeft.insets = new Insets(0, 0, 0, ResJusTheme.SPACE_16);
        mainMenuContainer.add(menuListPanel, gbcLeft);

        GridBagConstraints gbcRight = new GridBagConstraints();
        gbcRight.gridx = 1;
        gbcRight.gridy = 0;
        gbcRight.weightx = 0.36;
        gbcRight.weighty = 1.0;
        gbcRight.fill = GridBagConstraints.BOTH;
        mainMenuContainer.add(menuFormPanel, gbcRight);

        add(mainMenuContainer, BorderLayout.CENTER);
    }

    private RoundedPanel buatPanelDaftarMenu() {
        RoundedPanel panel = RoundedPanel.createCard(new BorderLayout(0, ResJusTheme.SPACE_16));

        JPanel header = new JPanel();
        header.setOpaque(false);
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));

        JLabel judul = new JLabel("Daftar menu");
        judul.setFont(ResJusTheme.fontBold(ResJusTheme.FONT_SIZE_SECTION));
        judul.setForeground(ResJusTheme.TEXT_PRIMARY);

        JLabel subjudul = new JLabel("Pilih baris untuk melihat atau mengubah data menu.");
        subjudul.setFont(ResJusTheme.fontRegular(ResJusTheme.FONT_SIZE_SM));
        subjudul.setForeground(ResJusTheme.TEXT_SECONDARY);

        header.add(judul);
        header.add(Box.createVerticalStrut(ResJusTheme.SPACE_4));
        header.add(subjudul);

        // Toolbar filter (pencarian + filter kategori + kelola kategori)
        JPanel toolbar = new JPanel(new GridBagLayout());
        toolbar.setOpaque(false);

        txtCari = new StyledTextField(16, "Cari kode atau nama");
        txtCari.setName("txtCari");
        cmbFilterKategori = new StyledComboBox<>();
        cmbFilterKategori.setName("cmbFilterKategori");
        btnKelolaKategori = new ActionButton("Kelola kategori", ActionButton.Variant.SECONDARY);
        btnKelolaKategori.setName("btnKelolaKategori");

        GridBagConstraints c = new GridBagConstraints();
        c.gridy = 0;
        c.anchor = GridBagConstraints.WEST;
        c.insets = new Insets(0, 0, ResJusTheme.SPACE_4, ResJusTheme.SPACE_12);

        c.gridx = 0;
        c.weightx = 0.55;
        toolbar.add(buatLabelField("Pencarian"), c);

        c.gridx = 1;
        c.weightx = 0.30;
        toolbar.add(buatLabelField("Kategori"), c);

        c.gridx = 2;
        c.weightx = 0.15;
        c.insets = new Insets(0, 0, ResJusTheme.SPACE_4, 0);
        toolbar.add(new JLabel(" "), c);

        c.gridy = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(0, 0, 0, ResJusTheme.SPACE_12);

        c.gridx = 0;
        c.weightx = 0.55;
        toolbar.add(txtCari, c);

        c.gridx = 1;
        c.weightx = 0.30;
        toolbar.add(cmbFilterKategori, c);

        c.gridx = 2;
        c.weightx = 0.15;
        c.insets = new Insets(0, 0, 0, 0);
        toolbar.add(btnKelolaKategori, c);

        JPanel panelAtas = new JPanel(new BorderLayout(0, ResJusTheme.SPACE_12));
        panelAtas.setOpaque(false);
        panelAtas.add(header, BorderLayout.NORTH);
        panelAtas.add(toolbar, BorderLayout.CENTER);

        // Tabel & state card
        modelTabel = new DefaultTableModel(
                new String[] {
                        "KODE", "NAMA MENU", "KATEGORI", "HARGA", "STOK", "KETERSEDIAAN"
                }, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        tabelMenu = new StyledTable(modelTabel);
        tabelMenu.alignRight(COL_HARGA);
        tabelMenu.alignRight(COL_STOK);
        tabelMenu.useStatusBadgeRenderer(COL_KETERSEDIAAN);
        aturLebarKolom();

        JScrollPane scrollTabel = tabelMenu.wrapInScrollPane();
        statePanel = new ContentStatePanel();
        statePanel.setName("statePanel");

        listCardLayout = new CardLayout();
        listCardArea = new JPanel(listCardLayout);
        listCardArea.setOpaque(false);
        listCardArea.add(scrollTabel, CARD_TABLE);
        listCardArea.add(statePanel, CARD_STATE);

        labelRingkasanMenu = new JLabel("0 menu");
        labelRingkasanMenu.setName("labelRingkasanMenu");
        labelRingkasanMenu.setFont(ResJusTheme.fontRegular(ResJusTheme.FONT_SIZE_SM));
        labelRingkasanMenu.setForeground(ResJusTheme.TEXT_SECONDARY);

        panel.add(panelAtas, BorderLayout.NORTH);
        panel.add(listCardArea, BorderLayout.CENTER);
        panel.add(labelRingkasanMenu, BorderLayout.SOUTH);
        return panel;
    }

    private void aturLebarKolom() {
        TableColumnModel columns = tabelMenu.getColumnModel();
        columns.getColumn(COL_KODE).setPreferredWidth(72);
        columns.getColumn(COL_NAMA).setPreferredWidth(180);
        columns.getColumn(COL_KATEGORI).setPreferredWidth(105);
        columns.getColumn(COL_HARGA).setPreferredWidth(105);
        columns.getColumn(COL_STOK).setPreferredWidth(64);
        columns.getColumn(COL_KETERSEDIAAN).setPreferredWidth(124);
    }

    private RoundedPanel buatPanelFormMenu() {
        RoundedPanel panel = RoundedPanel.createCard(new BorderLayout(0, ResJusTheme.SPACE_16));
        panel.setPreferredSize(new Dimension(360, 0));
        panel.setMinimumSize(new Dimension(310, 0));

        JPanel header = new JPanel();
        header.setOpaque(false);
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));

        JLabel judul = new JLabel("Data menu");
        judul.setFont(ResJusTheme.fontBold(ResJusTheme.FONT_SIZE_SECTION));
        judul.setForeground(ResJusTheme.TEXT_PRIMARY);

        JLabel subjudul = new JLabel("Kode harus unik. Stok 0 berarti menu habis.");
        subjudul.setFont(ResJusTheme.fontRegular(ResJusTheme.FONT_SIZE_SM));
        subjudul.setForeground(ResJusTheme.TEXT_SECONDARY);

        header.add(judul);
        header.add(Box.createVerticalStrut(ResJusTheme.SPACE_4));
        header.add(subjudul);

        formBanner = new AlertBanner();
        formBanner.setName("formBanner");
        formBanner.setVisible(false);

        JPanel panelAtas = new JPanel(new BorderLayout(0, ResJusTheme.SPACE_12));
        panelAtas.setOpaque(false);
        panelAtas.add(header, BorderLayout.NORTH);
        panelAtas.add(formBanner, BorderLayout.SOUTH);

        txtKode = new StyledTextField(12, "Contoh: M001");
        txtKode.setName("txtKode");
        txtNama = new StyledTextField(18, "Contoh: Nasi Goreng");
        txtNama.setName("txtNama");
        cmbKategori = new StyledComboBox<>();
        cmbKategori.setName("cmbKategori");
        txtHarga = new StyledTextField(10, "25000");
        txtHarga.setName("txtHarga");
        txtStok = new StyledTextField(6, "0");
        txtStok.setName("txtStok");
        cmbKetersediaan = new StyledComboBox<>(new String[] {
                OPSI_TERSEDIA,
                OPSI_TIDAK_TERSEDIA
        });
        cmbKetersediaan.setName("cmbKetersediaan");

        JPanel formFields = new JPanel(new GridBagLayout());
        formFields.setOpaque(false);

        int row = 0;
        row = tambahFieldVertikal(formFields, row, "Kode menu", txtKode);
        row = tambahFieldVertikal(formFields, row, "Nama menu", txtNama);
        row = tambahFieldVertikal(formFields, row, "Kategori", cmbKategori);

        JPanel panelHargaStok = new JPanel(new GridLayout(1, 2, ResJusTheme.SPACE_12, 0));
        panelHargaStok.setOpaque(false);
        panelHargaStok.add(buatBlokField("Harga (Rp)", txtHarga));
        panelHargaStok.add(buatBlokField("Stok", txtStok));

        GridBagConstraints gbcRow = new GridBagConstraints();
        gbcRow.gridx = 0;
        gbcRow.gridy = row++;
        gbcRow.weightx = 1.0;
        gbcRow.fill = GridBagConstraints.HORIZONTAL;
        gbcRow.insets = new Insets(0, 0, ResJusTheme.SPACE_12, 0);
        formFields.add(panelHargaStok, gbcRow);

        row = tambahFieldVertikal(formFields, row, "Ketersediaan", cmbKetersediaan);

        GridBagConstraints gbcGlue = new GridBagConstraints();
        gbcGlue.gridx = 0;
        gbcGlue.gridy = row;
        gbcGlue.weightx = 1.0;
        gbcGlue.weighty = 1.0;
        gbcGlue.fill = GridBagConstraints.VERTICAL;
        formFields.add(Box.createVerticalGlue(), gbcGlue);

        JScrollPane scrollForm = new JScrollPane(formFields);
        scrollForm.setBorder(null);
        scrollForm.setOpaque(false);
        scrollForm.getViewport().setOpaque(false);

        btnTambah = new ActionButton("Tambah menu", ActionButton.Variant.PRIMARY);
        btnTambah.setName("btnTambah");
        btnReset = new ActionButton("Reset", ActionButton.Variant.SECONDARY);
        btnReset.setName("btnReset");
        btnHapus = new ActionButton("Hapus", ActionButton.Variant.DANGER);
        btnHapus.setName("btnHapus");
        btnSimpan = new ActionButton("Simpan perubahan", ActionButton.Variant.SECONDARY);
        btnSimpan.setName("btnSimpan");

        JPanel panelTombol = new JPanel(new GridLayout(2, 2, ResJusTheme.SPACE_8, ResJusTheme.SPACE_8));
        panelTombol.setOpaque(false);
        panelTombol.add(btnTambah);
        panelTombol.add(btnReset);
        panelTombol.add(btnHapus);
        panelTombol.add(btnSimpan);

        panel.add(panelAtas, BorderLayout.NORTH);
        panel.add(scrollForm, BorderLayout.CENTER);
        panel.add(panelTombol, BorderLayout.SOUTH);
        return panel;
    }

    private int tambahFieldVertikal(
            JPanel container,
            int gridy,
            String labelText,
            java.awt.Component input) {
        GridBagConstraints gbcLabel = new GridBagConstraints();
        gbcLabel.gridx = 0;
        gbcLabel.gridy = gridy;
        gbcLabel.weightx = 1.0;
        gbcLabel.anchor = GridBagConstraints.WEST;
        gbcLabel.insets = new Insets(0, 0, ResJusTheme.SPACE_4, 0);
        container.add(buatLabelField(labelText), gbcLabel);

        GridBagConstraints gbcInput = new GridBagConstraints();
        gbcInput.gridx = 0;
        gbcInput.gridy = gridy + 1;
        gbcInput.weightx = 1.0;
        gbcInput.fill = GridBagConstraints.HORIZONTAL;
        gbcInput.insets = new Insets(0, 0, ResJusTheme.SPACE_12, 0);
        container.add(input, gbcInput);

        return gridy + 2;
    }

    private JPanel buatBlokField(String labelText, java.awt.Component input) {
        JPanel block = new JPanel(new BorderLayout(0, ResJusTheme.SPACE_4));
        block.setOpaque(false);
        block.add(buatLabelField(labelText), BorderLayout.NORTH);
        block.add(input, BorderLayout.CENTER);
        return block;
    }

    private JLabel buatLabelField(String text) {
        JLabel label = new JLabel(text);
        label.setFont(ResJusTheme.fontBold(ResJusTheme.FONT_SIZE_SM));
        label.setForeground(ResJusTheme.TEXT_PRIMARY);
        return label;
    }

    private void pasangEvent() {
        btnTambah.addActionListener(e -> onTambah());
        btnSimpan.addActionListener(e -> onUbah());
        btnHapus.addActionListener(e -> onHapus());
        btnReset.addActionListener(e -> {
            bersihkanForm();
            sembunyikanPesanForm();
        });
        btnKelolaKategori.addActionListener(e -> onKelolaKategori());

        txtCari.addActionListener(e -> {
            filterDebounceTimer.stop();
            muatData();
        });
        txtCari.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                jadwalkanFilter();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                jadwalkanFilter();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                jadwalkanFilter();
            }
        });

        cmbFilterKategori.addActionListener(e -> {
            if (!sedangMemuatCombo) {
                muatData();
            }
        });

        tabelMenu.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && !sedangMemperbaruiTabel) {
                onPilihBaris();
            }
        });
    }

    private void jadwalkanFilter() {
        if (!initialLoadComplete || initialLoadWorker != null || mutationInProgress) {
            return;
        }

        invalidasiPencarian(true);
        invalidasiDetail();
        tampilkanLoadingPencarian();
        perbaruiKontrol();
        filterDebounceTimer.restart();
    }

    private void onTambah() {
        if (!dapatMemulaiOperasi() || kodeTerpilih != null) {
            return;
        }

        resetValidasiField();
        try {
            KategoriMenu kategori = (KategoriMenu) cmbKategori.getSelectedItem();
            if (kategori == null) {
                throw new IllegalArgumentException("Silakan pilih kategori menu.");
            }

            BigDecimal harga = parseHarga(txtHarga.getText());
            int stok = parseStok(txtStok.getText());
            boolean tersedia = OPSI_TERSEDIA.equals(cmbKetersediaan.getSelectedItem());
            String kode = txtKode.getText();
            String nama = txtNama.getText();
            int idKategori = kategori.getIdKategori();

            jalankanMutasiMenu(
                    "Menyimpan menu...",
                    "Menu berhasil ditambahkan.",
                    () -> menuService.tambahMenu(kode, nama, idKategori, harga, stok, tersedia),
                    this::tanganiErrorTambahMenu);
        } catch (IllegalArgumentException ex) {
            tanganiErrorForm("Gagal menambahkan menu", ex);
        }
    }

    private void onUbah() {
        if (!dapatMemulaiOperasi()) {
            return;
        }
        if (kodeTerpilih == null || !detailLoaded) {
            tampilkanPesanForm("Pilih menu pada tabel sebelum menyimpan perubahan.", AlertBanner.Type.WARNING);
            return;
        }

        resetValidasiField();
        try {
            KategoriMenu kategori = (KategoriMenu) cmbKategori.getSelectedItem();
            if (kategori == null) {
                throw new IllegalArgumentException("Silakan pilih kategori menu.");
            }

            BigDecimal harga = parseHarga(txtHarga.getText());
            int stok = parseStok(txtStok.getText());
            boolean tersedia = OPSI_TERSEDIA.equals(cmbKetersediaan.getSelectedItem());
            String kode = kodeTerpilih;
            String nama = txtNama.getText();
            int idKategori = kategori.getIdKategori();

            jalankanMutasiMenu(
                    "Menyimpan perubahan menu...",
                    "Perubahan menu berhasil disimpan.",
                    () -> menuService.ubahMenu(kode, nama, idKategori, harga, stok, tersedia),
                    this::tanganiErrorUbahMenu);
        } catch (IllegalArgumentException ex) {
            tanganiErrorForm("Gagal memperbarui menu", ex);
        }
    }

    private void onHapus() {
        if (!dapatMemulaiOperasi()) {
            return;
        }
        if (kodeTerpilih == null || !detailLoaded) {
            tampilkanPesanForm("Pilih menu yang ingin dihapus.", AlertBanner.Type.WARNING);
            return;
        }

        String kode = kodeTerpilih;
        String namaMenu = txtNama.getText().trim();
        String judul = namaMenu.isEmpty()
                ? "Hapus menu " + kode + "?"
                : "Hapus " + namaMenu + " (" + kode + ")?";

        boolean dikonfirmasi = AppDialog.showConfirmDanger(
                this,
                judul,
                "Konfirmasi penghapusan menu",
                "Periksa menu yang dipilih sebelum melanjutkan. Menu yang sudah masuk riwayat pesanan tidak dapat dihapus.",
                "Kembali",
                "Hapus menu");

        if (!dikonfirmasi) {
            return;
        }

        jalankanMutasiMenu(
                "Menghapus menu...",
                "Menu berhasil dihapus.",
                () -> menuService.hapusMenu(kode),
                this::tanganiErrorHapusMenu);
    }

    private void onPilihBaris() {
        if (sedangMemperbaruiTabel || mutationInProgress || initialLoadWorker != null) {
            return;
        }

        int baris = tabelMenu.getSelectedRow();
        if (baris < 0) {
            invalidasiDetail();
            kodeTerpilih = null;
            detailLoaded = false;
            kosongkanFieldDetail();
            perbaruiKontrol();
            return;
        }

        int modelRow = tabelMenu.convertRowIndexToModel(baris);
        String kode = modelTabel.getValueAt(modelRow, COL_KODE).toString();
        muatDetailMenu(kode);
    }

    private void onKelolaKategori() {
        if (!dapatMemulaiOperasi()) {
            return;
        }

        filterDebounceTimer.stop();
        invalidasiPencarian(false);
        invalidasiDetail();
        DialogKategori dialog = new DialogKategori(
                SwingUtilities.getWindowAncestor(this),
                kategoriService);
        dialog.setVisible(true);

        muatAwalAsync();
    }

    private void pilihKategori(KategoriMenu kategori) {
        if (kategori == null) {
            return;
        }
        for (int i = 0; i < cmbKategori.getItemCount(); i++) {
            KategoriMenu item = cmbKategori.getItemAt(i);
            if (item != null && item.getIdKategori() == kategori.getIdKategori()) {
                cmbKategori.setSelectedIndex(i);
                return;
            }
        }
    }

    private void bersihkanForm() {
        invalidasiDetail();
        kodeTerpilih = null;
        detailLoaded = false;
        txtKode.setText("");
        txtNama.setText("");
        txtHarga.setText("");
        txtStok.setText("");
        cmbKetersediaan.setSelectedIndex(0);

        if (cmbKategori.getItemCount() > 0) {
            cmbKategori.setSelectedIndex(0);
        } else {
            cmbKategori.setSelectedIndex(-1);
        }

        resetValidasiField();
        sedangMemperbaruiTabel = true;
        try {
            tabelMenu.clearSelection();
        } finally {
            sedangMemperbaruiTabel = false;
        }
        perbaruiModeForm(false);
    }

    private void perbaruiModeForm(boolean modeEdit) {
        boolean exclusiveBusy = !initialLoadComplete || initialLoadWorker != null || mutationInProgress;
        boolean searchBusy = searchPending || searchWorker != null;
        boolean detailBusy = detailWorker != null;
        boolean formEnabled = !exclusiveBusy
                && !searchBusy
                && !detailBusy
                && (kodeTerpilih == null || detailLoaded);

        txtKode.setEditable(!modeEdit);
        txtKode.setEnabled(formEnabled);
        txtNama.setEnabled(formEnabled);
        cmbKategori.setEnabled(formEnabled);
        txtHarga.setEnabled(formEnabled);
        txtStok.setEnabled(formEnabled);
        cmbKetersediaan.setEnabled(formEnabled);

        btnTambah.setEnabled(formEnabled && !modeEdit);
        btnTambah.setVariant(modeEdit ? ActionButton.Variant.SECONDARY : ActionButton.Variant.PRIMARY);

        btnSimpan.setEnabled(formEnabled && modeEdit && detailLoaded);
        btnSimpan.setVariant(modeEdit ? ActionButton.Variant.PRIMARY : ActionButton.Variant.SECONDARY);

        btnHapus.setEnabled(formEnabled && modeEdit && detailLoaded);
        btnReset.setEnabled(!exclusiveBusy && !searchBusy && !detailBusy);
    }

    private BigDecimal parseHarga(String rawHarga) {
        String bersih = rawHarga == null ? "" : rawHarga.trim();
        if (bersih.toLowerCase(Locale.ROOT).startsWith("rp")) {
            bersih = bersih.substring(2).trim();
        }
        bersih = bersih.replace(" ", "");
        if (bersih.matches("\\d{1,3}(\\.\\d{3})+")) {
            bersih = bersih.replace(".", "");
        } else {
            bersih = bersih.replace(",", ".");
        }
        try {
            return new BigDecimal(bersih);
        } catch (NumberFormatException ex) {
            txtHarga.setInvalid(true);
            throw new IllegalArgumentException("Harga harus berupa angka yang valid dan lebih dari Rp0.");
        }
    }

    private int parseStok(String rawStok) {
        String bersih = rawStok == null ? "" : rawStok.trim();
        try {
            return Integer.parseInt(bersih);
        } catch (NumberFormatException ex) {
            txtStok.setInvalid(true);
            throw new IllegalArgumentException("Stok harus berupa bilangan bulat (0 atau lebih).");
        }
    }

    private void tanganiErrorForm(String judulDialog, IllegalArgumentException ex) {
        String pesan = ex.getMessage() == null ? "Input tidak valid." : ex.getMessage();
        String lower = pesan.toLowerCase(Locale.ROOT);

        if (lower.contains("kode")) {
            txtKode.setInvalid(true);
        }
        if (lower.contains("nama")) {
            txtNama.setInvalid(true);
        }
        if (lower.contains("harga")) {
            txtHarga.setInvalid(true);
        }
        if (lower.contains("stok")) {
            txtStok.setInvalid(true);
        }

        if (lower.contains("kode menu sudah digunakan")) {
            tampilkanPesanForm(pesan, AlertBanner.Type.ERROR);
            AppDialog.showError(
                    this,
                    "Kode menu sudah dipakai",
                    judulDialog,
                    pesan,
                    "Data menu belum disimpan. Gunakan kode menu yang unik.",
                    "Kembali ke data menu");
            return;
        }

        tampilkanPesanForm(pesan, AlertBanner.Type.ERROR);
    }

    private void resetValidasiField() {
        txtKode.setInvalid(false);
        txtNama.setInvalid(false);
        txtHarga.setInvalid(false);
        txtStok.setInvalid(false);
    }

    private void tampilkanPesanForm(String pesan, AlertBanner.Type type) {
        formBanner.setAlert(pesan, type);
        formBanner.setVisible(true);
        menuFormPanel.revalidate();
        menuFormPanel.repaint();
    }

    private void sembunyikanPesanForm() {
        formBanner.setVisible(false);
        menuFormPanel.revalidate();
        menuFormPanel.repaint();
    }

    public void muatData() {
        if (!initialLoadComplete || initialLoadWorker != null || mutationInProgress) {
            return;
        }

        filterDebounceTimer.stop();
        mulaiPencarian();
    }

    private void muatUlangSemua() {
        muatAwalAsync();
    }

    private void muatAwalAsync() {
        if (initialLoadWorker != null || mutationInProgress) {
            return;
        }

        String kodeDetailSebelumnya = kodeTerpilih;

        filterDebounceTimer.stop();
        invalidasiPencarian(false);
        invalidasiDetail();

        detailLoaded = false;
        if (kodeDetailSebelumnya != null) {
            kosongkanFieldDetail();
            tampilkanPesanForm(
                    "Memuat ulang detail menu...",
                    AlertBanner.Type.WARNING);
        }

        String kataKunci = txtCari.getText().trim();
        initialLoadComplete = false;
        perbaruiKontrol();
        statePanel.showLoading("Memuat data menu dan kategori...", null);
        listCardLayout.show(listCardArea, CARD_STATE);

        SwingWorker<InitialMenuData, Void> worker = new SwingWorker<>() {
            @Override
            protected InitialMenuData doInBackground() {
                List<KategoriMenu> kategori = kategoriService.semuaKategori();
                List<MenuItem> menu = menuService.cariMenu(kataKunci);
                return new InitialMenuData(kategori, menu);
            }

            @Override
            protected void done() {
                boolean dataBerhasil = false;

                try {
                    if (initialLoadWorker != this) {
                        return;
                    }
                    InitialMenuData data = get();
                    perbaruiComboKategori(data.kategori);
                    tampilkanDataMenu(data.menu, kataKunci, ambilFilterKategori());
                    dataBerhasil = true;
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    tampilkanErrorMuatMenu("Pemuatan data menu terinterupsi.");
                } catch (ExecutionException exception) {
                    Throwable cause = exception.getCause();
                    tampilkanErrorMuatMenu(
                            pesanError(cause));
                } finally {
                    if (initialLoadWorker == this) {
                        initialLoadWorker = null;
                        initialLoadComplete = true;
                        perbaruiKontrol();

                        if (dataBerhasil
                                && kodeDetailSebelumnya != null
                                && Objects.equals(kodeTerpilih, kodeDetailSebelumnya)
                                && tabelMenu.getSelectedRow() >= 0) {
                            muatDetailMenu(kodeDetailSebelumnya);
                        }
                    }
                }
            }
        };
        initialLoadWorker = worker;
        worker.execute();
    }

    private void mulaiPencarian() {
        long requestId = ++searchRequestId;
        batalkanWorkerPencarian();
        invalidasiDetail();
        searchPending = true;
        String kataKunci = txtCari.getText().trim();
        KategoriMenu filterKategori = ambilFilterKategori();
        tampilkanLoadingPencarian();
        perbaruiKontrol();

        SwingWorker<List<MenuItem>, Void> worker = new SwingWorker<>() {
            @Override
            protected List<MenuItem> doInBackground() {
                return menuService.cariMenu(kataKunci);
            }

            @Override
            protected void done() {
                try {
                    if (!pencarianMasihAktif(requestId, this)) {
                        return;
                    }
                    tampilkanDataMenu(get(), kataKunci, filterKategori);
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    if (pencarianMasihAktif(requestId, this)) {
                        tampilkanErrorMuatMenu("Pencarian menu terinterupsi.");
                    }
                } catch (ExecutionException | CancellationException exception) {
                    if (pencarianMasihAktif(requestId, this)) {
                        tampilkanErrorMuatMenu(pesanError(
                                exception instanceof ExecutionException
                                        ? ((ExecutionException) exception).getCause()
                                        : exception));
                    }
                } finally {
                    if (pencarianMasihAktif(requestId, this)) {
                        searchWorker = null;
                        searchPending = false;
                        perbaruiKontrol();
                    }
                }
            }
        };
        searchWorker = worker;
        worker.execute();
    }

    private void tampilkanLoadingPencarian() {
        statePanel.showLoading("Mencari menu...", null);
        listCardLayout.show(listCardArea, CARD_STATE);
    }

    private void invalidasiPencarian(boolean pending) {
        searchRequestId++;
        batalkanWorkerPencarian();
        searchPending = pending;
    }

    private void batalkanWorkerPencarian() {
        SwingWorker<List<MenuItem>, Void> worker = searchWorker;
        searchWorker = null;
        if (worker != null) {
            worker.cancel(true);
        }
    }

    private boolean pencarianMasihAktif(long requestId, SwingWorker<List<MenuItem>, Void> worker) {
        return searchRequestId == requestId && searchWorker == worker;
    }

    private void muatDetailMenu(String kode) {
        invalidasiDetail();
        long requestId = detailRequestId;
        kodeTerpilih = kode;
        detailLoaded = false;
        kosongkanFieldDetail();
        tampilkanPesanForm("Memuat detail menu...", AlertBanner.Type.WARNING);

        SwingWorker<MenuItem, Void> worker = new SwingWorker<>() {
            @Override
            protected MenuItem doInBackground() {
                return menuService.cariKode(kode);
            }

            @Override
            protected void done() {
                try {
                    if (!detailMasihAktif(requestId, kode, this)) {
                        return;
                    }
                    MenuItem menu = get();
                    if (menu == null) {
                        tampilkanPesanForm(
                                "Menu tidak ditemukan. Daftar menu mungkin sudah berubah.",
                                AlertBanner.Type.ERROR);
                        return;
                    }

                    resetValidasiField();
                    sembunyikanPesanForm();
                    isiFormDetail(menu);
                    detailLoaded = true;
                    perbaruiModeForm(true);
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    if (detailMasihAktif(requestId, kode, this)) {
                        tampilkanPesanForm("Pemuatan detail menu terinterupsi.", AlertBanner.Type.ERROR);
                    }
                } catch (ExecutionException | CancellationException exception) {
                    if (detailMasihAktif(requestId, kode, this)) {
                        Throwable cause = exception instanceof ExecutionException
                                ? ((ExecutionException) exception).getCause()
                                : exception;
                        tampilkanPesanForm(
                                "Gagal memuat detail menu: " + pesanError(cause),
                                AlertBanner.Type.ERROR);
                    }
                } finally {
                    if (detailMasihAktif(requestId, kode, this)) {
                        detailWorker = null;
                        perbaruiKontrol();
                    }
                }
            }
        };
        detailWorker = worker;
        perbaruiKontrol();
        worker.execute();
    }

    private void isiFormDetail(MenuItem menu) {
        kodeTerpilih = menu.getKodeMenu();
        txtKode.setText(menu.getKodeMenu());
        txtNama.setText(menu.getNama());
        txtHarga.setText(menu.getHarga().stripTrailingZeros().toPlainString());
        txtStok.setText(String.valueOf(menu.getStok()));
        cmbKetersediaan.setSelectedItem(menu.isTersedia() ? OPSI_TERSEDIA : OPSI_TIDAK_TERSEDIA);
        pilihKategori(menu.getKategori());
    }

    private void kosongkanFieldDetail() {
        txtKode.setText("");
        txtNama.setText("");
        txtHarga.setText("");
        txtStok.setText("");
        cmbKetersediaan.setSelectedIndex(0);
    }

    private void invalidasiDetail() {
        detailRequestId++;
        SwingWorker<MenuItem, Void> worker = detailWorker;
        detailWorker = null;
        if (worker != null) {
            worker.cancel(true);
        }
    }

    private boolean detailMasihAktif(
            long requestId,
            String kode,
            SwingWorker<MenuItem, Void> worker) {
        return detailRequestId == requestId
                && detailWorker == worker
                && Objects.equals(kodeTerpilih, kode);
    }

    private void jalankanMutasiMenu(
            String pesanMemuat,
            String pesanSukses,
            Runnable operasi,
            Consumer<Throwable> penanganError) {
        if (!dapatMemulaiOperasi()) {
            return;
        }

        filterDebounceTimer.stop();
        invalidasiPencarian(false);
        invalidasiDetail();
        mutationInProgress = true;
        String kataKunci = txtCari.getText().trim();
        KategoriMenu filterKategori = ambilFilterKategori();
        statePanel.showLoading(pesanMemuat, null);
        listCardLayout.show(listCardArea, CARD_STATE);
        perbaruiKontrol();

        SwingWorker<MutationResult, Void> worker = new SwingWorker<>() {
            @Override
            protected MutationResult doInBackground() {
                operasi.run();
                try {
                    return new MutationResult(menuService.cariMenu(kataKunci), null);
                } catch (RuntimeException exception) {
                    return new MutationResult(null, exception);
                }
            }

            @Override
            protected void done() {
                try {
                    if (mutationWorker != this) {
                        return;
                    }
                    MutationResult result = get();
                    bersihkanForm();
                    if (result.refreshError != null) {
                        tampilkanErrorMuatMenu(
                                "Operasi berhasil, tetapi daftar menu gagal diperbarui: "
                                        + pesanError(result.refreshError));
                        tampilkanPesanForm(
                                pesanSukses + " Namun daftar menu tidak dapat diperbarui.",
                                AlertBanner.Type.ERROR);
                    } else {
                        tampilkanDataMenu(result.menu, kataKunci, filterKategori);
                        tampilkanPesanForm(pesanSukses, AlertBanner.Type.SUCCESS);
                    }
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    pulihkanDaftarSetelahOperasiGagal();
                    tampilkanPesanForm("Operasi menu terinterupsi.", AlertBanner.Type.ERROR);
                } catch (ExecutionException | CancellationException exception) {
                    if (mutationWorker == this) {
                        Throwable cause = exception instanceof ExecutionException
                                ? ((ExecutionException) exception).getCause()
                                : exception;
                        pulihkanDaftarSetelahOperasiGagal();
                        penanganError.accept(cause);
                    }
                } finally {
                    if (mutationWorker == this) {
                        mutationWorker = null;
                        mutationInProgress = false;
                        perbaruiKontrol();
                    }
                }
            }
        };
        mutationWorker = worker;
        worker.execute();
    }

    private boolean dapatMemulaiOperasi() {
        return initialLoadComplete
                && initialLoadWorker == null
                && !mutationInProgress
                && !searchPending
                && searchWorker == null
                && detailWorker == null;
    }

    private void perbaruiKontrol() {
        boolean exclusiveBusy = !initialLoadComplete || initialLoadWorker != null || mutationInProgress;
        boolean searchBusy = searchPending || searchWorker != null;
        boolean detailBusy = detailWorker != null;

        txtCari.setEnabled(!exclusiveBusy);
        cmbFilterKategori.setEnabled(!exclusiveBusy);
        btnKelolaKategori.setEnabled(!exclusiveBusy && !searchBusy && !detailBusy);
        tabelMenu.setEnabled(!exclusiveBusy && !searchBusy);
        perbaruiModeForm(kodeTerpilih != null);
    }

    private void pulihkanDaftarSetelahOperasiGagal() {
        if (modelTabel.getRowCount() > 0) {
            listCardLayout.show(listCardArea, CARD_TABLE);
        } else {
            statePanel.showEmpty(
                    "Belum ada data menu",
                    "Tambahkan menu baru melalui formulir Data menu di sebelah kanan.");
            listCardLayout.show(listCardArea, CARD_STATE);
        }
    }

    private void tanganiErrorTambahMenu(Throwable error) {
        if (error instanceof IllegalArgumentException) {
            tanganiErrorForm("Gagal menambahkan menu", (IllegalArgumentException) error);
        } else {
            tampilkanPesanForm(
                    "Gagal menyimpan ke database: " + pesanError(error),
                    AlertBanner.Type.ERROR);
        }
    }

    private void tanganiErrorUbahMenu(Throwable error) {
        if (error instanceof IllegalArgumentException) {
            tanganiErrorForm("Gagal memperbarui menu", (IllegalArgumentException) error);
        } else {
            tampilkanPesanForm(
                    "Gagal memperbarui data di database: " + pesanError(error),
                    AlertBanner.Type.ERROR);
        }
    }

    private void tanganiErrorHapusMenu(Throwable error) {
        String pesan = pesanError(error);
        if (error instanceof IllegalArgumentException
                && pesan.toLowerCase(Locale.ROOT).contains("digunakan dalam pesanan")) {
            AppDialog.showError(
                    this,
                    "Menu tidak dapat dihapus",
                    "Riwayat transaksi terikat",
                    pesan,
                    "Pertahankan menu ini atau ubah ketersediaannya menjadi Tidak tersedia.",
                    "Kembali ke data menu");
        } else {
            tampilkanPesanForm(pesan, AlertBanner.Type.ERROR);
        }
    }

    private String pesanError(Throwable error) {
        if (error == null || error.getMessage() == null || error.getMessage().isBlank()) {
            return "Terjadi kesalahan yang tidak diketahui.";
        }
        return error.getMessage();
    }

    private void tampilkanDataMenu(
            List<MenuItem> hasilCari,
            String kataKunci,
            KategoriMenu filterKategori) {
        String kodeSebelumRefresh = kodeTerpilih;
        List<MenuItem> hasilTampil = new ArrayList<>();
        int jumlahHabis = 0;
        for (MenuItem menu : hasilCari) {
            if (filterKategori != null
                    && (menu.getKategori() == null
                            || menu.getKategori().getIdKategori() != filterKategori.getIdKategori())) {
                continue;
            }
            hasilTampil.add(menu);
            if (menu.getStok() == 0 || !menu.isTersedia()) {
                jumlahHabis++;
            }
        }

        sedangMemperbaruiTabel = true;
        try {
            tabelMenu.clearSelection();
            modelTabel.setRowCount(0);
            for (MenuItem menu : hasilTampil) {
                tambahBaris(menu);
            }
        } finally {
            sedangMemperbaruiTabel = false;
        }

        perbaruiRingkasan(hasilTampil.size(), jumlahHabis, !kataKunci.isEmpty() || filterKategori != null);

        if (hasilTampil.isEmpty()) {
            if (!kataKunci.isEmpty() || filterKategori != null) {
                statePanel.showEmpty(
                        "Menu tidak ditemukan",
                        "Ubah kata kunci pencarian atau pilih Semua kategori.");
            } else {
                statePanel.showEmpty(
                        "Belum ada data menu",
                        "Tambahkan menu baru melalui formulir Data menu di sebelah kanan.");
            }
            listCardLayout.show(listCardArea, CARD_STATE);
            bersihkanForm();
        } else {
            listCardLayout.show(listCardArea, CARD_TABLE);
            if (kodeSebelumRefresh != null && !pulihkanSeleksiTabel(kodeSebelumRefresh)) {
                bersihkanForm();
            }
        }
    }

    private void tampilkanErrorMuatMenu(String detail) {
        sedangMemperbaruiTabel = true;
        try {
            tabelMenu.clearSelection();
            modelTabel.setRowCount(0);
        } finally {
            sedangMemperbaruiTabel = false;
        }
        bersihkanForm();
        labelRingkasanMenu.setText("Gagal memuat data menu");
        statePanel.showError(
                "Daftar menu tidak dapat dimuat",
                detail,
                this::muatUlangSemua);
        listCardLayout.show(listCardArea, CARD_STATE);
    }

    private boolean pulihkanSeleksiTabel(String kode) {
        if (kode == null) {
            return false;
        }
        for (int i = 0; i < modelTabel.getRowCount(); i++) {
            Object val = modelTabel.getValueAt(i, COL_KODE);
            if (val != null && kode.equalsIgnoreCase(val.toString())) {
                int viewRow = tabelMenu.convertRowIndexToView(i);
                if (viewRow >= 0) {
                    tabelMenu.setRowSelectionInterval(viewRow, viewRow);
                    return true;
                }
                return false;
            }
        }
        return false;
    }

    private KategoriMenu ambilFilterKategori() {
        Object terpilih = cmbFilterKategori.getSelectedItem();
        if (terpilih instanceof KategoriMenu) {
            return (KategoriMenu) terpilih;
        }
        return null;
    }

    private void perbaruiRingkasan(int totalTampil, int jumlahHabis, boolean sedangDifilter) {
        String prefix = sedangDifilter ? "Menampilkan " : "";
        labelRingkasanMenu.setText(
                prefix + totalTampil + " menu  \u00B7  " + jumlahHabis + " menu habis / nonaktif");
    }

    private void tambahBaris(MenuItem menu) {
        String statusBadgeText;
        if (menu.getStok() == 0) {
            statusBadgeText = "HABIS";
        } else if (!menu.isTersedia()) {
            statusBadgeText = "TIDAK TERSEDIA";
        } else {
            statusBadgeText = "TERSEDIA";
        }

        modelTabel.addRow(new Object[] {
                menu.getKodeMenu(),
                menu.getNama(),
                menu.getKategori() == null ? "-" : menu.getKategori().getNamaKategori(),
                formatRupiah.format(menu.getHarga()),
                menu.getStok(),
                statusBadgeText
        });
    }

    private void perbaruiComboKategori(List<KategoriMenu> daftarKategori) {
        sedangMemuatCombo = true;
        try {
            Integer idFormTerpilih = null;
            Object pilihanForm = cmbKategori.getSelectedItem();
            if (pilihanForm instanceof KategoriMenu) {
                idFormTerpilih = ((KategoriMenu) pilihanForm).getIdKategori();
            }

            Integer idFilterTerpilih = null;
            Object pilihanFilter = cmbFilterKategori.getSelectedItem();
            if (pilihanFilter instanceof KategoriMenu) {
                idFilterTerpilih = ((KategoriMenu) pilihanFilter).getIdKategori();
            }

            cmbKategori.removeAllItems();
            cmbFilterKategori.removeAllItems();
            cmbFilterKategori.addItem(OPSI_SEMUA_KATEGORI);

            KategoriMenu formTerpilihObj = null;
            KategoriMenu filterTerpilihObj = null;
            for (KategoriMenu kategori : daftarKategori) {
                cmbKategori.addItem(kategori);
                cmbFilterKategori.addItem(kategori);
                if (idFormTerpilih != null && kategori.getIdKategori() == idFormTerpilih) {
                    formTerpilihObj = kategori;
                }
                if (idFilterTerpilih != null && kategori.getIdKategori() == idFilterTerpilih) {
                    filterTerpilihObj = kategori;
                }
            }

            if (formTerpilihObj != null) {
                cmbKategori.setSelectedItem(formTerpilihObj);
            } else if (cmbKategori.getItemCount() > 0) {
                cmbKategori.setSelectedIndex(0);
            }

            if (filterTerpilihObj != null) {
                cmbFilterKategori.setSelectedItem(filterTerpilihObj);
            } else {
                cmbFilterKategori.setSelectedIndex(0);
            }
        } finally {
            sedangMemuatCombo = false;
        }
    }

    public boolean isInitialLoadComplete() {
        return initialLoadComplete;
    }

    private static final class InitialMenuData {
        private final List<KategoriMenu> kategori;
        private final List<MenuItem> menu;

        private InitialMenuData(List<KategoriMenu> kategori, List<MenuItem> menu) {
            this.kategori = kategori;
            this.menu = menu;
        }
    }

    private static final class MutationResult {
        private final List<MenuItem> menu;
        private final RuntimeException refreshError;

        private MutationResult(List<MenuItem> menu, RuntimeException refreshError) {
            this.menu = menu;
            this.refreshError = refreshError;
        }
    }

    public JPanel getMainMenuContainer() {
        return mainMenuContainer;
    }

    public RoundedPanel getMenuListPanel() {
        return menuListPanel;
    }

    public RoundedPanel getMenuFormPanel() {
        return menuFormPanel;
    }

    public StyledTable getTabelMenu() {
        return tabelMenu;
    }
}
