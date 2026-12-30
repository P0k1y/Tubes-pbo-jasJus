package id.pbo.resjus.gui.kasir.ui;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.function.Consumer;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableColumnModel;

import id.pbo.resjus.gui.component.ActionButton;
import id.pbo.resjus.gui.component.AlertBanner;
import id.pbo.resjus.gui.component.ContentStatePanel;
import id.pbo.resjus.gui.component.RoundedPanel;
import id.pbo.resjus.gui.component.StyledComboBox;
import id.pbo.resjus.gui.component.StyledTable;
import id.pbo.resjus.gui.component.StyledTextField;
import id.pbo.resjus.gui.kasir.ui.KasirMockData.MockMenuItem;
import id.pbo.resjus.gui.theme.ResJusTheme;

/**
 * Panel Daftar Menu untuk prototype Kasir (pencarian, filter kategori, tabel
 * menu, dan tombol Tambah).
 */
public class PanelDaftarMenuUI extends RoundedPanel {

    private static final int COL_KODE = 0;
    private static final int COL_NAMA = 1;
    private static final int COL_KATEGORI = 2;
    private static final int COL_HARGA = 3;
    private static final int COL_STOK = 4;
    private static final int COL_STATUS = 5;
    private static final int COL_AKSI = 6;

    private static final String OPSI_SEMUA_KATEGORI = "Semua kategori";
    private static final String CARD_TABLE = "TABLE";
    private static final String CARD_STATE = "STATE";

    private final List<MockMenuItem> semuaMenu;
    private final List<MockMenuItem> menuTersaring;
    private final Consumer<MockMenuItem> onTambahMenu;

    private StyledTextField txtCari;
    private StyledComboBox<String> cmbKategori;
    private AlertBanner bannerInfo;
    private DefaultTableModel modelTabel;
    private StyledTable tabelMenu;
    private CardLayout cardLayout;
    private JPanel areaKonten;
    private ContentStatePanel statePanel;
    private JLabel labelTerpilih;
    private ActionButton btnTambah;

    public PanelDaftarMenuUI(
            List<MockMenuItem> daftarMenu,
            Consumer<MockMenuItem> onTambahMenu) {
        super(
                ResJusTheme.SURFACE_WHITE,
                ResJusTheme.BORDER_SUBTLE,
                ResJusTheme.RADIUS_MD,
                ResJusTheme.SPACE_16);
        this.semuaMenu = new ArrayList<>(Objects.requireNonNull(daftarMenu, "Daftar menu tidak boleh null."));
        this.menuTersaring = new ArrayList<>();
        this.onTambahMenu = Objects.requireNonNull(onTambahMenu, "Handler tambah menu tidak boleh null.");

        setLayout(new BorderLayout(0, ResJusTheme.SPACE_12));
        buatKomponen();
        pasangEvent();
        muatKategori();
        terapkanFilter();
    }

    private void buatKomponen() {
        JPanel header = new JPanel();
        header.setOpaque(false);
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));

        JLabel judul = new JLabel("Daftar Menu");
        judul.setFont(ResJusTheme.fontBold(ResJusTheme.FONT_SIZE_SECTION));
        judul.setForeground(ResJusTheme.TEXT_PRIMARY);
        judul.setAlignmentX(LEFT_ALIGNMENT);

        JLabel subjudul = new JLabel("Cari berdasarkan kode atau nama menu, filter kategori, lalu klik Tambah.");
        subjudul.setFont(ResJusTheme.fontRegular(ResJusTheme.FONT_SIZE_SM));
        subjudul.setForeground(ResJusTheme.TEXT_SECONDARY);
        subjudul.setAlignmentX(LEFT_ALIGNMENT);

        header.add(judul);
        header.add(Box.createVerticalStrut(ResJusTheme.SPACE_4));
        header.add(subjudul);

        JPanel toolbar = new JPanel(new GridBagLayout());
        toolbar.setOpaque(false);

        txtCari = new StyledTextField(16, "Cari kode atau nama menu...");
        txtCari.setName("txtCariMenu");
        cmbKategori = new StyledComboBox<>();
        cmbKategori.setName("cmbFilterKategori");

        GridBagConstraints c = new GridBagConstraints();
        c.gridy = 0;
        c.anchor = GridBagConstraints.WEST;
        c.insets = new Insets(0, 0, ResJusTheme.SPACE_4, ResJusTheme.SPACE_12);

        c.gridx = 0;
        c.weightx = 0.65;
        toolbar.add(buatLabelField("Pencarian"), c);

        c.gridx = 1;
        c.weightx = 0.35;
        c.insets = new Insets(0, 0, ResJusTheme.SPACE_4, 0);
        toolbar.add(buatLabelField("Kategori"), c);

        c.gridy = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(0, 0, 0, ResJusTheme.SPACE_12);

        c.gridx = 0;
        c.weightx = 0.65;
        toolbar.add(txtCari, c);

        c.gridx = 1;
        c.weightx = 0.35;
        c.insets = new Insets(0, 0, 0, 0);
        toolbar.add(cmbKategori, c);

        bannerInfo = new AlertBanner();
        bannerInfo.setName("bannerDaftarMenu");
        bannerInfo.setVisible(false);

        JPanel panelAtas = new JPanel();
        panelAtas.setOpaque(false);
        panelAtas.setLayout(new BoxLayout(panelAtas, BoxLayout.Y_AXIS));
        header.setAlignmentX(LEFT_ALIGNMENT);
        toolbar.setAlignmentX(LEFT_ALIGNMENT);
        bannerInfo.setAlignmentX(LEFT_ALIGNMENT);

        panelAtas.add(header);
        panelAtas.add(Box.createVerticalStrut(ResJusTheme.SPACE_12));
        panelAtas.add(toolbar);
        panelAtas.add(Box.createVerticalStrut(ResJusTheme.SPACE_8));
        panelAtas.add(bannerInfo);

        modelTabel = new DefaultTableModel(
                new String[] { "KODE", "NAMA MENU", "KATEGORI", "HARGA", "STOK", "STATUS", "AKSI" },
                0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        tabelMenu = new StyledTable(modelTabel);
        tabelMenu.setName("tabelDaftarMenu");
        tabelMenu.alignRight(COL_HARGA);
        tabelMenu.alignRight(COL_STOK);
        tabelMenu.useStatusBadgeRenderer(COL_STATUS);
        tabelMenu.getColumnModel().getColumn(COL_AKSI).setCellRenderer(new AksiCellRenderer());
        aturLebarKolom();

        JScrollPane scrollTabel = tabelMenu.wrapInScrollPane();
        scrollTabel.setPreferredSize(new Dimension(0, 230));
        scrollTabel.setHorizontalScrollBarPolicy(
                JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        scrollTabel.setVerticalScrollBarPolicy(
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);

        statePanel = new ContentStatePanel();
        statePanel.setName("stateDaftarMenu");

        cardLayout = new CardLayout();
        areaKonten = new JPanel(cardLayout);
        areaKonten.setOpaque(false);
        areaKonten.add(scrollTabel, CARD_TABLE);
        areaKonten.add(statePanel, CARD_STATE);

        JPanel footer = new JPanel(new BorderLayout(ResJusTheme.SPACE_12, 0));
        footer.setOpaque(false);

        labelTerpilih = new JLabel("Pilih menu yang tersedia untuk ditambahkan ke keranjang.");
        labelTerpilih.setName("labelMenuTerpilih");
        labelTerpilih.setFont(ResJusTheme.fontRegular(ResJusTheme.FONT_SIZE_SM));
        labelTerpilih.setForeground(ResJusTheme.TEXT_SECONDARY);

        btnTambah = new ActionButton("Tambah", ActionButton.Variant.PRIMARY);
        btnTambah.setName("btnTambahMenu");
        btnTambah.setEnabled(false);

        JPanel panelTombol = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        panelTombol.setOpaque(false);
        panelTombol.add(btnTambah);

        footer.add(labelTerpilih, BorderLayout.CENTER);
        footer.add(panelTombol, BorderLayout.EAST);

        add(panelAtas, BorderLayout.NORTH);
        add(areaKonten, BorderLayout.CENTER);
        add(footer, BorderLayout.SOUTH);
    }

    private JLabel buatLabelField(String teks) {
        JLabel label = new JLabel(teks);
        label.setFont(ResJusTheme.fontBold(ResJusTheme.FONT_SIZE_SM));
        label.setForeground(ResJusTheme.TEXT_SECONDARY);
        return label;
    }

    private void aturLebarKolom() {
        tabelMenu.setAutoResizeMode(JTable.AUTO_RESIZE_ALL_COLUMNS);

        TableColumnModel columns = tabelMenu.getColumnModel();

        columns.getColumn(COL_KODE).setPreferredWidth(68);
        columns.getColumn(COL_NAMA).setPreferredWidth(155);
        columns.getColumn(COL_KATEGORI).setPreferredWidth(105);
        columns.getColumn(COL_HARGA).setPreferredWidth(100);
        columns.getColumn(COL_STOK).setPreferredWidth(58);
        columns.getColumn(COL_STATUS).setPreferredWidth(110);
        columns.getColumn(COL_AKSI).setPreferredWidth(90);
    }

    private void muatKategori() {
        Set<String> kategoriUnik = new LinkedHashSet<>();
        for (MockMenuItem item : semuaMenu) {
            kategoriUnik.add(item.getKategori());
        }
        cmbKategori.removeAllItems();
        cmbKategori.addItem(OPSI_SEMUA_KATEGORI);
        for (String kategori : kategoriUnik) {
            cmbKategori.addItem(kategori);
        }
    }

    private void pasangEvent() {
        txtCari.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                terapkanFilter();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                terapkanFilter();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                terapkanFilter();
            }
        });

        cmbKategori.addActionListener(e -> terapkanFilter());

        tabelMenu.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                perbaruiStatusPilihan();
            }
        });

        tabelMenu.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                int viewRow = tabelMenu.rowAtPoint(e.getPoint());
                int viewCol = tabelMenu.columnAtPoint(e.getPoint());
                if (viewRow < 0) {
                    return;
                }
                int modelCol = tabelMenu.convertColumnIndexToModel(viewCol);
                if (modelCol == COL_AKSI || e.getClickCount() == 2) {
                    MockMenuItem item = ambilMenuPadaBaris(viewRow);
                    if (item != null) {
                        cobaTambahMenu(item);
                    }
                }
            }
        });

        btnTambah.addActionListener(e -> {
            MockMenuItem item = getMenuTerpilih();
            if (item != null) {
                cobaTambahMenu(item);
            }
        });
    }

    public void terapkanFilter() {
        String kataKunci = txtCari.getText() == null
                ? ""
                : txtCari.getText().trim().toLowerCase(Locale.ROOT);
        Object kategoriObj = cmbKategori.getSelectedItem();
        String kategoriDipilih = kategoriObj == null ? OPSI_SEMUA_KATEGORI : kategoriObj.toString();

        menuTersaring.clear();
        modelTabel.setRowCount(0);

        for (MockMenuItem item : semuaMenu) {
            boolean cocokKategori = OPSI_SEMUA_KATEGORI.equals(kategoriDipilih)
                    || item.getKategori().equalsIgnoreCase(kategoriDipilih);
            boolean cocokCari = kataKunci.isEmpty()
                    || item.getKode().toLowerCase(Locale.ROOT).contains(kataKunci)
                    || item.getNama().toLowerCase(Locale.ROOT).contains(kataKunci);

            if (cocokKategori && cocokCari) {
                menuTersaring.add(item);
                modelTabel.addRow(new Object[] {
                        item.getKode(),
                        item.getNama(),
                        item.getKategori(),
                        KasirMockData.formatRupiah(item.getHarga()),
                        item.getStok(),
                        item.getStatusLabel(),
                        item.isDapatDitambahkan() ? "+ Tambah" : "Nonaktif"
                });
            }
        }

        if (menuTersaring.isEmpty()) {
            statePanel.showEmpty(
                    "Menu tidak ditemukan",
                    "Ubah kata kunci pencarian atau pilih kategori lain.");
            cardLayout.show(areaKonten, CARD_STATE);
        } else {
            cardLayout.show(areaKonten, CARD_TABLE);
        }

        perbaruiStatusPilihan();
    }

    private MockMenuItem ambilMenuPadaBaris(int viewRow) {
        if (viewRow < 0 || viewRow >= tabelMenu.getRowCount()) {
            return null;
        }
        int modelRow = tabelMenu.convertRowIndexToModel(viewRow);
        if (modelRow < 0 || modelRow >= menuTersaring.size()) {
            return null;
        }
        return menuTersaring.get(modelRow);
    }

    public MockMenuItem getMenuTerpilih() {
        return ambilMenuPadaBaris(tabelMenu.getSelectedRow());
    }

    private void perbaruiStatusPilihan() {
        MockMenuItem item = getMenuTerpilih();
        if (item == null) {
            labelTerpilih.setText("Pilih menu yang tersedia untuk ditambahkan ke keranjang.");
            btnTambah.setEnabled(false);
            return;
        }

        if (!item.isDapatDitambahkan()) {
            String alasan = !item.isTersedia() ? "sedang tidak tersedia" : "stoknya habis";
            labelTerpilih.setText(item.getNama() + " (" + alasan + ") — tidak dapat ditambahkan.");
            btnTambah.setEnabled(false);
            return;
        }

        labelTerpilih.setText(
                item.getNama() + " · " + KasirMockData.formatRupiah(item.getHarga())
                        + " · Stok contoh: " + item.getStok());
        btnTambah.setEnabled(true);
    }

    private void cobaTambahMenu(MockMenuItem item) {
        if (!item.isDapatDitambahkan()) {
            tampilkanPeringatan(
                    item.getNama() + " tidak dapat ditambahkan karena "
                            + (!item.isTersedia() ? "statusnya tidak tersedia." : "stoknya 0."));
            return;
        }
        sembunyikanBanner();
        onTambahMenu.accept(item);
    }

    public void tampilkanPeringatan(String pesan) {
        bannerInfo.setAlert(pesan, AlertBanner.Type.WARNING);
        bannerInfo.setVisible(true);
        revalidate();
        repaint();
    }

    public void sembunyikanBanner() {
        if (bannerInfo.isVisible()) {
            bannerInfo.setVisible(false);
            revalidate();
            repaint();
        }
    }

    public StyledTable getTabelMenu() {
        return tabelMenu;
    }

    public StyledTextField getTxtCari() {
        return txtCari;
    }

    public StyledComboBox<String> getCmbKategori() {
        return cmbKategori;
    }

    public ActionButton getBtnTambah() {
        return btnTambah;
    }

    private static final class AksiCellRenderer extends DefaultTableCellRenderer {

        @Override
        public Component getTableCellRendererComponent(
                JTable table,
                Object value,
                boolean isSelected,
                boolean hasFocus,
                int row,
                int column) {
            super.getTableCellRendererComponent(table, value, isSelected, false, row, column);
            String teks = value == null ? "" : value.toString();
            boolean aktif = "+ Tambah".equals(teks);
            setHorizontalAlignment(SwingConstants.CENTER);
            setFont(ResJusTheme.fontBold(ResJusTheme.FONT_SIZE_SM));
            setBorder(ResJusTheme.padding(
                    ResJusTheme.SPACE_4,
                    ResJusTheme.SPACE_8,
                    ResJusTheme.SPACE_4,
                    ResJusTheme.SPACE_8));
            if (aktif) {
                setForeground(ResJusTheme.PRIMARY_GREEN);
                setBackground(isSelected ? table.getSelectionBackground() : ResJusTheme.SOFT_GREEN_BG);
            } else {
                setForeground(ResJusTheme.DISABLED_TEXT);
                setBackground(isSelected ? table.getSelectionBackground() : ResJusTheme.DISABLED_BG);
            }
            return this;
        }
    }
}
