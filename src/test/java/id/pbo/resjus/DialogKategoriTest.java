package id.pbo.resjus;

import static org.junit.jupiter.api.Assertions.*;

import java.awt.Component;
import java.awt.Container;
import java.awt.GraphicsEnvironment;
import java.awt.Window;
import java.awt.event.WindowEvent;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import id.pbo.resjus.gui.DialogKategori;
import id.pbo.resjus.gui.component.ActionButton;
import id.pbo.resjus.gui.component.AlertBanner;
import id.pbo.resjus.gui.component.ContentStatePanel;
import id.pbo.resjus.gui.component.StyledTable;
import id.pbo.resjus.gui.component.StyledTextField;
import id.pbo.resjus.model.KategoriMenu;
import id.pbo.resjus.repository.KategoriRepository;
import id.pbo.resjus.repository.KategoriRepositoryMemori;
import id.pbo.resjus.repository.MenuRepositoryMemori;
import id.pbo.resjus.service.KategoriService;

class DialogKategoriTest {

    private KategoriRepositoryMemori kategoriRepo;
    private MenuRepositoryMemori menuRepo;
    private KategoriService service;

    @BeforeEach
    void setUp() {
        kategoriRepo = new KategoriRepositoryMemori();
        kategoriRepo.simpan("Makanan");
        kategoriRepo.simpan("Minuman");
        menuRepo = new MenuRepositoryMemori();
        service = new KategoriService(kategoriRepo, menuRepo);
    }

    @Test
    void loadCrudDanReloadBerjalanDiLuarEdt() throws Exception {
        Assumptions.assumeFalse(GraphicsEnvironment.isHeadless());

        RecordingKategoriRepository repository = new RecordingKategoriRepository();
        repository.simpan("Makanan");
        repository.simpan("Minuman");
        RecordingMenuRepository menuRepository = new RecordingMenuRepository();
        KategoriService kategoriService = new KategoriService(repository, menuRepository);

        AtomicReference<DialogKategori> ref = new AtomicReference<>();
        try {
            DialogKategori dialog = buatDialog(kategoriService);
            ref.set(dialog);
            tungguSiap(dialog);

            SwingUtilities.invokeAndWait(() -> {
                StyledTable table = dialog.getTabelKategori();
                StyledTextField txtNama = findByName(dialog, "txtNama", StyledTextField.class);
                ActionButton btnTambah = findByName(dialog, "btnTambah", ActionButton.class);
                ActionButton btnSimpan = findByName(dialog, "btnSimpan", ActionButton.class);
                ActionButton btnHapus = findByName(dialog, "btnHapus", ActionButton.class);
                ActionButton btnReset = findByName(dialog, "btnReset", ActionButton.class);
                AlertBanner banner = findByName(dialog, "bannerKategori", AlertBanner.class);
                JLabel summary = findByName(dialog, "labelRingkasanKategori", JLabel.class);

                assertEquals(2, table.getRowCount());
                assertTrue(summary.getText().contains("2 kategori"));
                assertTrue(btnTambah.isEnabled());
                assertFalse(btnSimpan.isEnabled());
                assertFalse(btnHapus.isEnabled());

                txtNama.setText("   ");
                btnTambah.doClick();
            });
            tungguSiap(dialog);
            SwingUtilities.invokeAndWait(() -> {
                StyledTextField txtNama = findByName(dialog, "txtNama", StyledTextField.class);
                assertTrue(txtNama.isInvalid());
                assertEquals(
                        AlertBanner.Type.ERROR,
                        findByName(dialog, "bannerKategori", AlertBanner.class).getType());
                txtNama.setText("Camilan");
                findByName(dialog, "btnTambah", ActionButton.class).doClick();
            });
            tungguSiap(dialog);
            SwingUtilities.invokeAndWait(() -> {
                assertEquals(AlertBanner.Type.SUCCESS,
                        findByName(dialog, "bannerKategori", AlertBanner.class).getType());
                assertEquals(3, dialog.getTabelKategori().getRowCount());
            });
            assertNotNull(repository.cariNama("Camilan"));

            SwingUtilities.invokeAndWait(() -> {
                StyledTable table = dialog.getTabelKategori();
                StyledTextField txtNama = findByName(dialog, "txtNama", StyledTextField.class);
                table.setRowSelectionInterval(0, 0);
                assertEquals("Makanan", txtNama.getText());
                txtNama.setText("Makanan Berat");
                findByName(dialog, "btnSimpan", ActionButton.class).doClick();
            });
            tungguSiap(dialog);
            assertNotNull(repository.cariNama("Makanan Berat"));

            SwingUtilities.invokeAndWait(() -> {
                dialog.getTabelKategori().setRowSelectionInterval(1, 1);
                findByName(dialog, "btnReset", ActionButton.class).doClick();
                assertEquals("", findByName(dialog, "txtNama", StyledTextField.class).getText());
                siapkanKonfirmasiHapus();
                dialog.getTabelKategori().setRowSelectionInterval(2, 2);
                findByName(dialog, "btnHapus", ActionButton.class).doClick();
            });
            tungguSiap(dialog);
            assertNull(repository.cariNama("Camilan"));

            int jumlahReloadSebelum = repository.getJumlahMuat();
            SwingUtilities.invokeAndWait(dialog::muatData);
            tungguSiap(dialog);
            assertTrue(repository.getJumlahMuat() > jumlahReloadSebelum);
            assertFalse(repository.pernahDipanggilDiEdt());
            assertFalse(menuRepository.pernahDipanggilDiEdt());
        } finally {
            DialogKategori dialog = ref.get();
            if (dialog != null) {
                SwingUtilities.invokeAndWait(dialog::dispose);
            }
        }
    }

    @Test
    void gagalMemuatKategoriMenampilkanContentStateError() throws Exception {
        Assumptions.assumeFalse(GraphicsEnvironment.isHeadless());

        KategoriRepository repoGagal = new KategoriRepository() {
            @Override
            public List<KategoriMenu> semuaKategori() {
                throw new IllegalStateException("Koneksi DB bermasalah");
            }

            @Override
            public KategoriMenu cariId(int id) {
                return null;
            }

            @Override
            public KategoriMenu cariNama(String nama) {
                return null;
            }

            @Override
            public KategoriMenu simpan(String nama) {
                return null;
            }

            @Override
            public void perbarui(KategoriMenu kategori) {
            }

            @Override
            public void hapus(int id) {
            }
        };

        AtomicReference<DialogKategori> ref = new AtomicReference<>();
        try {
            SwingUtilities.invokeAndWait(() -> {
                DialogKategori dialog = new DialogKategori(
                        null,
                        new KategoriService(repoGagal, menuRepo));
                ref.set(dialog);
            });
            tungguKondisi(() -> {
                AtomicReference<Boolean> gagal = new AtomicReference<>(false);
                SwingUtilities.invokeAndWait(() -> gagal.set(
                        findByName(ref.get(), "statePanelKategori", ContentStatePanel.class).getState()
                                == ContentStatePanel.State.ERROR
                                && findByName(ref.get(), "btnTutup", ActionButton.class).isEnabled()));
                return gagal.get();
            }, "Pemuatan kategori gagal tidak ditampilkan.");
            SwingUtilities.invokeAndWait(() -> assertEquals(
                    ContentStatePanel.State.ERROR,
                    findByName(ref.get(), "statePanelKategori", ContentStatePanel.class).getState()));
        } finally {
            DialogKategori dialog = ref.get();
            if (dialog != null) {
                SwingUtilities.invokeAndWait(dialog::dispose);
            }
        }
    }

    @Test
    void loadingMencegahKlikGandaDanDialogTidakBisaDitutupSaatOperasiAktif() throws Exception {
        Assumptions.assumeFalse(GraphicsEnvironment.isHeadless());

        CountDownLatch tambahDimulai = new CountDownLatch(1);
        CountDownLatch izinkanTambah = new CountDownLatch(1);
        AtomicInteger jumlahTambah = new AtomicInteger();
        KategoriRepositoryMemori repository = new KategoriRepositoryMemori() {
            @Override
            public KategoriMenu simpan(String nama) {
                if ("Camilan".equals(nama)) {
                    jumlahTambah.incrementAndGet();
                    tambahDimulai.countDown();
                    tungguLatch(izinkanTambah);
                }
                return super.simpan(nama);
            }
        };
        repository.simpan("Makanan");
        KategoriService kategoriService = new KategoriService(repository, menuRepo);
        AtomicReference<DialogKategori> ref = new AtomicReference<>();

        try {
            DialogKategori dialog = buatDialog(kategoriService);
            ref.set(dialog);
            tungguSiap(dialog);
            SwingUtilities.invokeAndWait(() -> {
                findByName(dialog, "txtNama", StyledTextField.class).setText("Camilan");
                findByName(dialog, "btnTambah", ActionButton.class).doClick();
            });
            assertTrue(tambahDimulai.await(5, TimeUnit.SECONDS));

            AtomicBoolean closeDitolak = new AtomicBoolean();
            SwingUtilities.invokeAndWait(() -> {
                assertEquals(
                        ContentStatePanel.State.LOADING,
                        findByName(dialog, "statePanelKategori", ContentStatePanel.class).getState());
                assertFalse(findByName(dialog, "txtNama", StyledTextField.class).isEnabled());
                assertFalse(dialog.getTabelKategori().isEnabled());
                assertFalse(findByName(dialog, "btnTambah", ActionButton.class).isEnabled());
                assertFalse(findByName(dialog, "btnTutup", ActionButton.class).isEnabled());
                findByName(dialog, "btnTambah", ActionButton.class).doClick();
                findByName(dialog, "txtNama", StyledTextField.class).postActionEvent();

                AtomicBoolean sudahMencobaTutup = new AtomicBoolean();
                Timer timer = new Timer(40, event -> {
                    if (!sudahMencobaTutup.get()) {
                        dialog.dispatchEvent(new WindowEvent(dialog, WindowEvent.WINDOW_CLOSING));
                        closeDitolak.set(dialog.isVisible());
                        sudahMencobaTutup.set(true);
                        izinkanTambah.countDown();
                    } else if (findByName(dialog, "btnTutup", ActionButton.class).isEnabled()) {
                        dialog.dispatchEvent(new WindowEvent(dialog, WindowEvent.WINDOW_CLOSING));
                        ((Timer) event.getSource()).stop();
                    }
                });
                timer.start();
                dialog.setVisible(true);
            });

            assertTrue(closeDitolak.get(), "Dialog harus menolak penutupan selama operasi aktif.");
            assertEquals(1, jumlahTambah.get(), "Klik berulang tidak boleh menggandakan operasi.");
            assertFalse(dialogMasihTampil(ref.get()));
        } finally {
            izinkanTambah.countDown();
            DialogKategori dialog = ref.get();
            if (dialog != null) {
                SwingUtilities.invokeAndWait(dialog::dispose);
            }
        }
    }

    @Test
    void kegagalanTambahMenampilkanFeedbackDanMemulihkanKontrol() throws Exception {
        Assumptions.assumeFalse(GraphicsEnvironment.isHeadless());

        AtomicBoolean gagalSimpan = new AtomicBoolean();
        KategoriRepositoryMemori repository = new KategoriRepositoryMemori() {
            @Override
            public KategoriMenu simpan(String nama) {
                if (gagalSimpan.get()) {
                    throw new IllegalStateException("Penyimpanan tidak tersedia");
                }
                return super.simpan(nama);
            }
        };
        repository.simpan("Makanan");
        gagalSimpan.set(true);
        AtomicReference<DialogKategori> ref = new AtomicReference<>();
        try {
            DialogKategori dialog = buatDialog(new KategoriService(repository, menuRepo));
            ref.set(dialog);
            tungguSiap(dialog);
            SwingUtilities.invokeAndWait(() -> {
                findByName(dialog, "txtNama", StyledTextField.class).setText("Camilan");
                findByName(dialog, "btnTambah", ActionButton.class).doClick();
            });
            tungguSiap(dialog);
            SwingUtilities.invokeAndWait(() -> {
                AlertBanner banner = findByName(dialog, "bannerKategori", AlertBanner.class);
                assertTrue(banner.isVisible());
                assertEquals(AlertBanner.Type.ERROR, banner.getType());
                assertTrue(findByName(dialog, "btnTambah", ActionButton.class).isEnabled());
                assertTrue(findByName(dialog, "txtNama", StyledTextField.class).isEnabled());
                assertEquals(1, dialog.getTabelKategori().getRowCount());
            });
        } finally {
            DialogKategori dialog = ref.get();
            if (dialog != null) {
                SwingUtilities.invokeAndWait(dialog::dispose);
            }
        }
    }

    @Test
    void workerYangSelesaiSetelahDialogDibuangTidakMengubahTabel() throws Exception {
        Assumptions.assumeFalse(GraphicsEnvironment.isHeadless());

        CountDownLatch loadStarted = new CountDownLatch(1);
        CountDownLatch allowLoad = new CountDownLatch(1);
        CountDownLatch loadReturned = new CountDownLatch(1);
        KategoriRepositoryMemori repository = new KategoriRepositoryMemori() {
            @Override
            public List<KategoriMenu> semuaKategori() {
                loadStarted.countDown();
                tungguLatch(allowLoad);
                try {
                    return super.semuaKategori();
                } finally {
                    loadReturned.countDown();
                }
            }
        };
        repository.simpan("Makanan");
        AtomicReference<DialogKategori> ref = new AtomicReference<>();
        try {
            SwingUtilities.invokeAndWait(() -> ref.set(
                    new DialogKategori(null, new KategoriService(repository, menuRepo))));
            assertTrue(loadStarted.await(5, TimeUnit.SECONDS));
            SwingUtilities.invokeAndWait(ref.get()::dispose);
            allowLoad.countDown();
            assertTrue(loadReturned.await(5, TimeUnit.SECONDS));
            Thread.sleep(100);
            SwingUtilities.invokeAndWait(() -> assertEquals(0, ref.get().getTabelKategori().getRowCount()));
        } finally {
            allowLoad.countDown();
            if (ref.get() != null) {
                SwingUtilities.invokeAndWait(ref.get()::dispose);
            }
        }
    }

    private DialogKategori buatDialog(KategoriService kategoriService) throws Exception {
        AtomicReference<DialogKategori> ref = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> ref.set(new DialogKategori(null, kategoriService)));
        return ref.get();
    }

    private static void tungguSiap(DialogKategori dialog) throws Exception {
        tungguKondisi(() -> {
            AtomicReference<Boolean> siap = new AtomicReference<>(false);
            SwingUtilities.invokeAndWait(() -> siap.set(
                    findByName(dialog, "btnTutup", ActionButton.class).isEnabled()));
            return siap.get();
        }, "Operasi kategori tidak selesai sebelum batas waktu.");
    }

    private static void tungguKondisi(
            java.util.concurrent.Callable<Boolean> kondisi,
            String pesanGagal) throws Exception {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        while (System.nanoTime() < deadline) {
            if (kondisi.call()) {
                return;
            }
            Thread.sleep(10);
        }
        fail(pesanGagal);
    }

    private static void tungguLatch(CountDownLatch latch) {
        try {
            if (!latch.await(5, TimeUnit.SECONDS)) {
                throw new IllegalStateException("Waktu tunggu test habis.");
            }
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(exception);
        }
    }

    private static void siapkanKonfirmasiHapus() {
        Timer timer = new Timer(40, event -> {
            for (Window window : Window.getWindows()) {
                if (window instanceof JDialog
                        && window.isVisible()
                        && ((JDialog) window).getTitle().startsWith("Hapus kategori")) {
                    ActionButton tombolHapus = findButtonByText(
                            window, "Hapus kategori");
                    if (tombolHapus != null) {
                        tombolHapus.doClick();
                        ((Timer) event.getSource()).stop();
                        return;
                    }
                }
            }
        });
        timer.start();
    }

    private static ActionButton findButtonByText(Container root, String text) {
        for (Component component : root.getComponents()) {
            if (component instanceof ActionButton
                    && text.equals(((JButton) component).getText())) {
                return (ActionButton) component;
            }
            if (component instanceof Container) {
                ActionButton found = findButtonByText((Container) component, text);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    private static boolean dialogMasihTampil(DialogKategori dialog) throws Exception {
        AtomicBoolean visible = new AtomicBoolean(true);
        SwingUtilities.invokeAndWait(() -> visible.set(dialog.isVisible()));
        return visible.get();
    }

    private static final class RecordingKategoriRepository extends KategoriRepositoryMemori {
        private final AtomicBoolean dipanggilDiEdt = new AtomicBoolean();
        private final AtomicInteger jumlahMuat = new AtomicInteger();

        @Override
        public List<KategoriMenu> semuaKategori() {
            catatThread();
            jumlahMuat.incrementAndGet();
            return super.semuaKategori();
        }

        @Override
        public KategoriMenu cariId(int id) {
            catatThread();
            return super.cariId(id);
        }

        @Override
        public KategoriMenu cariNama(String nama) {
            catatThread();
            return super.cariNama(nama);
        }

        @Override
        public KategoriMenu simpan(String nama) {
            catatThread();
            return super.simpan(nama);
        }

        @Override
        public void perbarui(KategoriMenu kategori) {
            catatThread();
            super.perbarui(kategori);
        }

        @Override
        public void hapus(int id) {
            catatThread();
            super.hapus(id);
        }

        private void catatThread() {
            if (SwingUtilities.isEventDispatchThread()) {
                dipanggilDiEdt.set(true);
            }
        }

        private boolean pernahDipanggilDiEdt() {
            return dipanggilDiEdt.get();
        }

        private int getJumlahMuat() {
            return jumlahMuat.get();
        }
    }

    private static final class RecordingMenuRepository extends MenuRepositoryMemori {
        private final AtomicBoolean dipanggilDiEdt = new AtomicBoolean();

        @Override
        public List<id.pbo.resjus.model.MenuItem> semuaMenu() {
            if (SwingUtilities.isEventDispatchThread()) {
                dipanggilDiEdt.set(true);
            }
            return super.semuaMenu();
        }

        private boolean pernahDipanggilDiEdt() {
            return dipanggilDiEdt.get();
        }
    }

    private static <T extends Component> T findByName(Container root, String name, Class<T> type) {
        T found = findByNameOrNull(root, name, type);
        if (found == null) {
            throw new AssertionError("Komponen tidak ditemukan: " + name);
        }
        return found;
    }

    private static <T extends Component> T findByNameOrNull(Container root, String name, Class<T> type) {
        if (name.equals(root.getName()) && type.isInstance(root)) {
            return type.cast(root);
        }
        for (Component child : root.getComponents()) {
            if (name.equals(child.getName()) && type.isInstance(child)) {
                return type.cast(child);
            }
            if (child instanceof Container) {
                T found = findByNameOrNull((Container) child, name, type);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }
}
