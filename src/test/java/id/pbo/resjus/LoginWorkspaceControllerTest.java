package id.pbo.resjus;

import static org.junit.jupiter.api.Assertions.*;

import java.awt.Component;
import java.awt.Container;
import java.awt.GraphicsEnvironment;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.awt.Window;

import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JPasswordField;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

import id.pbo.resjus.gui.LoginPanel;
import id.pbo.resjus.gui.LoginWorkspaceController;
import id.pbo.resjus.gui.MainFrame;
import id.pbo.resjus.gui.koki.ui.PanelAntreanKokiUI;
import id.pbo.resjus.gui.component.StyledTextField;
import id.pbo.resjus.model.Admin;
import id.pbo.resjus.model.Kasir;
import id.pbo.resjus.model.Koki;
import id.pbo.resjus.model.LaporanTransaksi;
import id.pbo.resjus.model.MenuTerlaris;
import id.pbo.resjus.model.Pengguna;
import id.pbo.resjus.repository.KategoriRepositoryMemori;
import id.pbo.resjus.repository.LaporanRepository;
import id.pbo.resjus.repository.MenuRepositoryMemori;
import id.pbo.resjus.repository.PembayaranRepositoryMemori;
import id.pbo.resjus.repository.PenggunaRepositoryMemori;
import id.pbo.resjus.repository.PesananRepositoryMemori;
import id.pbo.resjus.service.AntreanService;
import id.pbo.resjus.service.LaporanService;
import id.pbo.resjus.service.PembayaranService;

class LoginWorkspaceControllerTest {

    private static final String PASSWORD = "kata-sandi-uji";

    @Test
    void aplikasiDimulaiDiLoginDanAdminMendapatHalamanYangDiizinkan() throws Exception {
        Harness harness = buatHarness(
                new Admin(1, "Admin ResJus", "admin", Pengguna.hash(PASSWORD), true));
        try {
            assertEquals(MainFrame.ROOT_LOGIN, harness.frame.getCurrentRootKey());
            assertFalse(harness.frame.isWorkspaceAccessGranted());
            assertEquals(0, harness.frame.getWorkspacePanel().getContentPanel().getPageCount());

            AtomicReference<IllegalStateException> accessDenied = new AtomicReference<>();
            SwingUtilities.invokeAndWait(() -> accessDenied.set(assertThrows(
                    IllegalStateException.class,
                    () -> harness.frame.showRootView(MainFrame.ROOT_WORKSPACE))));
            assertNotNull(accessDenied.get());

            login(harness.controller.getLoginPanel(), "admin");
            tungguRoot(harness.frame, MainFrame.ROOT_WORKSPACE);

            assertEquals("admin", harness.controller.getActiveUser().getUsername());
            assertEquals("Admin ResJus \u00B7 ADMIN", harness.frame.getWorkspacePanel()
                    .getTopBarPanel().getUserDisplay());
            assertTrue(harness.frame.getWorkspacePanel().getContentPanel().containsPage("menu"));
            assertTrue(harness.frame.getWorkspacePanel().getContentPanel().containsPage("laporan"));
            assertEquals(2, harness.frame.getWorkspacePanel().getSidebarPanel().getNavItemCount());
        } finally {
            harness.dispose();
        }
    }

    @Test
    void loginKasirTidakMembukaHalamanAdmin() throws Exception {
        Harness harness = buatHarness(
                new Kasir(2, "Sari Kasir", "kasir", Pengguna.hash(PASSWORD), true));
        try {
            login(harness.controller.getLoginPanel(), "kasir");
            tungguRoot(harness.frame, MainFrame.ROOT_WORKSPACE);

            assertEquals("Sari Kasir \u00B7 KASIR", harness.frame.getWorkspacePanel()
                    .getTopBarPanel().getUserDisplay());
            assertEquals(1, harness.frame.getWorkspacePanel().getContentPanel().getPageCount());
            assertTrue(harness.frame.getWorkspacePanel().getContentPanel()
                    .containsPage("role-unavailable"));
            assertFalse(harness.frame.getWorkspacePanel().getContentPanel().containsPage("menu"));
            assertFalse(harness.frame.getWorkspacePanel().getContentPanel().containsPage("laporan"));
        } finally {
            harness.dispose();
        }
    }

    @Test
    void loginKokiTidakMembukaHalamanAdmin() throws Exception {
        Harness harness = buatHarness(
                new Koki(3, "Dewi Koki", "koki", Pengguna.hash(PASSWORD), true));
        try {
            login(harness.controller.getLoginPanel(), "koki");
            tungguRoot(harness.frame, MainFrame.ROOT_WORKSPACE);

            assertEquals("Dewi Koki \u00B7 KOKI", harness.frame.getWorkspacePanel()
                    .getTopBarPanel().getUserDisplay());
            assertEquals(1, harness.frame.getWorkspacePanel().getContentPanel().getPageCount());
            assertTrue(harness.frame.getWorkspacePanel().getContentPanel()
                    .containsPage("role-unavailable"));
            assertFalse(harness.frame.getWorkspacePanel().getContentPanel().containsPage("menu"));
            assertFalse(harness.frame.getWorkspacePanel().getContentPanel().containsPage("laporan"));
        } finally {
            harness.dispose();
        }
    }

    @Test
    void roleTidakDikenalDitolakDanKembaliKeLogin() throws Exception {
        Pengguna penggunaAsing = new PenggunaPeranTidakDikenal(
                4,
                "Pengguna Asing",
                "asing",
                Pengguna.hash(PASSWORD),
                true);

        Harness harness = buatHarness(penggunaAsing);
        CountDownLatch dialogDitangani = new CountDownLatch(1);

        try {
            // Siapkan penutupan dialog error secara otomatis.
            jalankanEdt(() -> {
                Timer timer = new Timer(40, event -> {
                    for (Window window : Window.getWindows()) {
                        if (window instanceof JDialog
                                && window.isVisible()
                                && "Kesalahan Aplikasi".equals(((JDialog) window).getTitle())) {

                            JButton tombolOk = cariTombolAtauNull(
                                    (Container) window,
                                    "OK");

                            if (tombolOk != null) {
                                tombolOk.doClick();
                                ((Timer) event.getSource()).stop();
                                dialogDitangani.countDown();
                                return;
                            }
                        }
                    }
                });

                timer.start();
            });

            login(harness.controller.getLoginPanel(), "asing");

            assertTrue(
                    dialogDitangani.await(5, TimeUnit.SECONDS),
                    "Dialog penolakan role tidak muncul.");

            SwingUtilities.invokeAndWait(() -> {
                assertEquals(MainFrame.ROOT_LOGIN, harness.frame.getCurrentRootKey());
                assertFalse(harness.frame.isWorkspaceAccessGranted());
                assertNull(harness.controller.getActiveUser());

                assertEquals(
                        0,
                        harness.frame.getWorkspacePanel().getContentPanel().getPageCount());

                assertEquals(
                        0,
                        harness.frame.getWorkspacePanel().getSidebarPanel().getNavItemCount());
            });

            assertEquals("", bacaUsername(harness.controller.getLoginPanel()));
            assertEquals("", bacaPassword(harness.controller.getLoginPanel()));

        } finally {
            harness.dispose();
        }
    }

    @Test
    void logoutMembersihkanWorkspaceDanMemungkinkanLoginUlang() throws Exception {
        Harness harness = buatHarness(
                new Admin(1, "Admin ResJus", "admin", Pengguna.hash(PASSWORD), true),
                new Kasir(2, "Sari Kasir", "kasir", Pengguna.hash(PASSWORD), true));
        try {
            login(harness.controller.getLoginPanel(), "admin");
            tungguRoot(harness.frame, MainFrame.ROOT_WORKSPACE);
            assertTrue(harness.frame.getWorkspacePanel().getContentPanel().containsPage("menu"));

            jalankanEdt(() -> cariTombol(harness.frame, "Keluar").doClick());
            tungguRoot(harness.frame, MainFrame.ROOT_LOGIN);

            assertNull(harness.controller.getActiveUser());
            assertFalse(harness.frame.isWorkspaceAccessGranted());
            assertEquals(0, harness.frame.getWorkspacePanel().getContentPanel().getPageCount());
            assertEquals(0, harness.frame.getWorkspacePanel().getSidebarPanel().getNavItemCount());
            assertEquals("Ruang Kerja Desktop",
                    harness.frame.getWorkspacePanel().getTopBarPanel().getUserDisplay());
            assertEquals("", bacaUsername(harness.controller.getLoginPanel()));
            assertEquals("", bacaPassword(harness.controller.getLoginPanel()));
            assertEquals(LoginPanel.State.NORMAL, bacaState(harness.controller.getLoginPanel()));

            login(harness.controller.getLoginPanel(), "kasir");
            tungguRoot(harness.frame, MainFrame.ROOT_WORKSPACE);
            assertEquals("kasir", harness.controller.getActiveUser().getUsername());
            assertFalse(harness.frame.getWorkspacePanel().getContentPanel().containsPage("menu"));
            assertFalse(harness.frame.getWorkspacePanel().getContentPanel().containsPage("laporan"));
        } finally {
            harness.dispose();
        }
    }

    @Test
    void loginKasirDenganPembayaranServiceMembukaHalamanPembayaranDanLogout() throws Exception {
        Assumptions.assumeFalse(GraphicsEnvironment.isHeadless());

        PenggunaRepositoryMemori penggunaRepository = new PenggunaRepositoryMemori();
        Kasir kasir = new Kasir(2, "Sari Kasir", "kasir", Pengguna.hash(PASSWORD), true);
        penggunaRepository.simpan(kasir);
        PembayaranService pembayaranService = new PembayaranService(new PembayaranRepositoryMemori());

        AtomicReference<Harness> result = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> {
            MainFrame frame = new MainFrame("ResJus Login Pembayaran Test");
            LoginWorkspaceController controller = new LoginWorkspaceController(
                    frame,
                    penggunaRepository,
                    new MenuRepositoryMemori(),
                    new KategoriRepositoryMemori(),
                    new LaporanService(new LaporanRepositoryPalsu()),
                    pembayaranService);
            result.set(new Harness(frame, controller));
        });

        Harness harness = result.get();
        try {
            login(harness.controller.getLoginPanel(), "kasir");
            tungguRoot(harness.frame, MainFrame.ROOT_WORKSPACE);

            assertEquals("Sari Kasir \u00B7 KASIR", harness.frame.getWorkspacePanel()
                    .getTopBarPanel().getUserDisplay());
            assertTrue(harness.frame.getWorkspacePanel().getContentPanel().containsPage("pembayaran"));
            assertFalse(harness.frame.getWorkspacePanel().getContentPanel().containsPage("menu"));
            assertFalse(harness.frame.getWorkspacePanel().getContentPanel().containsPage("laporan"));

            SwingUtilities.invokeAndWait(() -> cariTombol(
                    harness.frame.getWorkspacePanel(), "Keluar").doClick());
            tungguRoot(harness.frame, MainFrame.ROOT_LOGIN);
            assertNull(harness.controller.getActiveUser());
            assertEquals(0, harness.frame.getWorkspacePanel().getContentPanel().getPageCount());
        } finally {
            harness.dispose();
        }
    }

    @Test
    void loginKasirDanKokiDenganServiceLengkapMendapatNavigasiSesuaiPeranDanLogout() throws Exception {
        Assumptions.assumeFalse(GraphicsEnvironment.isHeadless());

        PenggunaRepositoryMemori penggunaRepository = new PenggunaRepositoryMemori();
        Kasir kasir = new Kasir(2, "Sari Kasir", "kasir", Pengguna.hash(PASSWORD), true);
        Koki koki = new Koki(3, "Dewi Koki", "koki", Pengguna.hash(PASSWORD), true);
        penggunaRepository.simpan(kasir);
        penggunaRepository.simpan(koki);

        PembayaranRepositoryMemori bayarRepo = new PembayaranRepositoryMemori();
        PembayaranService pembayaranService = new PembayaranService(bayarRepo);
        AntreanService antreanService = new AntreanService(new PesananRepositoryMemori(bayarRepo));

        AtomicReference<Harness> result = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> {
            MainFrame frame = new MainFrame("ResJus Full Role Test");
            LoginWorkspaceController controller = new LoginWorkspaceController(
                    frame,
                    penggunaRepository,
                    new MenuRepositoryMemori(),
                    new KategoriRepositoryMemori(),
                    new LaporanService(new LaporanRepositoryPalsu()),
                    pembayaranService,
                    antreanService);
            result.set(new Harness(frame, controller));
        });

        Harness harness = result.get();
        try {
            // Kasir: Kasir, Pembayaran, Antrean (tanpa Menu & Laporan).
            login(harness.controller.getLoginPanel(), "kasir");
            tungguRoot(harness.frame, MainFrame.ROOT_WORKSPACE);
            assertEquals(3, harness.frame.getWorkspacePanel().getSidebarPanel().getNavItemCount());
            assertTrue(harness.frame.getWorkspacePanel().getContentPanel().containsPage("kasir"));
            assertTrue(harness.frame.getWorkspacePanel().getContentPanel().containsPage("pembayaran"));
            assertTrue(harness.frame.getWorkspacePanel().getContentPanel().containsPage("antrean"));
            assertFalse(harness.frame.getWorkspacePanel().getContentPanel().containsPage("menu"));
            assertFalse(harness.frame.getWorkspacePanel().getContentPanel().containsPage("laporan"));

            SwingUtilities.invokeAndWait(() -> cariTombol(
                    harness.frame.getWorkspacePanel(), "Keluar").doClick());
            tungguRoot(harness.frame, MainFrame.ROOT_LOGIN);
            assertNull(harness.controller.getActiveUser());
            assertEquals(0, harness.frame.getWorkspacePanel().getContentPanel().getPageCount());

            // Koki: hanya Antrean Dapur.
            login(harness.controller.getLoginPanel(), "koki");
            tungguRoot(harness.frame, MainFrame.ROOT_WORKSPACE);
            assertEquals(1, harness.frame.getWorkspacePanel().getSidebarPanel().getNavItemCount());
            assertTrue(harness.frame.getWorkspacePanel().getContentPanel().containsPage("antrean"));
            assertInstanceOf(
                    PanelAntreanKokiUI.class,
                    harness.frame.getWorkspacePanel().getContentPanel().getPage("antrean"));
            assertFalse(harness.frame.getWorkspacePanel().getContentPanel().containsPage("kasir"));
            assertFalse(harness.frame.getWorkspacePanel().getContentPanel().containsPage("pembayaran"));
            assertFalse(harness.frame.getWorkspacePanel().getContentPanel().containsPage("menu"));
            assertFalse(harness.frame.getWorkspacePanel().getContentPanel().containsPage("laporan"));
        } finally {
            harness.dispose();
        }
    }

    private static Harness buatHarness(Pengguna... pengguna) throws Exception {
        Assumptions.assumeFalse(GraphicsEnvironment.isHeadless());

        PenggunaRepositoryMemori penggunaRepository = new PenggunaRepositoryMemori();
        for (Pengguna akun : pengguna) {
            penggunaRepository.simpan(akun);
        }

        AtomicReference<Harness> result = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> {
            MainFrame frame = new MainFrame("ResJus Login Test");
            LoginWorkspaceController controller = new LoginWorkspaceController(
                    frame,
                    penggunaRepository,
                    new MenuRepositoryMemori(),
                    new KategoriRepositoryMemori(),
                    new LaporanService(new LaporanRepositoryPalsu()));
            result.set(new Harness(frame, controller));
        });
        return result.get();
    }

    private static void login(LoginPanel panel, String username) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            cariKomponen(panel, "txtUsernameLogin", StyledTextField.class).setText(username);
            cariKomponen(panel, "txtPasswordLogin", JPasswordField.class).setText(PASSWORD);
            cariTombol(panel, "Masuk").doClick();
        });
    }

    private static void tungguRoot(MainFrame frame, String expected) throws Exception {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        while (System.nanoTime() < deadline) {
            AtomicReference<String> current = new AtomicReference<>();
            SwingUtilities.invokeAndWait(() -> current.set(frame.getCurrentRootKey()));
            if (expected.equals(current.get())) {
                return;
            }
            Thread.sleep(10);
        }
        assertEquals(expected, frame.getCurrentRootKey(), "Root view tidak berubah sebelum batas waktu.");
    }

    private static String bacaUsername(LoginPanel panel) throws Exception {
        AtomicReference<String> value = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> value.set(
                cariKomponen(panel, "txtUsernameLogin", StyledTextField.class).getText()));
        return value.get();
    }

    private static String bacaPassword(LoginPanel panel) throws Exception {
        AtomicReference<String> value = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> value.set(new String(
                cariKomponen(panel, "txtPasswordLogin", JPasswordField.class).getPassword())));
        return value.get();
    }

    private static LoginPanel.State bacaState(LoginPanel panel) throws Exception {
        AtomicReference<LoginPanel.State> value = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> value.set(panel.getState()));
        return value.get();
    }

    private static void jalankanEdt(Runnable action) throws Exception {
        SwingUtilities.invokeAndWait(action);
    }

    private static JButton cariTombol(Container parent, String text) {
        JButton result = cariTombolAtauNull(parent, text);
        if (result == null) {
            throw new AssertionError("Tombol tidak ditemukan: " + text);
        }
        return result;
    }

    private static JButton cariTombolAtauNull(Container parent, String text) {
        for (Component component : parent.getComponents()) {
            if (component instanceof JButton && text.equals(((JButton) component).getText())) {
                return (JButton) component;
            }
            if (component instanceof Container) {
                JButton result = cariTombolAtauNull((Container) component, text);
                if (result != null) {
                    return result;
                }
            }
        }
        return null;
    }

    private static <T extends Component> T cariKomponen(
            Container parent,
            String name,
            Class<T> type) {
        if (name.equals(parent.getName()) && type.isInstance(parent)) {
            return type.cast(parent);
        }
        for (Component component : parent.getComponents()) {
            if (name.equals(component.getName()) && type.isInstance(component)) {
                return type.cast(component);
            }
            if (component instanceof Container) {
                T result = cariKomponenAtauNull((Container) component, name, type);
                if (result != null) {
                    return result;
                }
            }
        }
        throw new AssertionError("Komponen tidak ditemukan: " + name);
    }

    private static <T extends Component> T cariKomponenAtauNull(
            Container parent,
            String name,
            Class<T> type) {
        if (name.equals(parent.getName()) && type.isInstance(parent)) {
            return type.cast(parent);
        }
        for (Component component : parent.getComponents()) {
            if (name.equals(component.getName()) && type.isInstance(component)) {
                return type.cast(component);
            }
            if (component instanceof Container) {
                T result = cariKomponenAtauNull((Container) component, name, type);
                if (result != null) {
                    return result;
                }
            }
        }
        return null;
    }

    private static final class PenggunaPeranTidakDikenal extends Pengguna {

        private PenggunaPeranTidakDikenal(
                int idPengguna,
                String nama,
                String username,
                String passwordHash,
                boolean aktif) {

            super(idPengguna, nama, username, passwordHash, aktif);
        }

        @Override
        public String getPeran() {
            return "SUPERUSER";
        }
    }

    private static final class Harness {
        private final MainFrame frame;
        private final LoginWorkspaceController controller;

        private Harness(MainFrame frame, LoginWorkspaceController controller) {
            this.frame = frame;
            this.controller = controller;
        }

        private void dispose() throws Exception {
            SwingUtilities.invokeAndWait(frame::dispose);
        }
    }

    private static final class LaporanRepositoryPalsu implements LaporanRepository {
        @Override
        public List<LaporanTransaksi> cariTransaksi(LocalDate tanggalAwal, LocalDate tanggalAkhir) {
            return List.of();
        }

        @Override
        public BigDecimal hitungPendapatanLunas(LocalDate tanggalAwal, LocalDate tanggalAkhir) {
            return BigDecimal.ZERO;
        }

        @Override
        public List<MenuTerlaris> cariMenuTerlaris(LocalDate tanggalAwal, LocalDate tanggalAkhir) {
            return List.of();
        }
    }
}
