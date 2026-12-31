package id.pbo.resjus.gui;

import java.awt.BorderLayout;
import java.awt.Component;
import java.util.Objects;
import java.util.logging.Level;
import java.util.logging.Logger;

import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;

import id.pbo.resjus.gui.component.RoundedPanel;
import id.pbo.resjus.gui.koki.ui.PanelAntreanKokiUI;
import id.pbo.resjus.gui.theme.ResJusTheme;
import id.pbo.resjus.model.Kasir;
import id.pbo.resjus.model.Koki;
import id.pbo.resjus.model.Pengguna;
import id.pbo.resjus.repository.KategoriRepository;
import id.pbo.resjus.repository.MenuRepository;
import id.pbo.resjus.repository.PenggunaRepository;
import id.pbo.resjus.service.AntreanService;
import id.pbo.resjus.service.LaporanService;
import id.pbo.resjus.service.PembayaranService;

/**
 * Menghubungkan autentikasi dengan workspace berbasis peran tanpa menaruh
 * aturan navigasi pada LoginPanel maupun Main.java.
 *
 * Navigasi berdasarkan peran:
 * - ADMIN : Menu, Laporan
 * - KASIR : Kasir, Pembayaran, Antrean
 * - KOKI  : Antrean Dapur
 */
public class LoginWorkspaceController {

    private static final Logger LOGGER = Logger.getLogger(LoginWorkspaceController.class.getName());

    private final MainFrame frame;
    private final LoginPanel loginPanel;
    private final MenuRepository menuRepository;
    private final KategoriRepository kategoriRepository;
    private final LaporanService laporanService;
    private final PembayaranService pembayaranService;
    private final AntreanService antreanService;

    private Pengguna activeUser;

    public LoginWorkspaceController(
            MainFrame frame,
            PenggunaRepository penggunaRepository,
            MenuRepository menuRepository,
            KategoriRepository kategoriRepository,
            LaporanService laporanService) {
        this(
                frame,
                penggunaRepository,
                menuRepository,
                kategoriRepository,
                laporanService,
                null,
                null);
    }

    public LoginWorkspaceController(
            MainFrame frame,
            PenggunaRepository penggunaRepository,
            MenuRepository menuRepository,
            KategoriRepository kategoriRepository,
            LaporanService laporanService,
            PembayaranService pembayaranService) {
        this(
                frame,
                penggunaRepository,
                menuRepository,
                kategoriRepository,
                laporanService,
                pembayaranService,
                null);
    }

    public LoginWorkspaceController(
            MainFrame frame,
            PenggunaRepository penggunaRepository,
            MenuRepository menuRepository,
            KategoriRepository kategoriRepository,
            LaporanService laporanService,
            PembayaranService pembayaranService,
            AntreanService antreanService) {
        if (!SwingUtilities.isEventDispatchThread()) {
            throw new IllegalStateException(
                    "LoginWorkspaceController harus dibuat pada Event Dispatch Thread.");
        }

        this.frame = Objects.requireNonNull(frame, "MainFrame tidak boleh null.");
        this.menuRepository = Objects.requireNonNull(menuRepository, "MenuRepository tidak boleh null.");
        this.kategoriRepository = Objects.requireNonNull(
                kategoriRepository,
                "KategoriRepository tidak boleh null.");
        this.laporanService = Objects.requireNonNull(laporanService, "LaporanService tidak boleh null.");
        this.pembayaranService = pembayaranService;
        this.antreanService = antreanService;
        this.loginPanel = new LoginPanel(
                Objects.requireNonNull(penggunaRepository, "PenggunaRepository tidak boleh null."),
                this::onAuthenticated);

        frame.setWorkspaceAccessGranted(false);
        frame.addRootView(MainFrame.ROOT_LOGIN, loginPanel);
        frame.showRootView(MainFrame.ROOT_LOGIN);
    }

    private void onAuthenticated(Pengguna pengguna) {
        activeUser = Objects.requireNonNull(pengguna, "Pengguna terautentikasi tidak boleh null.");
        WorkspacePanel workspace = frame.getWorkspacePanel();
        workspace.clearPages();

        try {
            String role = pengguna.getPeran();
            if ("ADMIN".equals(role)) {
                registerAdminPages(workspace);
            } else if ("KASIR".equals(role) && pembayaranService != null && pengguna instanceof Kasir kasir) {
                registerKasirPages(workspace, kasir);
            } else if ("KOKI".equals(role) && antreanService != null && pengguna instanceof Koki koki) {
                registerKokiPages(workspace, koki);
            } else if ("KASIR".equals(role) || "KOKI".equals(role)) {
                registerUnavailableRolePage(workspace, role);
            } else {
                throw new IllegalStateException("Peran pengguna tidak dikenal.");
            }

            String displayName = pengguna.getNama();
            if (displayName == null || displayName.isBlank()) {
                displayName = pengguna.getUsername();
            }
            frame.setUserDisplay(displayName + " \u00B7 " + role);
            workspace.setLogoutAction(this::logout);
            frame.setWorkspaceAccessGranted(true);
            frame.showWorkspacePage(workspace.getContentPanel().getActiveKey());
        } catch (RuntimeException exception) {
            workspace.clearPages();
            workspace.setLogoutAction(null);
            frame.setUserDisplay(null);
            frame.setWorkspaceAccessGranted(false);
            activeUser = null;
            loginPanel.reset();
            LOGGER.log(Level.SEVERE, "Workspace gagal disiapkan setelah login.", exception);
            JOptionPane.showMessageDialog(
                    frame,
                    "Ruang kerja gagal disiapkan. Silakan coba lagi.",
                    "Kesalahan Aplikasi",
                    JOptionPane.ERROR_MESSAGE);
        }
    }

    private void registerAdminPages(WorkspacePanel workspace) {
        PanelMenu panelMenu = new PanelMenu(menuRepository, kategoriRepository);
        PanelLaporan panelLaporan = new PanelLaporan(laporanService);

        workspace.registerPage(
                "menu",
                "Menu",
                "Ruang kerja / Menu",
                "DATA MASTER / POS DESKTOP",
                "Kelola menu",
                "Cari, tambah, ubah, dan hapus menu. Kelola kategori dari tempat yang sama.",
                "Validasi: harga > Rp0, stok >= 0, dan kode tidak boleh dipakai ulang.",
                panelMenu);
        workspace.registerPage(
                "laporan",
                "Laporan",
                "Ruang kerja / Laporan",
                "LAPORAN / POS DESKTOP",
                "Laporan penjualan",
                "Lihat riwayat, pendapatan LUNAS, dan menu terlaris berdasarkan waktu bayar.",
                "Ringkasan hanya menghitung pembayaran berstatus LUNAS.",
                panelLaporan);
    }

    private void registerKasirPages(WorkspacePanel workspace, Kasir kasir) {
        PanelPembayaran panelPembayaran = new PanelPembayaran(pembayaranService, null, kasir);
        PanelAntrean panelAntrean = antreanService != null
                ? new PanelAntrean(antreanService, kasir)
                : null;

        if (antreanService != null) {
            PanelKasir panelKasir = new PanelKasir(menuRepository, pembayaranService, kasir);
            panelKasir.setOnLanjutPembayaran(pesanan -> {
                panelPembayaran.setPesanan(pesanan);
                frame.showWorkspacePage("pembayaran");
            });
            panelKasir.setOnPembayaranBerhasil(panelAntrean::muatData);
            panelPembayaran.setOnPembayaranBerhasil(() -> {
                panelKasir.kosongkanKeranjangSetelahBayar();
                panelAntrean.muatData();
            });

            workspace.registerPage(
                    "kasir",
                    "Kasir",
                    "Ruang kerja / Kasir",
                    "KASIR / POS DESKTOP",
                    "Pemesanan kasir",
                    "Buat keranjang pesanan, lanjutkan ke pembayaran, atau konfirmasi langsung.",
                    "Tidak ada payment gateway; pajak dan service charge sementara Rp0.",
                    panelKasir);
        }

        workspace.registerPage(
                "pembayaran",
                "Pembayaran",
                "Ruang kerja / Pembayaran",
                "KASIR / POS DESKTOP",
                "Pembayaran pesanan",
                "Proses pembayaran tunai atau konfirmasi pembayaran non-tunai (QRIS/Transfer) secara manual.",
                "Tersimpan langsung ke MySQL tanpa payment gateway; pajak dan service charge sementara Rp0.",
                panelPembayaran);

        if (panelAntrean != null) {
            workspace.registerPage(
                    "antrean",
                    "Antrean",
                    "Ruang kerja / Antrean",
                    "KASIR / POS DESKTOP",
                    "Antrean pesanan",
                    "Pantau pesanan DIPROSES dan serahkan pesanan berstatus SIAP.",
                    "Kasir hanya dapat mengubah status SIAP -> SELESAI.",
                    panelAntrean);
        }
    }

    private void registerKokiPages(WorkspacePanel workspace, Koki koki) {
        PanelAntreanKokiUI panelAntrean = new PanelAntreanKokiUI(antreanService, koki);

        workspace.registerPage(
                "antrean",
                "Antrean",
                "Ruang kerja / Antrean",
                "DAPUR / POS DESKTOP",
                "Antrean dapur",
                "Pantau antrean nyata dan tandai SIAP setelah pesanan selesai dimasak.",
                "Koki hanya dapat mengubah status DIPROSES -> SIAP.",
                panelAntrean);
    }

    private void registerUnavailableRolePage(WorkspacePanel workspace, String role) {
        JPanel page = new JPanel(new BorderLayout());
        page.setOpaque(false);

        RoundedPanel card = RoundedPanel.createCard(new BorderLayout(0, ResJusTheme.SPACE_8));
        JLabel title = new JLabel("Halaman kerja " + role + " belum tersedia");
        title.setFont(ResJusTheme.fontBold(ResJusTheme.FONT_SIZE_SECTION));
        title.setForeground(ResJusTheme.TEXT_PRIMARY);

        JLabel message = new JLabel(
                "<html>Akun berhasil masuk, tetapi halaman kerja untuk peran ini "
                        + "belum tersedia pada tahap ini.</html>");
        message.setFont(ResJusTheme.fontRegular(ResJusTheme.FONT_SIZE_BODY));
        message.setForeground(ResJusTheme.TEXT_SECONDARY);
        message.setAlignmentX(Component.LEFT_ALIGNMENT);

        card.add(title, BorderLayout.NORTH);
        card.add(message, BorderLayout.CENTER);
        page.add(card, BorderLayout.NORTH);

        workspace.registerPage(
                "role-unavailable",
                "Informasi",
                "Ruang kerja / Informasi",
                role.toUpperCase() + " / POS DESKTOP",
                "Ruang kerja belum tersedia",
                "Fitur untuk peran ini belum termasuk dalam tahap implementasi saat ini.",
                "Gunakan Keluar untuk kembali ke layar login.",
                page);
    }

    private void logout() {
        if (activeUser == null) {
            return;
        }

        WorkspacePanel workspace = frame.getWorkspacePanel();
        workspace.clearPages();
        workspace.setLogoutAction(null);
        frame.setUserDisplay(null);
        activeUser = null;
        loginPanel.reset();
        frame.setWorkspaceAccessGranted(false);
        frame.showRootView(MainFrame.ROOT_LOGIN);
    }

    public LoginPanel getLoginPanel() {
        return loginPanel;
    }

    public Pengguna getActiveUser() {
        return activeUser;
    }
}
