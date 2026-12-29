package id.pbo.resjus;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Component;
import java.awt.Container;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.SwingUtilities;

import org.junit.jupiter.api.Test;

import id.pbo.resjus.gui.LoginPanel;
import id.pbo.resjus.gui.component.AlertBanner;
import id.pbo.resjus.gui.component.StyledTextField;
import id.pbo.resjus.model.Admin;
import id.pbo.resjus.model.Kasir;
import id.pbo.resjus.model.Pengguna;
import id.pbo.resjus.repository.PenggunaRepository;
import id.pbo.resjus.repository.PenggunaRepositoryMemori;

class LoginPanelTest {

    private static final String PASSWORD = "rahasia";

    @Test
    void inputKosongMenampilkanValidasiTanpaMemanggilRepository() throws Exception {
        AtomicInteger lookupCount = new AtomicInteger();
        LoginPanel panel = buatPanel(username -> {
            lookupCount.incrementAndGet();
            return null;
        }, pengguna -> {
        });

        SwingUtilities.invokeAndWait(() -> tombolLogin(panel).doClick());

        SwingUtilities.invokeAndWait(() -> {
            assertEquals(LoginPanel.State.INPUT_INVALID, panel.getState());
            assertEquals(AlertBanner.Type.WARNING, banner(panel).getType());
            assertTrue(banner(panel).isVisible());
            assertTrue(usernameField(panel).isInvalid());
            assertTrue(passwordField(panel).getPassword().length == 0);
        });
        assertEquals(0, lookupCount.get());
    }

    @Test
    void kredensialBenarMemanggilCallbackPadaEdt() throws Exception {
        PenggunaRepositoryMemori backingRepository = repositoryDenganAkunAktif();
        Pengguna expected = backingRepository.cariByUsername("kasir");
        AtomicReference<Boolean> lookupOnEdt = new AtomicReference<>(true);
        PenggunaRepository repository = username -> {
            lookupOnEdt.set(SwingUtilities.isEventDispatchThread());
            return backingRepository.cariByUsername(username);
        };
        AtomicReference<Pengguna> authenticated = new AtomicReference<>();
        AtomicReference<Boolean> callbackOnEdt = new AtomicReference<>(false);
        CountDownLatch callbackCalled = new CountDownLatch(1);
        LoginPanel panel = buatPanel(repository, pengguna -> {
            authenticated.set(pengguna);
            callbackOnEdt.set(SwingUtilities.isEventDispatchThread());
            callbackCalled.countDown();
        });

        masukkan(panel, "kasir", PASSWORD);
        SwingUtilities.invokeAndWait(() -> tombolLogin(panel).doClick());

        assertTrue(callbackCalled.await(5, TimeUnit.SECONDS));
        SwingUtilities.invokeAndWait(() -> {
        });
        assertSame(expected, authenticated.get());
        assertFalse(lookupOnEdt.get());
        assertTrue(callbackOnEdt.get());
        assertEquals(LoginPanel.State.NORMAL, bacaState(panel));
        assertEquals("", bacaPassword(panel));
    }

    @Test
    void passwordSalahDanPenggunaTidakDitemukanMemakaiPesanGenerikYangSama() throws Exception {
        PenggunaRepositoryMemori repository = repositoryDenganAkunAktif();
        AtomicInteger callbackCount = new AtomicInteger();
        LoginPanel wrongPassword = buatPanel(repository, pengguna -> callbackCount.incrementAndGet());
        masukkan(wrongPassword, "kasir", "salah");
        SwingUtilities.invokeAndWait(() -> tombolLogin(wrongPassword).doClick());
        tungguState(wrongPassword, LoginPanel.State.INVALID_CREDENTIALS);

        LoginPanel missingUser = buatPanel(repository, pengguna -> callbackCount.incrementAndGet());
        masukkan(missingUser, "tidak-ada", PASSWORD);
        SwingUtilities.invokeAndWait(() -> tombolLogin(missingUser).doClick());
        tungguState(missingUser, LoginPanel.State.INVALID_CREDENTIALS);

        assertEquals(pesanFeedback(wrongPassword), pesanFeedback(missingUser));
        assertEquals("Username atau kata sandi salah.", pesanFeedback(wrongPassword));
        assertEquals(0, callbackCount.get());
    }

    @Test
    void akunNonaktifTidakDapatLogin() throws Exception {
        PenggunaRepositoryMemori repository = new PenggunaRepositoryMemori();
        repository.simpan(new Admin(1, "Admin", "admin", Pengguna.hash(PASSWORD), false));
        AtomicInteger callbackCount = new AtomicInteger();
        LoginPanel panel = buatPanel(repository, pengguna -> callbackCount.incrementAndGet());

        masukkan(panel, "admin", PASSWORD);
        SwingUtilities.invokeAndWait(() -> tombolLogin(panel).doClick());
        tungguState(panel, LoginPanel.State.INVALID_CREDENTIALS);

        assertEquals("Username atau kata sandi salah.", pesanFeedback(panel));
        assertEquals(0, callbackCount.get());
    }

    @Test
    void usernameBerbedaKapitalisasiMengikutiPencarianRepository() throws Exception {
        PenggunaRepositoryMemori repository = repositoryDenganAkunAktif();
        AtomicReference<Pengguna> authenticated = new AtomicReference<>();
        CountDownLatch callbackCalled = new CountDownLatch(1);
        LoginPanel panel = buatPanel(repository, pengguna -> {
            authenticated.set(pengguna);
            callbackCalled.countDown();
        });

        masukkan(panel, "KASIR", PASSWORD);
        SwingUtilities.invokeAndWait(() -> tombolLogin(panel).doClick());

        assertTrue(callbackCalled.await(5, TimeUnit.SECONDS));
        assertEquals("kasir", authenticated.get().getUsername());
    }

    @Test
    void kegagalanRepositoryMenampilkanStateLayananTanpaDetailException() throws Exception {
        PenggunaRepository repository = username -> {
            throw new IllegalStateException("detail database rahasia");
        };
        LoginPanel panel = buatPanel(repository, pengguna -> {
        });

        masukkan(panel, "kasir", PASSWORD);
        SwingUtilities.invokeAndWait(() -> tombolLogin(panel).doClick());
        tungguState(panel, LoginPanel.State.SERVICE_ERROR);

        assertEquals(AlertBanner.Type.ERROR, bacaTipeBanner(panel));
        assertEquals(
                "Login tidak dapat diproses saat ini. Periksa koneksi lalu coba lagi.",
                pesanFeedback(panel));
        assertFalse(pesanFeedback(panel).contains("rahasia"));
    }

    @Test
    void tombolDinonaktifkanSelamaLoginDanMencegahLookupBerulang() throws Exception {
        PenggunaRepositoryMemori repositoryMemori = repositoryDenganAkunAktif();
        Pengguna pengguna = repositoryMemori.cariByUsername("kasir");
        CountDownLatch lookupStarted = new CountDownLatch(1);
        CountDownLatch allowLookupToFinish = new CountDownLatch(1);
        AtomicInteger lookupCount = new AtomicInteger();
        PenggunaRepository repository = username -> {
            lookupCount.incrementAndGet();
            lookupStarted.countDown();
            try {
                assertTrue(allowLookupToFinish.await(5, TimeUnit.SECONDS));
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException(exception);
            }
            return pengguna;
        };
        LoginPanel panel = buatPanel(repository, authenticated -> {
        });

        masukkan(panel, "kasir", PASSWORD);
        SwingUtilities.invokeAndWait(() -> tombolLogin(panel).doClick());
        assertTrue(lookupStarted.await(5, TimeUnit.SECONDS));

        SwingUtilities.invokeAndWait(() -> {
            assertEquals(LoginPanel.State.PROCESSING, panel.getState());
            assertFalse(tombolLogin(panel).isEnabled());
            assertTrue(indikatorProses(panel).isVisible());
            tombolLogin(panel).doClick();
        });
        assertEquals(1, lookupCount.get());

        allowLookupToFinish.countDown();
        tungguState(panel, LoginPanel.State.NORMAL);
        SwingUtilities.invokeAndWait(() -> assertTrue(tombolLogin(panel).isEnabled()));
    }

    private static PenggunaRepositoryMemori repositoryDenganAkunAktif() {
        PenggunaRepositoryMemori repository = new PenggunaRepositoryMemori();
        repository.simpan(new Kasir(2, "Budi", "kasir", Pengguna.hash(PASSWORD), true));
        return repository;
    }

    private static LoginPanel buatPanel(
            PenggunaRepository repository,
            java.util.function.Consumer<Pengguna> callback) throws Exception {
        AtomicReference<LoginPanel> panel = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> panel.set(new LoginPanel(repository, callback)));
        return panel.get();
    }

    private static void masukkan(LoginPanel panel, String username, String password) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            usernameField(panel).setText(username);
            passwordField(panel).setText(password);
        });
    }

    private static void tungguState(LoginPanel panel, LoginPanel.State expected) throws Exception {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        while (System.nanoTime() < deadline) {
            if (bacaState(panel) == expected) {
                return;
            }
            Thread.sleep(10);
        }
        assertEquals(expected, bacaState(panel), "State login tidak berubah sebelum batas waktu.");
    }

    private static LoginPanel.State bacaState(LoginPanel panel) throws Exception {
        AtomicReference<LoginPanel.State> state = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> state.set(panel.getState()));
        return state.get();
    }

    private static String bacaPassword(LoginPanel panel) throws Exception {
        AtomicReference<String> password = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> password.set(new String(passwordField(panel).getPassword())));
        return password.get();
    }

    private static String pesanFeedback(LoginPanel panel) throws Exception {
        AtomicReference<String> message = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> message.set(banner(panel).getMessage()));
        return message.get();
    }

    private static AlertBanner.Type bacaTipeBanner(LoginPanel panel) throws Exception {
        AtomicReference<AlertBanner.Type> type = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> type.set(banner(panel).getType()));
        return type.get();
    }

    private static JButton tombolLogin(LoginPanel panel) {
        return cariKomponen(panel, "btnLogin", JButton.class);
    }

    private static StyledTextField usernameField(LoginPanel panel) {
        return cariKomponen(panel, "txtUsernameLogin", StyledTextField.class);
    }

    private static JPasswordField passwordField(LoginPanel panel) {
        return cariKomponen(panel, "txtPasswordLogin", JPasswordField.class);
    }

    private static AlertBanner banner(LoginPanel panel) {
        return cariKomponen(panel, "bannerLogin", AlertBanner.class);
    }

    private static Component indikatorProses(LoginPanel panel) {
        return cariKomponen(panel, "indikatorProsesLogin", JPanel.class);
    }

    private static <T extends Component> T cariKomponen(
            Container parent,
            String name,
            Class<T> type) {
        T component = cariKomponenAtauNull(parent, name, type);
        if (component == null) {
            throw new AssertionError("Komponen tidak ditemukan: " + name);
        }
        return component;
    }

    private static <T extends Component> T cariKomponenAtauNull(
            Container parent,
            String name,
            Class<T> type) {
        if (name.equals(parent.getName()) && type.isInstance(parent)) {
            return type.cast(parent);
        }
        for (Component child : parent.getComponents()) {
            if (name.equals(child.getName()) && type.isInstance(child)) {
                return type.cast(child);
            }
            if (child instanceof Container) {
                T found = cariKomponenAtauNull((Container) child, name, type);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }
}
