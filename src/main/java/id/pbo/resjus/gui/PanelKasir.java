package id.pbo.resjus.gui;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.NumberFormat;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import java.util.logging.Level;
import java.util.logging.Logger;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;

import id.pbo.resjus.gui.component.ActionButton;
import id.pbo.resjus.gui.component.AlertBanner;
import id.pbo.resjus.gui.component.ContentStatePanel;
import id.pbo.resjus.gui.component.RoundedPanel;
import id.pbo.resjus.gui.component.StyledComboBox;
import id.pbo.resjus.gui.component.StyledTable;
import id.pbo.resjus.gui.component.StyledTextField;
import id.pbo.resjus.gui.theme.ResJusTheme;
import id.pbo.resjus.model.DetailPesanan;
import id.pbo.resjus.model.Kasir;
import id.pbo.resjus.model.MenuItem;
import id.pbo.resjus.model.MetodePembayaran;
import id.pbo.resjus.model.Pembayaran;
import id.pbo.resjus.model.PembayaranNonTunai;
import id.pbo.resjus.model.PembayaranTunai;
import id.pbo.resjus.model.Pesanan;
import id.pbo.resjus.model.TipePesanan;
import id.pbo.resjus.repository.MenuRepository;
import id.pbo.resjus.service.PembayaranService;
import id.pbo.resjus.service.StrukFormatter;

/**
 * Layar Kasir ResJus: keranjang pesanan sementara (DINE_IN/TAKEAWAY, nomor meja
 * opsional,
 * tambah/ubah jumlah/hapus item, batal) dan pembayaran Tunai / Non-Tunai manual
 * (QRIS/Transfer).
 * - Operasi DB (pencarian menu & simpan pembayaran) memakai
 * {@link SwingWorker}.
 * - Kebijakan pajak & service charge sementara ditetapkan Rp0 hingga disepakati
 * kelompok.
 * - Tidak ada data disimpan ke database sebelum pembayaran berhasil
 * dikonfirmasi.
 */
public class PanelKasir extends JPanel {

    private static final Logger LOGGER = Logger.getLogger(PanelKasir.class.getName());
    private static final int JEDA_PENCARIAN_KATALOG_MS = 250;

    @FunctionalInterface
    public interface KonfirmasiNonTunaiHandler {
        boolean konfirmasi(MetodePembayaran metode, BigDecimal total);
    }

    private final MenuRepository menuRepository;
    private final PembayaranService pembayaranService;
    private Kasir kasirAktif;
    private final List<DetailPesanan> keranjang = new ArrayList<>();
    private final NumberFormat rupiah;

    private KonfirmasiNonTunaiHandler konfirmasiNonTunaiHandler;
    private Consumer<StrukFormatter.Data> strukHandler;
    private Consumer<Pesanan> onLanjutPembayaran;
    private Runnable onPembayaranBerhasil;

    /** True ketika penyimpanan pembayaran sedang berjalan. */
    private boolean sedangMembayar = false;

    /** True ketika pencarian menu untuk penambahan item sedang berjalan. */
    private boolean sedangMencariMenu = false;

    /** Latch untuk membantu pengujian menunggu SwingWorker selesai. */
    private volatile CountDownLatch workerLatch;
    private volatile CountDownLatch katalogWorkerLatch;
    private int versiPencarianKatalog;
    private boolean katalogDimuat;
    private String kataKunciKatalogTerakhir = "";
    private boolean memperbaruiKodeMenu;

    // Komponen pemesanan & keranjang
    private StyledComboBox<TipePesanan> cmbTipe;
    private StyledTextField txtNomorMeja;
    private StyledTextField txtCatatanPesanan;
    private StyledTextField txtKode;
    private JSpinner spnJumlah;
    private StyledTextField txtCatatanItem;
    private ActionButton btnTambah;
    private ActionButton btnUbah;
    private ActionButton btnHapus;
    private ActionButton btnBatal;
    private DefaultTableModel modelKeranjang;
    private StyledTable tabelKeranjang;
    private JLabel lblSubtotal;
    private StyledTextField txtCariKatalog;
    private DefaultTableModel modelKatalog;
    private StyledTable tabelKatalog;
    private CardLayout layoutKontenKatalog;
    private JPanel areaKontenKatalog;
    private ContentStatePanel stateKatalog;
    private JLabel lblMenuTerpilih;
    private javax.swing.Timer timerPencarianKatalog;
    private List<MenuItem> hasilKatalog = new ArrayList<>();
    private MenuItem menuTerpilih;

    // Komponen pembayaran
    private AlertBanner banner;
    private StyledTextField txtDiskon;
    private StyledTextField txtPajak;
    private StyledTextField txtService;
    private JRadioButton rbTunai;
    private JRadioButton rbNonTunai;
    private StyledComboBox<MetodePembayaran> cmbJenisNonTunai;
    private StyledTextField txtUang;
    private StyledTextField txtReferensi;
    private ActionButton btnBayar;
    private ActionButton btnLanjut;
    private JLabel lblTotal;
    private JLabel lblKembalian;

    public PanelKasir(
            MenuRepository menuRepository,
            PembayaranService pembayaranService,
            Kasir kasirAktif) {
        this.menuRepository = Objects.requireNonNull(
                menuRepository, "Repository menu tidak boleh null.");
        this.pembayaranService = Objects.requireNonNull(
                pembayaranService, "Service pembayaran tidak boleh null.");
        this.kasirAktif = Objects.requireNonNull(
                kasirAktif, "Kasir aktif tidak boleh null.");
        this.rupiah = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("id-ID"));
        this.rupiah.setMinimumFractionDigits(0);
        this.rupiah.setMaximumFractionDigits(2);

        this.konfirmasiNonTunaiHandler = (metode, total) -> {
            int pilihan = JOptionPane.showConfirmDialog(
                    this,
                    "Pastikan pelanggan telah membayar via " + metode.name()
                            + " sebesar " + rupiah.format(total)
                            + ".\nKonfirmasi pembayaran sudah diterima?",
                    "Konfirmasi Pembayaran Non-Tunai",
                    JOptionPane.YES_NO_OPTION,
                    JOptionPane.QUESTION_MESSAGE);
            return pilihan == JOptionPane.YES_OPTION;
        };
        this.strukHandler = data -> SwingUtilities.invokeLater(
                () -> new StrukDialog(SwingUtilities.getWindowAncestor(this), data).setVisible(true));

        setLayout(new BorderLayout());
        setBackground(ResJusTheme.WORKSPACE_BG);
        buildComponents();
        timerPencarianKatalog = new javax.swing.Timer(
                JEDA_PENCARIAN_KATALOG_MS,
                e -> jalankanPencarianKatalog(txtCariKatalog.getText(), versiPencarianKatalog));
        timerPencarianKatalog.setRepeats(false);
        aturTipePesanan();
        aturMetodePembayaran();
        perbaruiRingkasan();
        perbaruiStatusKontrol();
        muatKatalog();
    }

    public void setKasirAktif(Kasir kasirAktif) {
        this.kasirAktif = Objects.requireNonNull(kasirAktif, "Kasir aktif tidak boleh null.");
    }

    public void setKonfirmasiNonTunaiHandler(KonfirmasiNonTunaiHandler handler) {
        this.konfirmasiNonTunaiHandler = Objects.requireNonNull(handler);
    }

    public void setStrukHandler(Consumer<StrukFormatter.Data> handler) {
        this.strukHandler = Objects.requireNonNull(handler);
    }

    public void setOnPembayaranBerhasil(Runnable callback) {
        this.onPembayaranBerhasil = callback;
    }

    public void setOnLanjutPembayaran(Consumer<Pesanan> handler) {
        this.onLanjutPembayaran = handler;
    }

    public void kosongkanKeranjangSetelahBayar() {
        if (tolakJikaOperasiBerjalan()) {
            return;
        }
        resetSetelahBayar();
        tampilSukses("Pembayaran berhasil dikonfirmasi. Keranjang siap untuk pesanan baru.");
    }

    public List<DetailPesanan> getKeranjangItems() {
        return Collections.unmodifiableList(keranjang);
    }

    public BigDecimal hitungSubtotalKeranjang() {
        return keranjang.stream()
                .map(DetailPesanan::hitungSubtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private void buildComponents() {
        JPanel container = new JPanel(new GridBagLayout());
        container.setBackground(ResJusTheme.WORKSPACE_BG);

        JPanel areaKasir = new JPanel(new GridBagLayout());
        areaKasir.setOpaque(false);

        GridBagConstraints katalogConstraints = new GridBagConstraints();
        katalogConstraints.gridx = 0;
        katalogConstraints.gridy = 0;
        katalogConstraints.weightx = 1.0;
        katalogConstraints.weighty = 0.53;
        katalogConstraints.fill = GridBagConstraints.BOTH;
        katalogConstraints.insets = new Insets(0, 0, ResJusTheme.SPACE_16, 0);
        areaKasir.add(buatCardKatalog(), katalogConstraints);

        GridBagConstraints keranjangConstraints = new GridBagConstraints();
        keranjangConstraints.gridx = 0;
        keranjangConstraints.gridy = 1;
        keranjangConstraints.weightx = 1.0;
        keranjangConstraints.weighty = 0.47;
        keranjangConstraints.fill = GridBagConstraints.BOTH;
        areaKasir.add(buatCardKeranjang(), keranjangConstraints);

        GridBagConstraints left = new GridBagConstraints();
        left.gridx = 0;
        left.weightx = 0.62;
        left.weighty = 1.0;
        left.fill = GridBagConstraints.BOTH;
        left.insets = new Insets(0, 0, 0, ResJusTheme.SPACE_16);
        container.add(areaKasir, left);

        GridBagConstraints right = new GridBagConstraints();
        right.gridx = 1;
        right.weightx = 0.38;
        right.weighty = 1.0;
        right.fill = GridBagConstraints.BOTH;
        container.add(buatCardPembayaran(), right);

        add(container, BorderLayout.CENTER);
    }

    private RoundedPanel buatCardKatalog() {
        RoundedPanel card = RoundedPanel.createCard(new BorderLayout(0, ResJusTheme.SPACE_8));

        JPanel header = new JPanel();
        header.setOpaque(false);
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));

        JLabel judul = new JLabel("Katalog menu");
        judul.setFont(ResJusTheme.fontBold(ResJusTheme.FONT_SIZE_SECTION));
        judul.setForeground(ResJusTheme.TEXT_PRIMARY);
        judul.setAlignmentX(LEFT_ALIGNMENT);

        JLabel subjudul = new JLabel("Cari nama atau kode menu, lalu pilih item untuk keranjang.");
        subjudul.setFont(ResJusTheme.fontRegular(ResJusTheme.FONT_SIZE_SM));
        subjudul.setForeground(ResJusTheme.TEXT_SECONDARY);
        subjudul.setAlignmentX(LEFT_ALIGNMENT);

        JPanel pencarian = new JPanel(new BorderLayout(ResJusTheme.SPACE_8, 0));
        pencarian.setOpaque(false);
        JLabel labelCari = labelKecil("Cari menu");
        txtCariKatalog = new StyledTextField(24, "Cari berdasarkan nama atau kode...");
        txtCariKatalog.setName("txtCariKatalogKasir");
        pencarian.add(labelCari, BorderLayout.WEST);
        pencarian.add(txtCariKatalog, BorderLayout.CENTER);
        pencarian.setAlignmentX(LEFT_ALIGNMENT);

        header.add(judul);
        header.add(Box.createVerticalStrut(ResJusTheme.SPACE_4));
        header.add(subjudul);
        header.add(Box.createVerticalStrut(ResJusTheme.SPACE_8));
        header.add(pencarian);
        card.add(header, BorderLayout.NORTH);

        modelKatalog = new DefaultTableModel(
                new String[] { "Kode", "Nama Menu", "Harga", "Stok", "Ketersediaan" },
                0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        tabelKatalog = new StyledTable(modelKatalog);
        tabelKatalog.setName("tabelKatalogMenuKasir");
        tabelKatalog.setAutoCreateRowSorter(false);
        tabelKatalog.alignRight(2);
        tabelKatalog.alignRight(3);
        tabelKatalog.getSelectionModel().addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting()) {
                pilihMenuDariKatalog();
            }
        });

        JScrollPane scrollKatalog = tabelKatalog.wrapInScrollPane();
        scrollKatalog.setPreferredSize(new Dimension(0, 170));

        stateKatalog = new ContentStatePanel();
        stateKatalog.setName("stateKatalogMenuKasir");
        layoutKontenKatalog = new CardLayout();
        areaKontenKatalog = new JPanel(layoutKontenKatalog);
        areaKontenKatalog.setOpaque(false);
        areaKontenKatalog.add(scrollKatalog, "KATALOG");
        areaKontenKatalog.add(stateKatalog, "STATE");
        card.add(areaKontenKatalog, BorderLayout.CENTER);

        JPanel panelAksi = new JPanel();
        panelAksi.setOpaque(false);
        panelAksi.setLayout(new BoxLayout(panelAksi, BoxLayout.Y_AXIS));

        lblMenuTerpilih = new JLabel("Pilih menu untuk melihat kode dan harga.");
        lblMenuTerpilih.setName("labelMenuTerpilihKasir");
        lblMenuTerpilih.setFont(ResJusTheme.fontRegular(ResJusTheme.FONT_SIZE_SM));
        lblMenuTerpilih.setForeground(ResJusTheme.TEXT_SECONDARY);
        lblMenuTerpilih.setAlignmentX(LEFT_ALIGNMENT);

        JPanel barisInput = new JPanel(new FlowLayout(FlowLayout.LEFT, ResJusTheme.SPACE_8, 0));
        barisInput.setOpaque(false);
        barisInput.setAlignmentX(LEFT_ALIGNMENT);

        txtKode = new StyledTextField(8);
        txtKode.setName("txtKodeMenuKasir");
        txtKode.setToolTipText("Masukkan kode menu secara manual, contoh: J001");
        txtKode.addActionListener(e -> onTambahItem());
        txtKode.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent event) {
                sinkronkanPilihanMenuDenganKode();
            }

            @Override
            public void removeUpdate(DocumentEvent event) {
                sinkronkanPilihanMenuDenganKode();
            }

            @Override
            public void changedUpdate(DocumentEvent event) {
                sinkronkanPilihanMenuDenganKode();
            }
        });

        spnJumlah = new JSpinner(new SpinnerNumberModel(1, 1, 999, 1));
        spnJumlah.setFont(ResJusTheme.fontRegular(ResJusTheme.FONT_SIZE_BODY));
        spnJumlah.setPreferredSize(new Dimension(64, ResJusTheme.CONTROL_HEIGHT));

        txtCatatanItem = new StyledTextField(10);
        txtCatatanItem.setToolTipText("Catatan item (opsional)");

        btnTambah = new ActionButton("Tambah item", ActionButton.Variant.PRIMARY);
        btnTambah.setName("btnTambahItemKasir");
        btnTambah.addActionListener(e -> onTambahItem());

        barisInput.add(labelKecil("Kode"));
        barisInput.add(txtKode);
        barisInput.add(labelKecil("Qty"));
        barisInput.add(spnJumlah);
        barisInput.add(labelKecil("Catatan"));
        barisInput.add(txtCatatanItem);
        barisInput.add(btnTambah);

        panelAksi.add(lblMenuTerpilih);
        panelAksi.add(Box.createVerticalStrut(ResJusTheme.SPACE_4));
        panelAksi.add(barisInput);
        card.add(panelAksi, BorderLayout.SOUTH);

        txtCariKatalog.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent event) {
                jadwalkanPencarianKatalog();
            }

            @Override
            public void removeUpdate(DocumentEvent event) {
                jadwalkanPencarianKatalog();
            }

            @Override
            public void changedUpdate(DocumentEvent event) {
                jadwalkanPencarianKatalog();
            }
        });

        return card;
    }

    private RoundedPanel buatCardKeranjang() {
        RoundedPanel card = RoundedPanel.createCard(new BorderLayout(0, ResJusTheme.SPACE_12));

        JPanel top = new JPanel();
        top.setOpaque(false);
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));

        JLabel judul = new JLabel("Keranjang pesanan");
        judul.setFont(ResJusTheme.fontBold(ResJusTheme.FONT_SIZE_SECTION));
        judul.setForeground(ResJusTheme.TEXT_PRIMARY);
        judul.setAlignmentX(LEFT_ALIGNMENT);
        top.add(judul);
        top.add(Box.createVerticalStrut(ResJusTheme.SPACE_12));

        JPanel barisInfo = new JPanel(new FlowLayout(FlowLayout.LEFT, ResJusTheme.SPACE_8, 0));
        barisInfo.setOpaque(false);
        barisInfo.setAlignmentX(LEFT_ALIGNMENT);

        cmbTipe = new StyledComboBox<>(TipePesanan.values());
        cmbTipe.setPreferredSize(new Dimension(140, ResJusTheme.CONTROL_HEIGHT));
        cmbTipe.addActionListener(e -> aturTipePesanan());

        txtNomorMeja = new StyledTextField(8);
        txtNomorMeja.setToolTipText("Opsional untuk Dine-In");

        txtCatatanPesanan = new StyledTextField(16);
        txtCatatanPesanan.setToolTipText("Catatan umum pesanan (opsional)");

        barisInfo.add(labelKecil("Tipe"));
        barisInfo.add(cmbTipe);
        barisInfo.add(labelKecil("Meja (opsional)"));
        barisInfo.add(txtNomorMeja);
        barisInfo.add(labelKecil("Catatan"));
        barisInfo.add(txtCatatanPesanan);
        top.add(barisInfo);
        top.add(Box.createVerticalStrut(ResJusTheme.SPACE_12));

        card.add(top, BorderLayout.NORTH);

        modelKeranjang = new DefaultTableModel(
                new String[] { "Kode", "Nama Menu", "Harga", "Qty", "Catatan", "Subtotal" }, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        tabelKeranjang = new StyledTable(modelKeranjang);
        tabelKeranjang.setAutoCreateRowSorter(false);
        tabelKeranjang.alignRight(2);
        tabelKeranjang.alignRight(3);
        tabelKeranjang.alignRight(5);
        card.add(tabelKeranjang.wrapInScrollPane(), BorderLayout.CENTER);

        JPanel bottom = new JPanel(new BorderLayout(ResJusTheme.SPACE_12, 0));
        bottom.setOpaque(false);

        JPanel aksi = new JPanel(new FlowLayout(FlowLayout.LEFT, ResJusTheme.SPACE_8, 0));
        aksi.setOpaque(false);

        btnUbah = new ActionButton("Ubah Jumlah", ActionButton.Variant.SECONDARY);
        btnUbah.addActionListener(e -> onUbahJumlahItem());

        btnHapus = new ActionButton("Hapus Item", ActionButton.Variant.SECONDARY);
        btnHapus.addActionListener(e -> onHapusItem());

        btnBatal = new ActionButton("Batal Pesanan", ActionButton.Variant.DANGER);
        btnBatal.addActionListener(e -> onBatal());

        aksi.add(btnUbah);
        aksi.add(btnHapus);
        aksi.add(btnBatal);
        bottom.add(aksi, BorderLayout.WEST);

        lblSubtotal = new JLabel("Subtotal: Rp0");
        lblSubtotal.setFont(ResJusTheme.fontBold(ResJusTheme.FONT_SIZE_SECTION));
        lblSubtotal.setForeground(ResJusTheme.TEXT_PRIMARY);
        bottom.add(lblSubtotal, BorderLayout.EAST);

        card.add(bottom, BorderLayout.SOUTH);
        return card;
    }

    private RoundedPanel buatCardPembayaran() {
        RoundedPanel card = RoundedPanel.createCard(null);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));

        JLabel judul = new JLabel("Pembayaran");
        judul.setFont(ResJusTheme.fontBold(ResJusTheme.FONT_SIZE_SECTION));
        judul.setForeground(ResJusTheme.TEXT_PRIMARY);
        judul.setAlignmentX(LEFT_ALIGNMENT);
        card.add(judul);
        card.add(Box.createVerticalStrut(ResJusTheme.SPACE_8));

        banner = new AlertBanner();
        banner.setVisible(false);
        banner.setAlignmentX(LEFT_ALIGNMENT);
        card.add(banner);
        card.add(Box.createVerticalStrut(ResJusTheme.SPACE_8));

        JPanel metodePanel = new JPanel(new FlowLayout(FlowLayout.LEFT, ResJusTheme.SPACE_12, 0));
        metodePanel.setOpaque(false);
        metodePanel.setAlignmentX(LEFT_ALIGNMENT);

        rbTunai = new JRadioButton("Tunai", true);
        rbTunai.setOpaque(false);
        rbTunai.setFont(ResJusTheme.fontBold(ResJusTheme.FONT_SIZE_BODY));
        rbNonTunai = new JRadioButton("Non-Tunai");
        rbNonTunai.setOpaque(false);
        rbNonTunai.setFont(ResJusTheme.fontBold(ResJusTheme.FONT_SIZE_BODY));

        ButtonGroup group = new ButtonGroup();
        group.add(rbTunai);
        group.add(rbNonTunai);

        rbTunai.addActionListener(e -> aturMetodePembayaran());
        rbNonTunai.addActionListener(e -> aturMetodePembayaran());

        cmbJenisNonTunai = new StyledComboBox<>(new MetodePembayaran[] {
                MetodePembayaran.QRIS,
                MetodePembayaran.TRANSFER
        });
        cmbJenisNonTunai.setPreferredSize(new Dimension(130, ResJusTheme.CONTROL_HEIGHT));

        metodePanel.add(rbTunai);
        metodePanel.add(rbNonTunai);
        metodePanel.add(cmbJenisNonTunai);
        card.add(buatField("Metode Bayar", metodePanel));

        txtDiskon = new StyledTextField(12);
        txtDiskon.setText("0");
        // Kebijakan sementara kelompok: pajak & service charge = Rp0 hingga disepakati.
        txtPajak = new StyledTextField(12);
        txtPajak.setText("0");
        txtPajak.setEditable(false);
        txtService = new StyledTextField(12);
        txtService.setText("0");
        txtService.setEditable(false);
        txtUang = new StyledTextField(12);
        txtReferensi = new StyledTextField(12);

        DocumentListener listener = new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                perbaruiRingkasan();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                perbaruiRingkasan();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                perbaruiRingkasan();
            }
        };
        txtDiskon.getDocument().addDocumentListener(listener);
        txtUang.getDocument().addDocumentListener(listener);

        card.add(buatField("Diskon (%)", txtDiskon));
        card.add(buatField("Pajak (Rp) — sementara Rp0", txtPajak));
        card.add(buatField("Service Charge (Rp) — sementara Rp0", txtService));
        card.add(buatField("Uang Diterima (Rp)", txtUang));
        card.add(buatField("Kode Referensi / Bukti (opsional)", txtReferensi));

        card.add(Box.createVerticalStrut(ResJusTheme.SPACE_8));
        lblTotal = new JLabel("TOTAL Rp0");
        lblTotal.setFont(ResJusTheme.fontBold(ResJusTheme.FONT_SIZE_SECTION));
        lblTotal.setForeground(ResJusTheme.DARK_GREEN);
        lblTotal.setAlignmentX(LEFT_ALIGNMENT);
        card.add(lblTotal);

        lblKembalian = new JLabel(" ");
        lblKembalian.setFont(ResJusTheme.fontRegular(ResJusTheme.FONT_SIZE_BODY));
        lblKembalian.setForeground(ResJusTheme.TEXT_SECONDARY);
        lblKembalian.setAlignmentX(LEFT_ALIGNMENT);
        card.add(Box.createVerticalStrut(ResJusTheme.SPACE_4));
        card.add(lblKembalian);

        btnLanjut = new ActionButton("Kirim ke Pembayaran", ActionButton.Variant.SECONDARY);
        btnLanjut.setAlignmentX(LEFT_ALIGNMENT);
        btnLanjut.addActionListener(e -> onKirimKePembayaran());

        btnBayar = new ActionButton("Bayar & Konfirmasi", ActionButton.Variant.PRIMARY);
        btnBayar.setAlignmentX(LEFT_ALIGNMENT);
        btnBayar.addActionListener(e -> onBayar());
        card.add(Box.createVerticalStrut(ResJusTheme.SPACE_16));
        card.add(btnBayar);
        card.add(Box.createVerticalStrut(ResJusTheme.SPACE_8));
        card.add(btnLanjut);

        card.add(Box.createVerticalGlue());
        return card;
    }

    private JPanel buatField(String labelText, javax.swing.JComponent field) {
        JPanel row = new JPanel();
        row.setOpaque(false);
        row.setLayout(new BoxLayout(row, BoxLayout.Y_AXIS));
        row.setAlignmentX(LEFT_ALIGNMENT);

        JLabel label = labelKecil(labelText);
        label.setAlignmentX(LEFT_ALIGNMENT);
        field.setAlignmentX(LEFT_ALIGNMENT);

        row.add(label);
        row.add(Box.createVerticalStrut(ResJusTheme.SPACE_4));
        row.add(field);
        row.add(Box.createVerticalStrut(ResJusTheme.SPACE_8));
        return row;
    }

    private static JLabel labelKecil(String text) {
        JLabel label = new JLabel(text);
        label.setFont(ResJusTheme.fontBold(ResJusTheme.FONT_SIZE_SM));
        label.setForeground(ResJusTheme.TEXT_SECONDARY);
        return label;
    }

    private void aturTipePesanan() {
        boolean dineIn = cmbTipe.getSelectedItem() == TipePesanan.DINE_IN;
        txtNomorMeja.setEditable(dineIn);
        if (!dineIn) {
            txtNomorMeja.setText("");
        }
        txtService.setText("0");
        perbaruiRingkasan();
    }

    private void aturMetodePembayaran() {
        boolean tunai = rbTunai.isSelected();
        txtUang.setEditable(tunai);
        txtReferensi.setEditable(!tunai);

        if (tunai) {
            txtReferensi.setText("");
        } else {
            txtUang.setText("");
        }

        perbaruiStatusKontrol();
        perbaruiRingkasan();
    }

    private void muatKatalog() {
        pastikanEDT();
        if (timerPencarianKatalog != null) {
            timerPencarianKatalog.stop();
        }
        versiPencarianKatalog++;
        jalankanPencarianKatalog(txtCariKatalog.getText(), versiPencarianKatalog);
    }

    private void jadwalkanPencarianKatalog() {
        pastikanEDT();
        versiPencarianKatalog++;
        if (timerPencarianKatalog != null) {
            timerPencarianKatalog.restart();
        }
    }

    private void jalankanPencarianKatalog(String kataKunci, int versi) {
        pastikanEDT();
        if (versi != versiPencarianKatalog) {
            return;
        }
        if (sedangMembayar || sedangMencariMenu) {
            if (timerPencarianKatalog != null) {
                timerPencarianKatalog.restart();
            }
            return;
        }
        String kataKunciNormal = kataKunci == null ? "" : kataKunci.trim();
        if (katalogDimuat && kataKunciNormal.equals(kataKunciKatalogTerakhir)) {
            return;
        }

        modelKatalog.setRowCount(0);
        hasilKatalog = new ArrayList<>();
        menuTerpilih = null;
        lblMenuTerpilih.setText("Pilih menu untuk melihat kode dan harga.");
        panelPilihStateKatalog();

        CountDownLatch latch = new CountDownLatch(1);
        katalogWorkerLatch = latch;
        SwingWorker<List<MenuItem>, Void> worker = new SwingWorker<>() {
            @Override
            protected List<MenuItem> doInBackground() {
                return kataKunciNormal.isEmpty()
                        ? menuRepository.semuaMenu()
                        : menuRepository.cari(kataKunciNormal);
            }

            @Override
            protected void done() {
                try {
                    List<MenuItem> hasil = get();
                    if (versi != versiPencarianKatalog) {
                        return;
                    }
                    if (hasil == null) {
                        throw new IllegalStateException("Repository mengembalikan daftar menu kosong.");
                    }
                    katalogDimuat = true;
                    kataKunciKatalogTerakhir = kataKunciNormal;
                    tampilkanHasilKatalog(hasil, kataKunciNormal);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    if (versi == versiPencarianKatalog) {
                        tampilkanGagalMemuatKatalog();
                    }
                } catch (ExecutionException e) {
                    if (versi == versiPencarianKatalog) {
                        LOGGER.log(Level.WARNING, "Gagal memuat katalog menu Kasir.", e.getCause());
                        tampilkanGagalMemuatKatalog();
                    }
                } catch (RuntimeException e) {
                    if (versi == versiPencarianKatalog) {
                        LOGGER.log(Level.WARNING, "Gagal menampilkan katalog menu Kasir.", e);
                        tampilkanGagalMemuatKatalog();
                    }
                } finally {
                    latch.countDown();
                }
            }
        };
        worker.execute();
    }

    private void tampilkanHasilKatalog(List<MenuItem> hasil, String kataKunci) {
        hasilKatalog = new ArrayList<>();
        modelKatalog.setRowCount(0);
        for (MenuItem menu : hasil) {
            if (menu == null) {
                continue;
            }
            hasilKatalog.add(menu);
            String status = !menu.isTersedia()
                    ? "Tidak tersedia"
                    : menu.getStok() <= 0 ? "Habis" : "Tersedia";
            modelKatalog.addRow(new Object[] {
                    menu.getKodeMenu(),
                    menu.getNama(),
                    rupiah.format(menu.getHarga()),
                    menu.getStok(),
                    status
            });
        }

        if (modelKatalog.getRowCount() == 0) {
            stateKatalog.showEmpty(
                    kataKunci.isEmpty() ? "Belum ada menu" : "Menu tidak ditemukan",
                    kataKunci.isEmpty()
                            ? "Belum ada data menu yang tersedia di katalog."
                            : "Coba kata pencarian berupa nama atau kode menu lain.");
            layoutKontenKatalog.show(areaKontenKatalog, "STATE");
        } else {
            layoutKontenKatalog.show(areaKontenKatalog, "KATALOG");
        }
        revalidate();
        repaint();
    }

    private void tampilkanGagalMemuatKatalog() {
        katalogDimuat = false;
        hasilKatalog.clear();
        modelKatalog.setRowCount(0);
        menuTerpilih = null;
        lblMenuTerpilih.setText("Pilih menu untuk melihat kode dan harga.");
        stateKatalog.showError(
                "Katalog gagal dimuat",
                "Menu tidak dapat dimuat dari database. Periksa koneksi lalu coba lagi.",
                this::muatKatalog);
        layoutKontenKatalog.show(areaKontenKatalog, "STATE");
        perbaruiStatusKontrol();
        revalidate();
        repaint();
    }

    private void panelPilihStateKatalog() {
        stateKatalog.showLoading(
                "Memuat katalog menu...",
                "Sedang mengambil data menu.");
        layoutKontenKatalog.show(areaKontenKatalog, "STATE");
    }

    private void pilihMenuDariKatalog() {
        int row = tabelKatalog.getSelectedRow();
        if (row < 0 || row >= hasilKatalog.size()) {
            menuTerpilih = null;
            perbaruiRingkasanMenuTerpilih();
            perbaruiStatusKontrol();
            return;
        }

        menuTerpilih = hasilKatalog.get(row);
        memperbaruiKodeMenu = true;
        txtKode.setText(menuTerpilih.getKodeMenu());
        memperbaruiKodeMenu = false;
        perbaruiRingkasanMenuTerpilih();
        perbaruiStatusKontrol();
    }

    private void sinkronkanPilihanMenuDenganKode() {
        if (memperbaruiKodeMenu) {
            return;
        }
        String kode = txtKode.getText() == null ? "" : txtKode.getText().trim();
        if (menuTerpilih != null && !menuTerpilih.getKodeMenu().equalsIgnoreCase(kode)) {
            menuTerpilih = null;
        }
        perbaruiRingkasanMenuTerpilih();
        perbaruiStatusKontrol();
    }

    private void perbaruiRingkasanMenuTerpilih() {
        if (menuTerpilih == null) {
            String kode = txtKode.getText() == null ? "" : txtKode.getText().trim();
            lblMenuTerpilih.setText(kode.isEmpty()
                    ? "Pilih menu untuk melihat kode dan harga."
                    : "Kode manual: " + kode + " \u00B7 Nama dan harga diverifikasi saat ditambahkan.");
            return;
        }
        lblMenuTerpilih.setText(
                menuTerpilih.getNama()
                        + " \u00B7 " + menuTerpilih.getKodeMenu()
                        + " \u00B7 " + rupiah.format(menuTerpilih.getHarga())
                        + (menuTerpilih.isTersedia() && menuTerpilih.getStok() > 0
                                ? " \u00B7 Stok " + menuTerpilih.getStok()
                                : " \u00B7 " + (!menuTerpilih.isTersedia()
                                        ? "Tidak tersedia"
                                        : "Habis")));
    }

    private static void pastikanEDT() {
        if (!SwingUtilities.isEventDispatchThread()) {
            throw new IllegalStateException("Komponen UI Kasir hanya boleh diperbarui pada EDT.");
        }
    }

    public void onTambahItem() {
        if (tolakJikaOperasiBerjalan()) {
            return;
        }

        if (menuTerpilih != null
                && (!menuTerpilih.isTersedia() || menuTerpilih.getStok() <= 0)) {
            tampilError("Menu '" + menuTerpilih.getNama() + "' sedang habis atau tidak tersedia.");
            return;
        }

        String kode = txtKode.getText() == null ? "" : txtKode.getText().trim();
        if (kode.isEmpty()) {
            tampilError("Kode menu tidak boleh kosong.");
            return;
        }

        int jumlah;
        try {
            jumlah = ((Number) spnJumlah.getValue()).intValue();
        } catch (RuntimeException e) {
            tampilError("Jumlah item harus berupa angka bulat positif.");
            return;
        }
        if (jumlah <= 0) {
            tampilError("Jumlah item harus lebih dari 0.");
            return;
        }

        String catatan = txtCatatanItem.getText();

        // Kunci seluruh operasi keranjang sebelum pencarian dimulai.
        aturSedangMencariMenu(true);

        SwingWorker<MenuItem, Void> worker = new SwingWorker<>() {
            @Override
            protected MenuItem doInBackground() {
                return menuRepository.cariKode(kode);
            }

            @Override
            protected void done() {
                try {
                    MenuItem menu = get();
                    tambahkanMenuKeKeranjang(menu, kode, jumlah, catatan);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    tampilError("Pencarian menu dibatalkan.");
                } catch (ExecutionException e) {
                    tampilError("Gagal mencari menu: " + pesanAkar(e));
                } finally {
                    // Aktifkan kembali kontrol berdasarkan seluruh status operasi,
                    // bukan dengan mengaktifkan tombol Tambah secara langsung.
                    aturSedangMencariMenu(false);
                    tandaiWorkerSelesai();
                }
            }
        };

        jalankanWorker(worker);
    }

    private void tambahkanMenuKeKeranjang(
            MenuItem menu, String kode, int jumlah, String catatan) {
        if (menu == null) {
            tampilError("Menu dengan kode '" + kode + "' tidak ditemukan.");
            return;
        }
        if (!menu.isTersedia() || menu.getStok() <= 0) {
            tampilError("Menu '" + menu.getNama() + "' sedang habis atau tidak tersedia.");
            return;
        }

        try {
            for (DetailPesanan item : keranjang) {
                if (item.getMenu().getIdMenu() == menu.getIdMenu()) {
                    item.ubahJumlah(item.getJumlah() + jumlah);
                    if (catatan != null && !catatan.isBlank()) {
                        item.setCatatan(catatan);
                    }
                    selesaiTambahItem(menu.getNama());
                    return;
                }
            }
            keranjang.add(new DetailPesanan(menu, jumlah, catatan));
            selesaiTambahItem(menu.getNama());
        } catch (IllegalArgumentException e) {
            tampilError(e.getMessage());
        }
    }

    private void selesaiTambahItem(String namaMenu) {
        menuTerpilih = null;
        txtKode.setText("");
        txtCatatanItem.setText("");
        spnJumlah.setValue(1);
        perbaruiRingkasanMenuTerpilih();
        perbaruiTabelKeranjang();
        perbaruiRingkasan();
        tampilSukses("Item '" + namaMenu + "' ditambahkan ke keranjang.");
    }

    public void onUbahJumlahItem() {
        if (tolakJikaOperasiBerjalan()) {
            return;
        }
        int row = tabelKeranjang.getSelectedRow();
        if (row < 0) {
            tampilError("Pilih item di keranjang yang ingin diubah jumlahnya.");
            return;
        }
        DetailPesanan target = keranjang.get(row);
        String input = JOptionPane.showInputDialog(
                this,
                "Jumlah baru untuk " + target.getMenu().getNama()
                        + " (stok tersedia: " + target.getMenu().getStok() + "):",
                target.getJumlah());
        if (input == null) {
            return;
        }
        try {
            int jumlahBaru = Integer.parseInt(input.trim());
            target.ubahJumlah(jumlahBaru);
            perbaruiTabelKeranjang();
            perbaruiRingkasan();
            tampilSukses("Jumlah '" + target.getMenu().getNama()
                    + "' diubah menjadi " + jumlahBaru + ".");
        } catch (NumberFormatException e) {
            tampilError("Jumlah harus berupa angka bulat.");
        } catch (IllegalArgumentException e) {
            tampilError(e.getMessage());
        }
    }

    public void onHapusItem() {
        if (tolakJikaOperasiBerjalan()) {
            return;
        }
        int row = tabelKeranjang.getSelectedRow();
        if (row < 0) {
            tampilError("Pilih item di keranjang yang ingin dihapus.");
            return;
        }
        DetailPesanan dihapus = keranjang.remove(row);
        perbaruiTabelKeranjang();
        perbaruiRingkasan();
        tampilSukses("Item '" + dihapus.getMenu().getNama() + "' dihapus dari keranjang.");
    }

    public void onBatal() {
        if (tolakJikaOperasiBerjalan()) {
            return;
        }
        keranjang.clear();
        txtNomorMeja.setText("");
        txtCatatanPesanan.setText("");
        txtDiskon.setText("0");
        txtPajak.setText("0");
        txtService.setText("0");
        txtUang.setText("");
        txtReferensi.setText("");
        perbaruiTabelKeranjang();
        perbaruiRingkasan();
        tampilSukses("Pesanan dibatalkan. Keranjang dikosongkan dan tidak ada data yang disimpan.");
    }

    public void onKirimKePembayaran() {
        if (tolakJikaOperasiBerjalan()) {
            return;
        }
        if (keranjang.isEmpty()) {
            tampilError("Keranjang masih kosong. Tambahkan item terlebih dahulu.");
            return;
        }
        if (onLanjutPembayaran == null) {
            tampilError("Halaman pembayaran belum terhubung.");
            return;
        }

        TipePesanan tipe = (TipePesanan) cmbTipe.getSelectedItem();
        Pesanan pesananDraft = new Pesanan(
                0,
                kasirAktif,
                tipe,
                txtNomorMeja.getText(),
                LocalDateTime.now(),
                buatSnapshotKeranjang(),
                txtCatatanPesanan.getText());
        onLanjutPembayaran.accept(pesananDraft);
    }

    public void onBayar() {
        if (tolakJikaOperasiBerjalan()) {
            return;
        }
        if (keranjang.isEmpty()) {
            tampilError("Keranjang masih kosong. Tambahkan item sebelum membayar.");
            return;
        }

        try {
            BigDecimal diskonPersen = parseAngka(txtDiskon.getText(), "Diskon");
            BigDecimal pajak = BigDecimal.ZERO;
            BigDecimal service = BigDecimal.ZERO;
            TipePesanan tipe = (TipePesanan) cmbTipe.getSelectedItem();

            BigDecimal subtotal = hitungSubtotalKeranjang();
            BigDecimal diskonNominal = subtotal.multiply(diskonPersen)
                    .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
            BigDecimal totalPreview = subtotal.subtract(diskonNominal).add(pajak).add(service);

            Pembayaran pembayaran;
            if (rbTunai.isSelected()) {
                BigDecimal uang = parseAngkaNullable(txtUang.getText(), "Uang diterima");
                pembayaran = new PembayaranTunai(uang);
            } else {
                MetodePembayaran jenis = (MetodePembayaran) cmbJenisNonTunai.getSelectedItem();
                boolean dikonfirmasi = konfirmasiNonTunaiHandler.konfirmasi(jenis, totalPreview);
                if (!dikonfirmasi) {
                    tampilError("Pembayaran non-tunai dibatalkan kasir. Keranjang tetap tersedia.");
                    return;
                }
                pembayaran = new PembayaranNonTunai(jenis, txtReferensi.getText(), true);
            }

            Pesanan pesanan = new Pesanan(
                    0,
                    kasirAktif,
                    tipe,
                    txtNomorMeja.getText(),
                    LocalDateTime.now(),
                    buatSnapshotKeranjang(),
                    txtCatatanPesanan.getText());

            // Kunci UI sebelum worker penyimpanan pembayaran dijalankan.
            aturSedangMembayar(true);

            SwingWorker<Pembayaran, Void> worker = new SwingWorker<>() {
                @Override
                protected Pembayaran doInBackground() {
                    return pembayaranService.prosesPembayaran(
                            pesanan, pembayaran, diskonPersen, pajak, service);
                }

                @Override
                protected void done() {
                    try {
                        Pembayaran hasil = get();
                        tampilkanStruk(pesanan, hasil);
                        String infoKembalian = hasil.getKembalian() == null
                                ? ""
                                : " · Kembalian " + rupiah.format(hasil.getKembalian());
                        resetSetelahBayar();
                        tampilSukses("Pembayaran LUNAS berhasil! No. Antrean #"
                                + pesanan.getNomorAntrean() + infoKembalian);
                        if (onPembayaranBerhasil != null) {
                            onPembayaranBerhasil.run();
                        }
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        tampilError("Proses pembayaran dibatalkan.");
                    } catch (ExecutionException e) {
                        tampilError("Pembayaran gagal: " + pesanAkar(e));
                    } finally {
                        aturSedangMembayar(false);
                        tandaiWorkerSelesai();
                    }
                }
            };

            jalankanWorker(worker);
        } catch (RuntimeException e) {
            tampilError("Pembayaran gagal: " + e.getMessage());
        }
    }

    private List<DetailPesanan> buatSnapshotKeranjang() {
        List<DetailPesanan> snapshot = new ArrayList<>(keranjang.size());
        for (DetailPesanan item : keranjang) {
            snapshot.add(item.salin());
        }
        return snapshot;
    }

    /**
     * Menolak perubahan keranjang atau perpindahan ke pembayaran selama salah satu
     * operasi asynchronous (pencarian menu / penyimpanan pembayaran) masih
     * berjalan.
     */
    private boolean tolakJikaOperasiBerjalan() {
        if (sedangMembayar) {
            tampilError("Pembayaran sedang diproses. Keranjang tidak dapat diubah.");
            return true;
        }
        if (sedangMencariMenu) {
            tampilError("Pencarian menu sedang diproses. Tunggu hingga selesai.");
            return true;
        }
        return false;
    }

    private void aturSedangMembayar(boolean sibuk) {
        this.sedangMembayar = sibuk;
        perbaruiStatusKontrol();

        if (!sibuk) {
            aturTipePesanan();
            aturMetodePembayaran();
        }
    }

    private void aturSedangMencariMenu(boolean mencari) {
        this.sedangMencariMenu = mencari;
        perbaruiStatusKontrol();
    }

    /**
     * Mengaktifkan kontrol hanya jika pencarian dan pembayaran sama-sama tidak
     * berjalan.
     */
    private void perbaruiStatusKontrol() {
        boolean aktif = !sedangMembayar && !sedangMencariMenu;

        txtCariKatalog.setEnabled(aktif);
        tabelKatalog.setEnabled(aktif);
        cmbTipe.setEnabled(aktif);
        txtNomorMeja.setEnabled(aktif);
        txtCatatanPesanan.setEnabled(aktif);
        txtKode.setEnabled(aktif);
        spnJumlah.setEnabled(aktif);
        txtCatatanItem.setEnabled(aktif);

        boolean menuDipilihTersedia = menuTerpilih == null
                || (menuTerpilih.isTersedia() && menuTerpilih.getStok() > 0);
        btnTambah.setEnabled(aktif && menuDipilihTersedia);
        tabelKeranjang.setEnabled(aktif);
        btnUbah.setEnabled(aktif);
        btnHapus.setEnabled(aktif);
        btnBatal.setEnabled(aktif);

        rbTunai.setEnabled(aktif);
        rbNonTunai.setEnabled(aktif);
        cmbJenisNonTunai.setEnabled(aktif && !rbTunai.isSelected());
        txtDiskon.setEnabled(aktif);
        txtUang.setEnabled(aktif);
        txtReferensi.setEnabled(aktif);

        btnBayar.setEnabled(aktif);
        btnLanjut.setEnabled(aktif);
    }

    private void resetSetelahBayar() {
        keranjang.clear();
        txtNomorMeja.setText("");
        txtCatatanPesanan.setText("");
        txtDiskon.setText("0");
        txtPajak.setText("0");
        txtService.setText("0");
        txtUang.setText("");
        txtReferensi.setText("");
        perbaruiTabelKeranjang();
        perbaruiRingkasan();
    }

    private void perbaruiTabelKeranjang() {
        modelKeranjang.setRowCount(0);
        for (DetailPesanan item : keranjang) {
            modelKeranjang.addRow(new Object[] {
                    item.getMenu().getKodeMenu(),
                    item.getMenu().getNama(),
                    rupiah.format(item.getHargaSatuan()),
                    item.getJumlah(),
                    item.getCatatan() == null ? "-" : item.getCatatan(),
                    rupiah.format(item.hitungSubtotal())
            });
        }
    }

    private void perbaruiRingkasan() {
        BigDecimal subtotal = hitungSubtotalKeranjang();
        lblSubtotal.setText("Subtotal: " + rupiah.format(subtotal));
        try {
            BigDecimal diskonPersen = parseAngka(txtDiskon.getText(), "Diskon");
            if (diskonPersen.compareTo(BigDecimal.ZERO) < 0
                    || diskonPersen.compareTo(BigDecimal.valueOf(100)) > 0) {
                lblTotal.setText("TOTAL belum valid");
                lblKembalian.setText("Diskon harus 0 - 100%");
                return;
            }
            BigDecimal diskonNominal = subtotal.multiply(diskonPersen)
                    .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
            BigDecimal total = subtotal.subtract(diskonNominal);
            lblTotal.setText("TOTAL " + rupiah.format(total));

            if (rbTunai.isSelected()) {
                BigDecimal uang = parseAngkaNullable(txtUang.getText(), "Uang diterima");
                if (uang == null) {
                    lblKembalian.setText("Masukkan nominal uang diterima.");
                } else if (uang.compareTo(total) < 0) {
                    lblKembalian.setText("Uang kurang " + rupiah.format(total.subtract(uang)));
                } else {
                    lblKembalian.setText("Kembalian: " + rupiah.format(uang.subtract(total)));
                }
            } else {
                lblKembalian.setText("Konfirmasi manual kasir diperlukan saat membayar.");
            }
        } catch (IllegalArgumentException e) {
            lblTotal.setText("TOTAL belum valid");
            lblKembalian.setText(e.getMessage());
        }
    }

    private void tampilkanStruk(Pesanan pesanan, Pembayaran pembayaran) {
        List<StrukFormatter.Item> items = pesanan.getDetail().stream()
                .map(detail -> new StrukFormatter.Item(
                        detail.getMenu().getKodeMenu(),
                        detail.getMenu().getNama(),
                        detail.getJumlah(),
                        detail.getHargaSatuan(),
                        detail.getCatatan()))
                .toList();

        StrukFormatter.Data data = new StrukFormatter.Data(
                String.valueOf(pesanan.getNomorAntrean()),
                pesanan.getWaktuPesan(),
                pesanan.getKasir(),
                pesanan.getTipe().name(),
                pesanan.getNomorMeja(),
                items,
                pembayaran.getSubtotal(),
                pembayaran.getDiskonNominal(),
                pembayaran.getPajak(),
                pembayaran.getServiceCharge(),
                pembayaran.getTotalTagihan(),
                pembayaran.getNamaMetode(),
                pembayaran.getUangDiterima(),
                pembayaran.getKembalian(),
                pembayaran.getKodeReferensi(),
                pembayaran.getWaktuBayar(),
                pembayaran.getStatus().name());

        strukHandler.accept(data);
    }

    private void jalankanWorker(SwingWorker<?, ?> worker) {
        workerLatch = new CountDownLatch(1);
        worker.execute();
    }

    private void tandaiWorkerSelesai() {
        CountDownLatch latch = workerLatch;
        if (latch != null) {
            latch.countDown();
        }
    }

    private static String pesanAkar(ExecutionException e) {
        Throwable cause = e.getCause();
        return cause != null && cause.getMessage() != null
                ? cause.getMessage()
                : e.getMessage();
    }

    private void tampilError(String pesan) {
        banner.setVisible(true);
        banner.setAlert(pesan, AlertBanner.Type.ERROR);
    }

    private void tampilSukses(String pesan) {
        banner.setVisible(true);
        banner.setAlert(pesan, AlertBanner.Type.SUCCESS);
    }

    private static BigDecimal parseAngka(String teks, String label) {
        if (teks == null || teks.trim().isEmpty()) {
            return BigDecimal.ZERO;
        }
        try {
            return new BigDecimal(teks.trim().replace(",", "."));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(label + " harus berupa angka valid.");
        }
    }

    private static BigDecimal parseAngkaNullable(String teks, String label) {
        if (teks == null || teks.trim().isEmpty()) {
            return null;
        }
        return parseAngka(teks, label);
    }

    /**
     * Helper untuk pengujian & integrasi: menambahkan item langsung berdasarkan
     * objek MenuItem.
     */
    public void tambahItemLangsung(MenuItem menu, int jumlah, String catatan) {
        if (tolakJikaOperasiBerjalan()) {
            return;
        }
        Objects.requireNonNull(menu, "Menu tidak boleh null.");
        txtKode.setText(menu.getKodeMenu());
        spnJumlah.setValue(jumlah);
        txtCatatanItem.setText(catatan == null ? "" : catatan);
        onTambahItem();
    }

    void tungguWorkerSelesai() throws Exception {
        CountDownLatch latch = workerLatch;
        if (latch != null) {
            latch.await();
        }
        CountDownLatch latchKatalog = katalogWorkerLatch;
        if (latchKatalog != null) {
            latchKatalog.await();
        }
    }

    StyledTable getTabelKeranjang() {
        return tabelKeranjang;
    }

    StyledTable getTabelKatalog() {
        return tabelKatalog;
    }

    StyledTextField getTxtCariKatalog() {
        return txtCariKatalog;
    }

    StyledTextField getTxtKode() {
        return txtKode;
    }

    StyledTextField getTxtCatatanItem() {
        return txtCatatanItem;
    }

    JSpinner getSpnJumlah() {
        return spnJumlah;
    }

    JLabel getLblMenuTerpilih() {
        return lblMenuTerpilih;
    }

    MenuItem getMenuTerpilih() {
        return menuTerpilih;
    }

    ContentStatePanel getStateKatalog() {
        return stateKatalog;
    }

    boolean isKatalogDimuat() {
        return katalogDimuat;
    }

    void muatKatalogUntukPengujian() {
        muatKatalog();
    }

    JRadioButton getRbNonTunai() {
        return rbNonTunai;
    }

    StyledComboBox<MetodePembayaran> getCmbJenisNonTunai() {
        return cmbJenisNonTunai;
    }

    StyledTextField getTxtUang() {
        return txtUang;
    }

    StyledTextField getTxtDiskon() {
        return txtDiskon;
    }

    StyledComboBox<TipePesanan> getCmbTipe() {
        return cmbTipe;
    }

    ActionButton getBtnTambah() {
        return btnTambah;
    }

    ActionButton getBtnUbah() {
        return btnUbah;
    }

    ActionButton getBtnHapus() {
        return btnHapus;
    }

    ActionButton getBtnBatal() {
        return btnBatal;
    }

    ActionButton getBtnBayar() {
        return btnBayar;
    }

    ActionButton getBtnLanjut() {
        return btnLanjut;
    }

    boolean isSedangMembayar() {
        return sedangMembayar;
    }

    boolean isSedangMencariMenu() {
        return sedangMencariMenu;
    }
}
