package id.pbo.resjus.gui.kasir.ui;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableColumnModel;

import id.pbo.resjus.gui.component.ActionButton;
import id.pbo.resjus.gui.component.AlertBanner;
import id.pbo.resjus.gui.component.ContentStatePanel;
import id.pbo.resjus.gui.component.RoundedPanel;
import id.pbo.resjus.gui.component.StyledTable;
import id.pbo.resjus.gui.kasir.ui.KasirMockData.MockCartItem;
import id.pbo.resjus.gui.theme.ResJusTheme;

/**
 * Panel Keranjang Pesanan untuk mengelola item pilihan secara lokal di UI.
 */
public class PanelKeranjangUI extends RoundedPanel {

    private static final int COL_NAMA = 0;
    private static final int COL_HARGA = 1;
    private static final int COL_JUMLAH = 2;
    private static final int COL_SUBTOTAL = 3;

    private static final String CARD_TABLE = "TABLE";
    private static final String CARD_STATE = "STATE";

    private final Consumer<String> onTambahJumlah;
    private final Consumer<String> onKurangiJumlah;
    private final Consumer<String> onHapusItem;
    private final Runnable onKosongkanKeranjang;

    private List<MockCartItem> itemsAktif;

    private JLabel labelRingkasan;
    private ActionButton btnKosongkan;
    private AlertBanner bannerKeranjang;
    private DefaultTableModel modelTabel;
    private StyledTable tabelKeranjang;
    private CardLayout cardLayout;
    private JPanel areaKonten;
    private ContentStatePanel statePanel;

    private JLabel labelItemTerpilih;
    private ActionButton btnKurang;
    private ActionButton btnTambah;
    private ActionButton btnHapusItem;

    public PanelKeranjangUI(
            Consumer<String> onTambahJumlah,
            Consumer<String> onKurangiJumlah,
            Consumer<String> onHapusItem,
            Runnable onKosongkanKeranjang) {
        super(
                ResJusTheme.SURFACE_WHITE,
                ResJusTheme.BORDER_SUBTLE,
                ResJusTheme.RADIUS_MD,
                ResJusTheme.SPACE_16);
        this.onTambahJumlah = Objects.requireNonNull(onTambahJumlah, "Handler tambah jumlah tidak boleh null.");
        this.onKurangiJumlah = Objects.requireNonNull(onKurangiJumlah, "Handler kurangi jumlah tidak boleh null.");
        this.onHapusItem = Objects.requireNonNull(onHapusItem, "Handler hapus item tidak boleh null.");
        this.onKosongkanKeranjang = Objects.requireNonNull(
                onKosongkanKeranjang,
                "Handler kosongkan keranjang tidak boleh null.");

        setLayout(new BorderLayout(0, ResJusTheme.SPACE_12));
        buatKomponen();
        pasangEvent();
        perbaruiTampilan(List.of(), null);
    }

    private void buatKomponen() {
        JPanel headerBar = new JPanel(new BorderLayout(ResJusTheme.SPACE_12, 0));
        headerBar.setOpaque(false);

        JPanel teksHeader = new JPanel();
        teksHeader.setOpaque(false);
        teksHeader.setLayout(new BoxLayout(teksHeader, BoxLayout.Y_AXIS));

        JLabel judul = new JLabel("Keranjang Pesanan");
        judul.setFont(ResJusTheme.fontBold(ResJusTheme.FONT_SIZE_SECTION));
        judul.setForeground(ResJusTheme.TEXT_PRIMARY);
        judul.setAlignmentX(LEFT_ALIGNMENT);

        labelRingkasan = new JLabel("Belum ada item dalam pesanan.");
        labelRingkasan.setName("labelRingkasanKeranjang");
        labelRingkasan.setFont(ResJusTheme.fontRegular(ResJusTheme.FONT_SIZE_SM));
        labelRingkasan.setForeground(ResJusTheme.TEXT_SECONDARY);
        labelRingkasan.setAlignmentX(LEFT_ALIGNMENT);

        teksHeader.add(judul);
        teksHeader.add(Box.createVerticalStrut(ResJusTheme.SPACE_4));
        teksHeader.add(labelRingkasan);

        btnKosongkan = new ActionButton("Kosongkan", ActionButton.Variant.SECONDARY);
        btnKosongkan.setName("btnKosongkanKeranjang");
        JPanel panelKosongkan = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        panelKosongkan.setOpaque(false);
        panelKosongkan.add(btnKosongkan);

        headerBar.add(teksHeader, BorderLayout.CENTER);
        headerBar.add(panelKosongkan, BorderLayout.EAST);

        bannerKeranjang = new AlertBanner();
        bannerKeranjang.setName("bannerKeranjang");
        bannerKeranjang.setVisible(false);

        JPanel panelAtas = new JPanel();
        panelAtas.setOpaque(false);
        panelAtas.setLayout(new BoxLayout(panelAtas, BoxLayout.Y_AXIS));
        headerBar.setAlignmentX(LEFT_ALIGNMENT);
        bannerKeranjang.setAlignmentX(LEFT_ALIGNMENT);
        panelAtas.add(headerBar);
        panelAtas.add(Box.createVerticalStrut(ResJusTheme.SPACE_8));
        panelAtas.add(bannerKeranjang);

        modelTabel = new DefaultTableModel(
                new String[] { "MENU", "HARGA SATUAN", "JUMLAH", "SUBTOTAL" },
                0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        tabelKeranjang = new StyledTable(modelTabel);
        tabelKeranjang.setName("tabelKeranjang");
        tabelKeranjang.setAutoCreateRowSorter(false);
        tabelKeranjang.alignRight(COL_HARGA);
        tabelKeranjang.alignRight(COL_JUMLAH);
        tabelKeranjang.alignRight(COL_SUBTOTAL);
        aturLebarKolom();

        JScrollPane scrollTabel = tabelKeranjang.wrapInScrollPane();
        scrollTabel.setPreferredSize(new Dimension(0, 170));

        statePanel = new ContentStatePanel();
        statePanel.setName("stateKeranjang");
        statePanel.showEmpty(
                "Keranjang masih kosong",
                "Pilih menu dari Daftar Menu, lalu klik Tambah untuk memulai simulasi.");

        cardLayout = new CardLayout();
        areaKonten = new JPanel(cardLayout);
        areaKonten.setOpaque(false);
        areaKonten.add(scrollTabel, CARD_TABLE);
        areaKonten.add(statePanel, CARD_STATE);

        JPanel footer = new JPanel(new BorderLayout(ResJusTheme.SPACE_12, 0));
        footer.setOpaque(false);

        labelItemTerpilih = new JLabel("Pilih baris item di keranjang untuk ubah jumlah atau hapus.");
        labelItemTerpilih.setName("labelItemKeranjangTerpilih");
        labelItemTerpilih.setFont(ResJusTheme.fontRegular(ResJusTheme.FONT_SIZE_SM));
        labelItemTerpilih.setForeground(ResJusTheme.TEXT_SECONDARY);

        btnKurang = new ActionButton("- Kurangi", ActionButton.Variant.SECONDARY);
        btnKurang.setName("btnKurangiItem");

        btnTambah = new ActionButton("+ Tambah", ActionButton.Variant.SECONDARY);
        btnTambah.setName("btnTambahItem");

        btnHapusItem = new ActionButton("Hapus Item", ActionButton.Variant.DANGER);
        btnHapusItem.setName("btnHapusItem");

        JPanel panelAksiItem = new JPanel(new FlowLayout(FlowLayout.RIGHT, ResJusTheme.SPACE_8, 0));
        panelAksiItem.setOpaque(false);
        panelAksiItem.add(btnKurang);
        panelAksiItem.add(btnTambah);
        panelAksiItem.add(btnHapusItem);

        footer.add(labelItemTerpilih, BorderLayout.CENTER);
        footer.add(panelAksiItem, BorderLayout.EAST);

        add(panelAtas, BorderLayout.NORTH);
        add(areaKonten, BorderLayout.CENTER);
        add(footer, BorderLayout.SOUTH);
    }

    private void aturLebarKolom() {
        TableColumnModel columns = tabelKeranjang.getColumnModel();
        columns.getColumn(COL_NAMA).setPreferredWidth(210);
        columns.getColumn(COL_HARGA).setPreferredWidth(115);
        columns.getColumn(COL_JUMLAH).setPreferredWidth(75);
        columns.getColumn(COL_SUBTOTAL).setPreferredWidth(120);
    }

    private void pasangEvent() {
        tabelKeranjang.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                perbaruiStatusTombolAksi();
            }
        });

        btnTambah.addActionListener(e -> {
            String kode = getKodeItemTerpilih();
            if (kode != null) {
                onTambahJumlah.accept(kode);
            }
        });

        btnKurang.addActionListener(e -> {
            String kode = getKodeItemTerpilih();
            if (kode != null) {
                onKurangiJumlah.accept(kode);
            }
        });

        btnHapusItem.addActionListener(e -> {
            String kode = getKodeItemTerpilih();
            if (kode != null) {
                onHapusItem.accept(kode);
            }
        });

        btnKosongkan.addActionListener(e -> onKosongkanKeranjang.run());
    }

    public void perbaruiTampilan(List<MockCartItem> items, String kodeFokus) {
        this.itemsAktif = items == null ? List.of() : List.copyOf(items);
        modelTabel.setRowCount(0);

        int totalPorsi = 0;
        int indeksFokus = -1;
        for (int i = 0; i < this.itemsAktif.size(); i++) {
            MockCartItem item = this.itemsAktif.get(i);
            totalPorsi += item.getJumlah();
            modelTabel.addRow(new Object[] {
                    item.getMenu().getNama(),
                    KasirMockData.formatRupiah(item.getMenu().getHarga()),
                    item.getJumlah(),
                    KasirMockData.formatRupiah(item.getSubtotal())
            });
            if (kodeFokus != null && kodeFokus.equals(item.getMenu().getKode())) {
                indeksFokus = i;
            }
        }

        if (this.itemsAktif.isEmpty()) {
            labelRingkasan.setText("Belum ada item dalam pesanan.");
            btnKosongkan.setEnabled(false);
            cardLayout.show(areaKonten, CARD_STATE);
            sembunyikanBanner();
        } else {
            labelRingkasan.setText(this.itemsAktif.size() + " jenis item \u00B7 " + totalPorsi + " porsi");
            btnKosongkan.setEnabled(true);
            cardLayout.show(areaKonten, CARD_TABLE);

            int barisDipilih = indeksFokus >= 0 ? indeksFokus : 0;
            tabelKeranjang.setRowSelectionInterval(barisDipilih, barisDipilih);
        }

        perbaruiStatusTombolAksi();
    }

    private String getKodeItemTerpilih() {
        int row = tabelKeranjang.getSelectedRow();
        if (row < 0 || itemsAktif == null || row >= itemsAktif.size()) {
            return null;
        }
        return itemsAktif.get(row).getMenu().getKode();
    }

    private void perbaruiStatusTombolAksi() {
        int row = tabelKeranjang.getSelectedRow();
        boolean adaPilihan = row >= 0 && itemsAktif != null && row < itemsAktif.size();

        btnKurang.setEnabled(adaPilihan);
        btnTambah.setEnabled(adaPilihan);
        btnHapusItem.setEnabled(adaPilihan);

        if (!adaPilihan) {
            labelItemTerpilih.setText(
                    itemsAktif == null || itemsAktif.isEmpty()
                            ? "Keranjang masih kosong."
                            : "Pilih baris item di keranjang untuk ubah jumlah atau hapus.");
            return;
        }

        MockCartItem item = itemsAktif.get(row);
        labelItemTerpilih.setText(
                item.getMenu().getNama() + " (" + item.getJumlah() + " porsi)");
    }

    public void tampilkanPeringatan(String pesan) {
        bannerKeranjang.setAlert(pesan, AlertBanner.Type.WARNING);
        bannerKeranjang.setVisible(true);
        revalidate();
        repaint();
    }

    public void sembunyikanBanner() {
        if (bannerKeranjang.isVisible()) {
            bannerKeranjang.setVisible(false);
            revalidate();
            repaint();
        }
    }

    public StyledTable getTabelKeranjang() {
        return tabelKeranjang;
    }

    public ActionButton getBtnKurang() {
        return btnKurang;
    }

    public ActionButton getBtnTambah() {
        return btnTambah;
    }

    public ActionButton getBtnHapusItem() {
        return btnHapusItem;
    }

    public ActionButton getBtnKosongkan() {
        return btnKosongkan;
    }
}

