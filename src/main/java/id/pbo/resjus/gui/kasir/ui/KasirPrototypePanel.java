package id.pbo.resjus.gui.kasir.ui;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Window;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;

import id.pbo.resjus.gui.component.AlertBanner;
import id.pbo.resjus.gui.component.StatusBadge;
import id.pbo.resjus.gui.kasir.ui.KasirMockData.MockCartItem;
import id.pbo.resjus.gui.kasir.ui.KasirMockData.MockMenuItem;
import id.pbo.resjus.gui.kasir.ui.KasirMockData.MockReceiptSnapshot;
import id.pbo.resjus.gui.theme.ResJusTheme;

/**
 * Panel utama UI Prototype Modul Kasir ResJus (sepenuhnya lokal dengan mock data).
 */
public class KasirPrototypePanel extends JPanel {

    private static final String PESAN_PROTOTYPE_DEFAULT =
            "Prototype UI (Mock Data): seluruh interaksi hanya simulasi lokal dan belum terhubung ke backend atau database.";

    private final List<MockCartItem> keranjang;

    private AlertBanner bannerPrototype;
    private PanelDaftarMenuUI panelDaftarMenu;
    private PanelKeranjangUI panelKeranjang;
    private PanelRingkasanUI panelRingkasan;

    public KasirPrototypePanel() {
        this(KasirMockData.buatDaftarMenuContoh());
    }

    public KasirPrototypePanel(List<MockMenuItem> daftarMenuContoh) {
        this.keranjang = new ArrayList<>();

        setLayout(new BorderLayout(0, ResJusTheme.SPACE_16));
        setBackground(ResJusTheme.WORKSPACE_BG);
        setBorder(ResJusTheme.padding(
                ResJusTheme.SPACE_24,
                ResJusTheme.SPACE_24,
                ResJusTheme.SPACE_16,
                ResJusTheme.SPACE_24));

        buatHeader();
        buatAreaUtama(daftarMenuContoh);
        buatFooter();
        sinkronkanState(null);
    }

    private void buatHeader() {
        JPanel headerContainer = new JPanel(new BorderLayout(0, ResJusTheme.SPACE_12));
        headerContainer.setOpaque(false);

        JPanel headerAtas = new JPanel(new BorderLayout(ResJusTheme.SPACE_16, 0));
        headerAtas.setOpaque(false);

        JPanel teksHeader = new JPanel();
        teksHeader.setOpaque(false);
        teksHeader.setLayout(new BoxLayout(teksHeader, BoxLayout.Y_AXIS));

        JLabel eyebrow = new JLabel("KASIR / PROTOTYPE UI");
        eyebrow.setFont(ResJusTheme.fontBold(ResJusTheme.FONT_SIZE_SM));
        eyebrow.setForeground(ResJusTheme.PRIMARY_GREEN);
        eyebrow.setAlignmentX(LEFT_ALIGNMENT);

        JLabel judul = new JLabel("Kasir");
        judul.setName("labelJudulKasir");
        judul.setFont(ResJusTheme.fontBold(ResJusTheme.FONT_SIZE_HERO));
        judul.setForeground(ResJusTheme.TEXT_PRIMARY);
        judul.setAlignmentX(LEFT_ALIGNMENT);

        JLabel subjudul = new JLabel("Kelola pesanan dan pembayaran pelanggan.");
        subjudul.setName("labelSubjudulKasir");
        subjudul.setFont(ResJusTheme.fontRegular(ResJusTheme.FONT_SIZE_BODY));
        subjudul.setForeground(ResJusTheme.TEXT_SECONDARY);
        subjudul.setAlignmentX(LEFT_ALIGNMENT);

        teksHeader.add(eyebrow);
        teksHeader.add(Box.createVerticalStrut(ResJusTheme.SPACE_4));
        teksHeader.add(judul);
        teksHeader.add(Box.createVerticalStrut(ResJusTheme.SPACE_4));
        teksHeader.add(subjudul);

        StatusBadge badgePrototype = new StatusBadge("PROTOTYPE UI · MOCK DATA", StatusBadge.Tone.WARNING);
        badgePrototype.setName("badgePrototypeUI");
        JPanel kananHeader = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        kananHeader.setOpaque(false);
        kananHeader.add(badgePrototype);

        headerAtas.add(teksHeader, BorderLayout.CENTER);
        headerAtas.add(kananHeader, BorderLayout.EAST);

        bannerPrototype = new AlertBanner(PESAN_PROTOTYPE_DEFAULT, AlertBanner.Type.INFO);
        bannerPrototype.setName("bannerInfoPrototype");

        headerContainer.add(headerAtas, BorderLayout.NORTH);
        headerContainer.add(bannerPrototype, BorderLayout.SOUTH);

        add(headerContainer, BorderLayout.NORTH);
    }

    private void buatAreaUtama(List<MockMenuItem> daftarMenuContoh) {
        panelDaftarMenu = new PanelDaftarMenuUI(daftarMenuContoh, this::tambahKeKeranjang);
        panelKeranjang = new PanelKeranjangUI(
                this::tambahJumlahItem,
                this::kurangiJumlahItem,
                this::hapusItem,
                this::kosongkanKeranjang);
        panelRingkasan = new PanelRingkasanUI(
                this::bukaDialogPembayaran,
                this::bukaPreviewStrukLangsung);

        JPanel panelKiri = new JPanel(new GridBagLayout());
        panelKiri.setOpaque(false);

        GridBagConstraints gbcMenu = new GridBagConstraints();
        gbcMenu.gridx = 0;
        gbcMenu.gridy = 0;
        gbcMenu.weightx = 1.0;
        gbcMenu.weighty = 0.54;
        gbcMenu.fill = GridBagConstraints.BOTH;
        gbcMenu.insets = new Insets(0, 0, ResJusTheme.SPACE_16, 0);
        panelKiri.add(panelDaftarMenu, gbcMenu);

        GridBagConstraints gbcKeranjang = new GridBagConstraints();
        gbcKeranjang.gridx = 0;
        gbcKeranjang.gridy = 1;
        gbcKeranjang.weightx = 1.0;
        gbcKeranjang.weighty = 0.46;
        gbcKeranjang.fill = GridBagConstraints.BOTH;
        panelKiri.add(panelKeranjang, gbcKeranjang);

        JPanel areaUtama = new JPanel(new GridBagLayout());
        areaUtama.setOpaque(false);

        GridBagConstraints gbcKiri = new GridBagConstraints();
        gbcKiri.gridx = 0;
        gbcKiri.gridy = 0;
        gbcKiri.weightx = 0.64;
        gbcKiri.weighty = 1.0;
        gbcKiri.fill = GridBagConstraints.BOTH;
        gbcKiri.insets = new Insets(0, 0, 0, ResJusTheme.SPACE_16);
        areaUtama.add(panelKiri, gbcKiri);

        GridBagConstraints gbcKanan = new GridBagConstraints();
        gbcKanan.gridx = 1;
        gbcKanan.gridy = 0;
        gbcKanan.weightx = 0.36;
        gbcKanan.weighty = 1.0;
        gbcKanan.fill = GridBagConstraints.BOTH;
        areaUtama.add(panelRingkasan, gbcKanan);

        add(areaUtama, BorderLayout.CENTER);
    }

    private void buatFooter() {
        JLabel footerHint = new JLabel(
                "Catatan: Prototype UI tidak menyimpan pesanan, tidak mengurangi stok, dan tidak terhubung ke backend.");
        footerHint.setFont(ResJusTheme.fontRegular(ResJusTheme.FONT_SIZE_SM));
        footerHint.setForeground(ResJusTheme.TEXT_SECONDARY);
        add(footerHint, BorderLayout.SOUTH);
    }

    public void tambahKeKeranjang(MockMenuItem menu) {
        if (menu == null || !menu.isDapatDitambahkan()) {
            panelDaftarMenu.tampilkanPeringatan("Menu tidak tersedia atau stoknya 0.");
            return;
        }

        MockCartItem existing = cariDiKeranjang(menu.getKode());
        if (existing != null) {
            if (existing.getJumlah() >= menu.getStok()) {
                panelDaftarMenu.tampilkanPeringatan(
                        "Jumlah " + menu.getNama() + " sudah mencapai batas stok contoh (" + menu.getStok() + ").");
                return;
            }
            existing.setJumlah(existing.getJumlah() + 1);
        } else {
            keranjang.add(new MockCartItem(menu, 1));
        }

        panelDaftarMenu.sembunyikanBanner();
        panelKeranjang.sembunyikanBanner();
        bannerPrototype.setAlert(PESAN_PROTOTYPE_DEFAULT, AlertBanner.Type.INFO);
        sinkronkanState(menu.getKode());
    }

    public void tambahJumlahItem(String kodeMenu) {
        MockCartItem item = cariDiKeranjang(kodeMenu);
        if (item == null) {
            return;
        }
        if (item.getJumlah() >= item.getMenu().getStok()) {
            panelKeranjang.tampilkanPeringatan(
                    "Jumlah " + item.getMenu().getNama() + " sudah mencapai stok contoh ("
                            + item.getMenu().getStok() + ").");
            return;
        }
        item.setJumlah(item.getJumlah() + 1);
        panelKeranjang.sembunyikanBanner();
        sinkronkanState(kodeMenu);
    }

    public void kurangiJumlahItem(String kodeMenu) {
        MockCartItem item = cariDiKeranjang(kodeMenu);
        if (item == null) {
            return;
        }
        int jumlahBaru = item.getJumlah() - 1;
        if (jumlahBaru <= 0) {
            hapusItem(kodeMenu);
            return;
        }
        item.setJumlah(jumlahBaru);
        panelKeranjang.sembunyikanBanner();
        sinkronkanState(kodeMenu);
    }

    public void hapusItem(String kodeMenu) {
        Iterator<MockCartItem> iterator = keranjang.iterator();
        while (iterator.hasNext()) {
            if (iterator.next().getMenu().getKode().equals(kodeMenu)) {
                iterator.remove();
                break;
            }
        }
        panelKeranjang.sembunyikanBanner();
        sinkronkanState(null);
    }

    public void kosongkanKeranjang() {
        keranjang.clear();
        panelDaftarMenu.sembunyikanBanner();
        panelKeranjang.sembunyikanBanner();
        bannerPrototype.setAlert(PESAN_PROTOTYPE_DEFAULT, AlertBanner.Type.INFO);
        sinkronkanState(null);
    }

    private MockCartItem cariDiKeranjang(String kodeMenu) {
        if (kodeMenu == null) {
            return null;
        }
        for (MockCartItem item : keranjang) {
            if (kodeMenu.equals(item.getMenu().getKode())) {
                return item;
            }
        }
        return null;
    }

    private void sinkronkanState(String kodeFokus) {
        panelKeranjang.perbaruiTampilan(keranjang, kodeFokus);

        BigDecimal subtotal = BigDecimal.ZERO;
        for (MockCartItem item : keranjang) {
            subtotal = subtotal.add(item.getSubtotal());
        }
        panelRingkasan.setSubtotal(subtotal);
    }

    public MockReceiptSnapshot buatSnapshotSimulasi(
            BigDecimal uangDiterima,
            BigDecimal kembalian,
            boolean pembayaranSelesai) {
        List<MockCartItem> salinanItem = new ArrayList<>();
        for (MockCartItem item : keranjang) {
            salinanItem.add(new MockCartItem(item.getMenu(), item.getJumlah()));
        }

        return new MockReceiptSnapshot(
                "SIMULASI-CONTOH",
                panelRingkasan.getTipePesananTerpilih(),
                panelRingkasan.getNomorMeja(),
                salinanItem,
                panelRingkasan.getSubtotalSaatIni(),
                panelRingkasan.getDiskonPersenSaatIni(),
                panelRingkasan.getNominalDiskonSaatIni(),
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                panelRingkasan.getTotalSaatIni(),
                "Tunai (Simulasi)",
                uangDiterima,
                kembalian,
                pembayaranSelesai);
    }

    private void bukaDialogPembayaran() {
        if (keranjang.isEmpty() || !panelRingkasan.isDiskonValid()) {
            return;
        }
        Window owner = SwingUtilities.getWindowAncestor(this);
        DialogPembayaranUI dialog = new DialogPembayaranUI(owner, panelRingkasan.getTotalSaatIni());
        dialog.setVisible(true);

        if (dialog.isDikonfirmasi()) {
            bannerPrototype.setAlert(
                    "Simulasi pembayaran tunai selesai — preview struk ditampilkan secara lokal (tidak disimpan).",
                    AlertBanner.Type.SUCCESS);
            MockReceiptSnapshot snapshot = buatSnapshotSimulasi(
                    dialog.getUangDiterimaValid(),
                    dialog.getKembalianValid(),
                    true);
            DialogPreviewStrukUI preview = new DialogPreviewStrukUI(owner, snapshot);
            preview.setVisible(true);
        }
    }

    private void bukaPreviewStrukLangsung() {
        if (keranjang.isEmpty() || !panelRingkasan.isDiskonValid()) {
            return;
        }
        Window owner = SwingUtilities.getWindowAncestor(this);
        MockReceiptSnapshot snapshot = buatSnapshotSimulasi(null, null, false);
        DialogPreviewStrukUI preview = new DialogPreviewStrukUI(owner, snapshot);
        preview.setVisible(true);
    }

    public List<MockCartItem> getKeranjang() {
        return List.copyOf(keranjang);
    }

    public PanelDaftarMenuUI getPanelDaftarMenu() {
        return panelDaftarMenu;
    }

    public PanelKeranjangUI getPanelKeranjang() {
        return panelKeranjang;
    }

    public PanelRingkasanUI getPanelRingkasan() {
        return panelRingkasan;
    }

    public AlertBanner getBannerPrototype() {
        return bannerPrototype;
    }
}

