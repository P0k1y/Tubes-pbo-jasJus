package id.pbo.resjus;

import static org.junit.jupiter.api.Assertions.*;

import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.GridBagLayout;
import java.awt.Window;
import java.math.BigDecimal;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BooleanSupplier;

import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import id.pbo.resjus.gui.DialogKategori;
import id.pbo.resjus.gui.PanelMenu;
import id.pbo.resjus.gui.component.ActionButton;
import id.pbo.resjus.gui.component.AlertBanner;
import id.pbo.resjus.gui.component.ContentStatePanel;
import id.pbo.resjus.gui.component.StyledComboBox;
import id.pbo.resjus.gui.component.StyledTable;
import id.pbo.resjus.gui.component.StyledTextField;
import id.pbo.resjus.model.KategoriMenu;
import id.pbo.resjus.model.MenuItem;
import id.pbo.resjus.repository.KategoriRepository;
import id.pbo.resjus.repository.KategoriRepositoryMemori;
import id.pbo.resjus.repository.MenuRepository;
import id.pbo.resjus.repository.MenuRepositoryMemori;

class PanelMenuTest {

    private KategoriRepositoryMemori kategoriRepo;
    private MenuRepositoryMemori menuRepo;
    private KategoriMenu makanan;
    private KategoriMenu minuman;

    @BeforeEach
    void setUp() {
        kategoriRepo = new KategoriRepositoryMemori();
        makanan = kategoriRepo.simpan("Makanan");
        minuman = kategoriRepo.simpan("Minuman");

        menuRepo = new MenuRepositoryMemori();
        menuRepo.simpan(new MenuItem(
                1, "M001", "Nasi Goreng", makanan,
                new BigDecimal("25000"), 15, true));
        menuRepo.simpan(new MenuItem(
                2, "D001", "Es Teh", minuman,
                new BigDecimal("8000"), 0, true));
    }

    private PanelMenu buatPanel() throws Exception {
        AtomicReference<PanelMenu> ref = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> ref.set(new PanelMenu(menuRepo, kategoriRepo)));
        PanelMenu panel = ref.get();
        tungguPemuatanAwal(panel);
        return panel;
    }

    @Test
    void strukturContainerDanDataAwalTerbentuk() throws Exception {
        PanelMenu panel = buatPanel();

        SwingUtilities.invokeAndWait(() -> {
            assertNotNull(panel.getMainMenuContainer());
            assertInstanceOf(GridBagLayout.class, panel.getMainMenuContainer().getLayout());
            assertNotNull(panel.getMenuListPanel());
            assertNotNull(panel.getMenuFormPanel());

            StyledTable table = panel.getTabelMenu();
            assertEquals(6, table.getColumnCount());
            assertEquals(2, table.getRowCount());
            assertEquals("M001", table.getValueAt(0, 0));
            assertEquals("TERSEDIA", table.getValueAt(0, 5));
            assertEquals("HABIS", table.getValueAt(1, 5));

            JLabel summary = findByName(panel, "labelRingkasanMenu", JLabel.class);
            assertTrue(summary.getText().contains("2 menu"));
            assertTrue(summary.getText().contains("1 menu habis"));

            panel.setSize(new Dimension(1024, 640));
            layoutAnak(panel);
            assertTrue(panel.getMenuListPanel().getWidth() > panel.getMenuFormPanel().getWidth());
        });
    }

    @Test
    void pencarianDanFilterKategoriMenyaringTabel() throws Exception {
        PanelMenu panel = buatPanel();

        SwingUtilities.invokeAndWait(() -> {
            StyledTextField txtCari = findByName(panel, "txtCari", StyledTextField.class);
            @SuppressWarnings("unchecked")
            StyledComboBox<Object> cmbFilter = findByName(panel, "cmbFilterKategori", StyledComboBox.class);
            StyledTable table = panel.getTabelMenu();

            txtCari.setText("Nasi");
        });
        tungguKondisi(() -> panel.getTabelMenu().getRowCount() == 1, "Pencarian menu tidak selesai.");
        SwingUtilities.invokeAndWait(() -> {
            StyledTextField txtCari = findByName(panel, "txtCari", StyledTextField.class);
            StyledTable table = panel.getTabelMenu();
            assertEquals(1, table.getRowCount());
            assertEquals("M001", table.getValueAt(0, 0));

            txtCari.setText("");
        });
        tungguKondisi(() -> panel.getTabelMenu().getRowCount() == 2, "Pencarian kosong tidak selesai.");
        SwingUtilities.invokeAndWait(() -> {
            @SuppressWarnings("unchecked")
            StyledComboBox<Object> cmbFilter = findByName(panel, "cmbFilterKategori", StyledComboBox.class);
            StyledTable table = panel.getTabelMenu();
            assertEquals(2, table.getRowCount());

            cmbFilter.setSelectedItem(minuman);
        });
        tungguKondisi(() -> panel.getTabelMenu().getRowCount() == 1, "Filter kategori tidak selesai.");
        SwingUtilities.invokeAndWait(() -> {
            @SuppressWarnings("unchecked")
            StyledComboBox<Object> cmbFilter = findByName(panel, "cmbFilterKategori", StyledComboBox.class);
            StyledTable table = panel.getTabelMenu();
            assertEquals(1, table.getRowCount());
            assertEquals("D001", table.getValueAt(0, 0));

            cmbFilter.setSelectedIndex(0);
        });
        tungguKondisi(() -> panel.getTabelMenu().getRowCount() == 2, "Filter semua kategori tidak selesai.");
    }

    @Test
    void pilihBarisEditDanResetFormBerjalanSesuaiMode() throws Exception {
        PanelMenu panel = buatPanel();

        SwingUtilities.invokeAndWait(() -> {
            StyledTable table = panel.getTabelMenu();
            StyledTextField txtKode = findByName(panel, "txtKode", StyledTextField.class);
            StyledTextField txtNama = findByName(panel, "txtNama", StyledTextField.class);
            StyledTextField txtHarga = findByName(panel, "txtHarga", StyledTextField.class);
            StyledTextField txtStok = findByName(panel, "txtStok", StyledTextField.class);
            ActionButton btnTambah = findByName(panel, "btnTambah", ActionButton.class);
            ActionButton btnSimpan = findByName(panel, "btnSimpan", ActionButton.class);
            ActionButton btnHapus = findByName(panel, "btnHapus", ActionButton.class);
            ActionButton btnReset = findByName(panel, "btnReset", ActionButton.class);

            assertTrue(txtKode.isEditable());
            assertTrue(btnTambah.isEnabled());
            assertFalse(btnSimpan.isEnabled());
            assertFalse(btnHapus.isEnabled());

            table.setRowSelectionInterval(0, 0);
        });
        tungguKondisi(
                () -> "M001".equals(findByName(panel, "txtKode", StyledTextField.class).getText())
                        && findByName(panel, "btnSimpan", ActionButton.class).isEnabled(),
                "Detail menu tidak selesai dimuat.");

        SwingUtilities.invokeAndWait(() -> {
            StyledTable table = panel.getTabelMenu();
            StyledTextField txtKode = findByName(panel, "txtKode", StyledTextField.class);
            StyledTextField txtNama = findByName(panel, "txtNama", StyledTextField.class);
            StyledTextField txtHarga = findByName(panel, "txtHarga", StyledTextField.class);
            StyledTextField txtStok = findByName(panel, "txtStok", StyledTextField.class);
            ActionButton btnTambah = findByName(panel, "btnTambah", ActionButton.class);
            ActionButton btnSimpan = findByName(panel, "btnSimpan", ActionButton.class);
            ActionButton btnHapus = findByName(panel, "btnHapus", ActionButton.class);
            ActionButton btnReset = findByName(panel, "btnReset", ActionButton.class);

            assertEquals("M001", txtKode.getText());
            assertEquals("Nasi Goreng", txtNama.getText());
            assertFalse(txtKode.isEditable());
            assertFalse(btnTambah.isEnabled());
            assertTrue(btnSimpan.isEnabled());
            assertTrue(btnHapus.isEnabled());

            txtNama.setText("Nasi Goreng Spesial");
            txtHarga.setText("28.000");
            txtStok.setText("12");
            btnSimpan.doClick();
        });
        tungguKondisi(
                () -> "Nasi Goreng Spesial".equals(panel.getTabelMenu().getValueAt(0, 1))
                        && findByName(panel, "btnTambah", ActionButton.class).isEnabled()
                        && !findByName(panel, "btnSimpan", ActionButton.class).isEnabled(),
                "Perubahan menu tidak selesai disimpan.");
        MenuItem updated = menuRepo.cariKode("M001");
        assertNotNull(updated);
        assertEquals("Nasi Goreng Spesial", updated.getNama());
        assertEquals(new BigDecimal("28000.00"), updated.getHarga());
        assertEquals(12, updated.getStok());

        SwingUtilities.invokeAndWait(() -> panel.getTabelMenu().setRowSelectionInterval(0, 0));
        tungguKondisi(
                () -> findByName(panel, "btnSimpan", ActionButton.class).isEnabled(),
                "Detail menu tidak dimuat ulang.");
        SwingUtilities.invokeAndWait(() -> {
            StyledTextField txtKode = findByName(panel, "txtKode", StyledTextField.class);
            ActionButton btnReset = findByName(panel, "btnReset", ActionButton.class);
            btnReset.doClick();
            assertEquals("", txtKode.getText());
            assertTrue(txtKode.isEditable());
            assertTrue(findByName(panel, "btnTambah", ActionButton.class).isEnabled());
            assertFalse(findByName(panel, "btnSimpan", ActionButton.class).isEnabled());
        });
    }

    @Test
    void tambahMenuDanValidasiInputMenampilkanFeedbackKonsisten() throws Exception {
        PanelMenu panel = buatPanel();

        SwingUtilities.invokeAndWait(() -> {
            StyledTextField txtKode = findByName(panel, "txtKode", StyledTextField.class);
            StyledTextField txtNama = findByName(panel, "txtNama", StyledTextField.class);
            StyledTextField txtHarga = findByName(panel, "txtHarga", StyledTextField.class);
            StyledTextField txtStok = findByName(panel, "txtStok", StyledTextField.class);
            ActionButton btnTambah = findByName(panel, "btnTambah", ActionButton.class);
            AlertBanner banner = findByName(panel, "formBanner", AlertBanner.class);

            // Uji input harga tidak valid -> inline error & invalid state
            txtKode.setText("D002");
            txtNama.setText("Es Jeruk");
            txtHarga.setText("abc");
            txtStok.setText("10");
            btnTambah.doClick();

            assertTrue(txtHarga.isInvalid());
            assertTrue(banner.isVisible());
            assertEquals(AlertBanner.Type.ERROR, banner.getType());
            assertNull(menuRepo.cariKode("D002"));

            // Perbaiki input dan tambah berhasil
            txtHarga.setText("12000");
            btnTambah.doClick();
        });
        tungguKondisi(() -> {
            AlertBanner banner = findByName(panel, "formBanner", AlertBanner.class);
            return panel.getTabelMenu().getRowCount() == 3
                    && banner.isVisible()
                    && banner.getType() == AlertBanner.Type.SUCCESS
                    && findByName(panel, "btnTambah", ActionButton.class).isEnabled();
        }, "Penambahan menu tidak selesai.");
        assertNotNull(menuRepo.cariKode("D002"));
        SwingUtilities.invokeAndWait(() -> assertFalse(
                findByName(panel, "txtHarga", StyledTextField.class).isInvalid()));
    }

    @Test
    void gagalMemuatMenuMenampilkanContentStateError() throws Exception {
        MenuRepository repoGagal = new MenuRepository() {
            @Override
            public List<MenuItem> semuaMenu() {
                throw new IllegalStateException("Koneksi DB terputus");
            }

            @Override
            public MenuItem cariKode(String kode) {
                return null;
            }

            @Override
            public List<MenuItem> cari(String kataKunci) {
                throw new IllegalStateException("Koneksi DB terputus");
            }

            @Override
            public void simpan(MenuItem menu) {
            }

            @Override
            public void perbarui(MenuItem menu) {
            }

            @Override
            public boolean digunakanDalamPesanan(int idMenu) {
                return false;
            }

            @Override
            public void hapus(String kode) {
            }
        };

        AtomicReference<PanelMenu> ref = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> ref.set(new PanelMenu(repoGagal, kategoriRepo)));
        tungguPemuatanAwal(ref.get());

        SwingUtilities.invokeAndWait(() -> {
            ContentStatePanel statePanel = findByName(ref.get(), "statePanel", ContentStatePanel.class);
            assertEquals(ContentStatePanel.State.ERROR, statePanel.getState());
        });
    }

    @Test
    void crudMenuBerjalanDiLuarEdtDanMemuatUlangTabelSekali() throws Exception {
        TrackingKategoriRepository categories = new TrackingKategoriRepository();
        KategoriMenu localMakanan = categories.simpan("Makanan");
        KategoriMenu localMinuman = categories.simpan("Minuman");
        TrackingMenuRepository menus = new TrackingMenuRepository();
        menus.simpan(menu(1, "M001", "Nasi Goreng", localMakanan));
        menus.simpan(menu(2, "D001", "Es Teh", localMinuman));
        int insertCountBefore = menus.insertCount.get();
        PanelMenu panel = buatPanel(menus, categories);

        assertFalse(categories.dipanggilDiEdt.get());
        assertFalse(menus.dipanggilDiEdt.get());

        pilihKode(panel, "M001");
        tungguKondisi(
                () -> findByName(panel, "btnSimpan", ActionButton.class).isEnabled(),
                "Detail menu untuk update tidak selesai dimuat.");
        SwingUtilities.invokeAndWait(() -> {
            findByName(panel, "txtNama", StyledTextField.class).setText("Nasi Spesial");
            findByName(panel, "btnSimpan", ActionButton.class).doClick();
        });
        tungguKondisi(() -> rowContains(panel, "Nasi Spesial"), "Update menu tidak selesai.");
        assertEquals(1, menus.updateCount.get());

        SwingUtilities.invokeAndWait(() -> {
            findByName(panel, "txtKode", StyledTextField.class).setText("M002");
            findByName(panel, "txtNama", StyledTextField.class).setText("Jus Mangga");
            findByName(panel, "txtHarga", StyledTextField.class).setText("15000");
            findByName(panel, "txtStok", StyledTextField.class).setText("8");
            findByName(panel, "btnTambah", ActionButton.class).doClick();
        });
        tungguKondisi(() -> panel.getTabelMenu().getRowCount() == 3, "Tambah menu tidak selesai.");
        assertEquals(insertCountBefore + 1, menus.insertCount.get());

        SwingUtilities.invokeAndWait(() -> {
            int row = findViewRow(panel.getTabelMenu(), "D001");
            panel.getTabelMenu().setRowSelectionInterval(row, row);
        });
        tungguKondisi(
                () -> findByName(panel, "btnHapus", ActionButton.class).isEnabled(),
                "Detail menu untuk hapus tidak selesai dimuat.");
        SwingUtilities.invokeAndWait(() -> {
            siapkanKonfirmasiHapusMenu();
            findByName(panel, "btnHapus", ActionButton.class).doClick();
        });
        tungguKondisi(() -> panel.getTabelMenu().getRowCount() == 2, "Hapus menu tidak selesai.");
        assertEquals(1, menus.deleteCount.get());

        assertFalse(categories.dipanggilDiEdt.get());
        assertFalse(menus.dipanggilDiEdt.get());
        assertEquals(4, menus.searchCount.get(), "Setiap mutasi cukup memuat ulang daftar satu kali.");
    }

    @Test
    void pencarianTerbaruMenangWalauWorkerLamaSelesaiBelakangan() throws Exception {
        CountDownLatch slowStarted = new CountDownLatch(1);
        CountDownLatch releaseSlow = new CountDownLatch(1);
        CountDownLatch fastStarted = new CountDownLatch(1);
        CountDownLatch releaseFast = new CountDownLatch(1);
        AtomicBoolean dipanggilDiEdt = new AtomicBoolean();
        KategoriMenu food = kategoriRepo.cariId(makanan.getIdKategori());
        MenuItem slowMenu = menu(1, "M001", "Nasi Goreng", food);
        MenuRepositoryMemori repository = new MenuRepositoryMemori() {
            @Override
            public List<MenuItem> cari(String kataKunci) {
                if (SwingUtilities.isEventDispatchThread()) {
                    dipanggilDiEdt.set(true);
                }
                if ("slow".equals(kataKunci)) {
                    slowStarted.countDown();
                    tungguTanpaMembatalkan(releaseSlow);
                    return List.of(slowMenu);
                }
                if ("Es Teh".equals(kataKunci)) {
                    fastStarted.countDown();
                    tungguTanpaMembatalkan(releaseFast);
                }
                return super.cari(kataKunci);
            }
        };
        repository.simpan(menu(1, "M001", "Nasi Goreng", food));
        repository.simpan(menu(2, "D001", "Es Teh", kategoriRepo.cariId(minuman.getIdKategori())));
        PanelMenu panel = buatPanel(repository, kategoriRepo);

        try {
            SwingUtilities.invokeAndWait(() -> findByName(panel, "txtCari", StyledTextField.class).setText("slow"));
            assertTrue(slowStarted.await(5, TimeUnit.SECONDS));
            SwingUtilities.invokeAndWait(() -> {
                assertEquals(
                        ContentStatePanel.State.LOADING,
                        findByName(panel, "statePanel", ContentStatePanel.class).getState());
                assertTrue(findByName(panel, "txtCari", StyledTextField.class).isEnabled());
                assertFalse(panel.getTabelMenu().isEnabled());
            });
            SwingUtilities.invokeAndWait(() -> findByName(panel, "txtCari", StyledTextField.class).setText("Es Teh"));
            assertTrue(fastStarted.await(5, TimeUnit.SECONDS));
            releaseFast.countDown();
            tungguKondisi(() -> tableContainsCode(panel, "D001"), "Hasil pencarian terbaru tidak tampil.");
            releaseSlow.countDown();
            Thread.sleep(100);
            SwingUtilities.invokeAndWait(() -> {
                assertEquals(1, panel.getTabelMenu().getRowCount());
                assertEquals("D001", panel.getTabelMenu().getValueAt(0, 0));
            });
            assertFalse(dipanggilDiEdt.get());
        } finally {
            releaseFast.countDown();
            releaseSlow.countDown();
        }
    }

    @Test
    void pemilihanBaruMencegahDetailLamaMenimpaForm() throws Exception {
        CountDownLatch firstStarted = new CountDownLatch(1);
        CountDownLatch releaseFirst = new CountDownLatch(1);
        CountDownLatch secondStarted = new CountDownLatch(1);
        CountDownLatch releaseSecond = new CountDownLatch(1);
        AtomicBoolean dipanggilDiEdt = new AtomicBoolean();
        AtomicBoolean tahanDetail = new AtomicBoolean();
        MenuRepositoryMemori repository = new MenuRepositoryMemori() {
            @Override
            public MenuItem cariKode(String kode) {
                if (SwingUtilities.isEventDispatchThread()) {
                    dipanggilDiEdt.set(true);
                }
                if (tahanDetail.get() && "M001".equals(kode)) {
                    firstStarted.countDown();
                    tungguTanpaMembatalkan(releaseFirst);
                } else if (tahanDetail.get() && "D001".equals(kode)) {
                    secondStarted.countDown();
                    tungguTanpaMembatalkan(releaseSecond);
                }
                return super.cariKode(kode);
            }
        };
        repository.simpan(new MenuItem(1, "M001", "Nasi Goreng", makanan,
                new BigDecimal("25000"), 15, true));
        repository.simpan(new MenuItem(2, "D001", "Es Teh", minuman,
                new BigDecimal("8000"), 5, true));
        tahanDetail.set(true);
        PanelMenu panel = buatPanel(repository, kategoriRepo);

        try {
            pilihKode(panel, "M001");
            assertTrue(firstStarted.await(5, TimeUnit.SECONDS));
            SwingUtilities.invokeAndWait(() -> {
                assertFalse(findByName(panel, "txtNama", StyledTextField.class).isEnabled());
                assertTrue(panel.getTabelMenu().isEnabled());
                assertFalse(findByName(panel, "btnSimpan", ActionButton.class).isEnabled());
            });
            pilihKode(panel, "D001");
            assertTrue(secondStarted.await(5, TimeUnit.SECONDS));
            releaseSecond.countDown();
            tungguKondisi(
                    () -> "D001".equals(findByName(panel, "txtKode", StyledTextField.class).getText()),
                    "Detail baris terbaru tidak tampil.");
            releaseFirst.countDown();
            Thread.sleep(100);
            SwingUtilities.invokeAndWait(
                    () -> assertEquals("D001", findByName(panel, "txtKode", StyledTextField.class).getText()));
            assertFalse(dipanggilDiEdt.get());
        } finally {
            releaseFirst.countDown();
            releaseSecond.countDown();
        }
    }

    @Test
    void gagalMuatDetailMenuTerhapusMenampilkanErrorTanpaMengaktifkanEdit() throws Exception {
        AtomicBoolean gagalDetail = new AtomicBoolean();
        AtomicBoolean detailDipanggilDiEdt = new AtomicBoolean();
        MenuRepositoryMemori repository = new MenuRepositoryMemori() {
            @Override
            public MenuItem cariKode(String kode) {
                if (SwingUtilities.isEventDispatchThread()) {
                    detailDipanggilDiEdt.set(true);
                }
                if (gagalDetail.get()) {
                    throw new IllegalStateException("Koneksi detail terputus");
                }
                return super.cariKode(kode);
            }
        };
        repository.simpan(new MenuItem(1, "M001", "Nasi Goreng", makanan,
                new BigDecimal("25000"), 15, true));
        repository.simpan(new MenuItem(2, "D001", "Es Teh", minuman,
                new BigDecimal("8000"), 5, true));
        PanelMenu panel = buatPanel(repository, kategoriRepo);

        repository.hapus("M001");
        pilihKode(panel, "M001");
        tungguKondisi(
                () -> findByName(panel, "formBanner", AlertBanner.class).isVisible()
                        && !findByName(panel, "btnSimpan", ActionButton.class).isEnabled(),
                "Menu terhapus tidak menampilkan error detail.");

        gagalDetail.set(true);
        pilihKode(panel, "D001");
        tungguKondisi(
                () -> findByName(panel, "formBanner", AlertBanner.class).isVisible()
                        && findByName(panel, "formBanner", AlertBanner.class).getType() == AlertBanner.Type.ERROR,
                "Kegagalan repository detail tidak ditampilkan.");
        assertFalse(detailDipanggilDiEdt.get());
    }

    @Test
    void refreshKategoriDanMenuSetelahDialogDitutupBerjalanDiLuarEdt() throws Exception {
        TrackingKategoriRepository categories = new TrackingKategoriRepository();
        KategoriMenu kategoriMakanan = categories.simpan("Makanan");

        TrackingMenuRepository menus = new TrackingMenuRepository();
        menus.simpan(menu(1, "M001", "Nasi Goreng", kategoriMakanan));

        PanelMenu panel = buatPanel(menus, categories);

        // Pilih menu dan tunggu detail awal selesai dimuat.
        pilihKode(panel, "M001");

        tungguKondisi(
                () -> findByName(panel, "btnSimpan", ActionButton.class).isEnabled(),
                "Detail menu awal tidak selesai dimuat.");

        int detailReadsBeforeDialog = menus.detailReadCount.get();
        int categoryReadsBeforeDialog = categories.readCount.get();
        int menuReadsBeforeDialog = menus.searchCount.get();

        // Simulasikan perubahan data ketika dialog kategori dibuka.
        menus.perbarui(menu(
                1,
                "M001",
                "Nasi Goreng Terbaru",
                kategoriMakanan));

        SwingUtilities.invokeAndWait(() -> {
            siapkanPenutupanDialogKategori();
            findByName(panel, "btnKelolaKategori", ActionButton.class).doClick();
        });

        tungguPemuatanAwal(panel);

        // Pastikan kategori dan menu dimuat ulang.
        assertTrue(categories.readCount.get() >= categoryReadsBeforeDialog + 2);
        assertTrue(menus.searchCount.get() > menuReadsBeforeDialog);

        // Pastikan detail menu terpilih juga dimuat ulang.
        tungguKondisi(
                () -> menus.detailReadCount.get() > detailReadsBeforeDialog
                        && "Nasi Goreng Terbaru".equals(
                                findByName(panel, "txtNama", StyledTextField.class).getText())
                        && findByName(panel, "btnSimpan", ActionButton.class).isEnabled(),
                "Detail menu terpilih tidak dimuat ulang setelah dialog kategori ditutup.");

        assertFalse(categories.dipanggilDiEdt.get());
        assertFalse(menus.dipanggilDiEdt.get());
    }

    @Test
    void loadingMutasiMenonaktifkanKontrolDanMencegahTambahGanda() throws Exception {
        CountDownLatch saveStarted = new CountDownLatch(1);
        CountDownLatch releaseSave = new CountDownLatch(1);
        AtomicInteger savesForNewCode = new AtomicInteger();
        MenuRepositoryMemori repository = new MenuRepositoryMemori() {
            @Override
            public void simpan(MenuItem menu) {
                if ("D002".equals(menu.getKodeMenu())) {
                    savesForNewCode.incrementAndGet();
                    saveStarted.countDown();
                    tungguLatch(releaseSave);
                }
                super.simpan(menu);
            }
        };
        repository.simpan(menu(1, "M001", "Nasi Goreng", makanan));
        PanelMenu panel = buatPanel(repository, kategoriRepo);

        try {
            SwingUtilities.invokeAndWait(() -> {
                findByName(panel, "txtKode", StyledTextField.class).setText("D002");
                findByName(panel, "txtNama", StyledTextField.class).setText("Es Jeruk");
                findByName(panel, "txtHarga", StyledTextField.class).setText("10000");
                findByName(panel, "txtStok", StyledTextField.class).setText("4");
                findByName(panel, "btnTambah", ActionButton.class).doClick();
            });
            assertTrue(saveStarted.await(5, TimeUnit.SECONDS));
            SwingUtilities.invokeAndWait(() -> {
                assertEquals(ContentStatePanel.State.LOADING,
                        findByName(panel, "statePanel", ContentStatePanel.class).getState());
                assertFalse(findByName(panel, "btnTambah", ActionButton.class).isEnabled());
                assertFalse(findByName(panel, "btnReset", ActionButton.class).isEnabled());
                assertFalse(findByName(panel, "txtKode", StyledTextField.class).isEnabled());
                findByName(panel, "btnTambah", ActionButton.class).doClick();
            });
            assertEquals(1, savesForNewCode.get());
            releaseSave.countDown();
            tungguKondisi(
                    () -> panel.getTabelMenu().getRowCount() == 2
                            && findByName(panel, "btnTambah", ActionButton.class).isEnabled(),
                    "Kontrol tidak pulih setelah penambahan menu.");
            assertEquals(1, savesForNewCode.get());
        } finally {
            releaseSave.countDown();
        }
    }

    @Test
    void gagalMutasiMenuMenampilkanFeedbackDanMemulihkanKontrol() throws Exception {
        AtomicBoolean gagalSimpan = new AtomicBoolean();
        MenuRepositoryMemori repository = new MenuRepositoryMemori() {
            @Override
            public void simpan(MenuItem menu) {
                if (gagalSimpan.get()) {
                    throw new IllegalStateException("Penyimpanan tidak tersedia");
                }
                super.simpan(menu);
            }
        };
        repository.simpan(menu(1, "M001", "Nasi Goreng", makanan));
        gagalSimpan.set(true);
        PanelMenu panel = buatPanel(repository, kategoriRepo);

        SwingUtilities.invokeAndWait(() -> {
            findByName(panel, "txtKode", StyledTextField.class).setText("D002");
            findByName(panel, "txtNama", StyledTextField.class).setText("Es Jeruk");
            findByName(panel, "txtHarga", StyledTextField.class).setText("10000");
            findByName(panel, "txtStok", StyledTextField.class).setText("4");
            findByName(panel, "btnTambah", ActionButton.class).doClick();
        });
        tungguKondisi(
                () -> findByName(panel, "formBanner", AlertBanner.class).isVisible()
                        && findByName(panel, "btnTambah", ActionButton.class).isEnabled(),
                "Kegagalan mutasi tidak menampilkan feedback atau memulihkan kontrol.");
        SwingUtilities.invokeAndWait(() -> assertEquals(
                AlertBanner.Type.ERROR,
                findByName(panel, "formBanner", AlertBanner.class).getType()));
    }

    @Test
    void pemuatanAwalRepositoryBerjalanDiLuarEdt() throws Exception {
        AtomicBoolean menuDipanggilDiEdt = new AtomicBoolean();
        MenuRepository repo = new MenuRepositoryMemori() {
            @Override
            public List<MenuItem> cari(String kataKunci) {
                if (SwingUtilities.isEventDispatchThread()) {
                    menuDipanggilDiEdt.set(true);
                }
                return super.cari(kataKunci);
            }
        };
        AtomicBoolean kategoriDipanggilDiEdt = new AtomicBoolean();
        KategoriRepository kategoriRepository = new KategoriRepositoryMemori() {
            @Override
            public List<KategoriMenu> semuaKategori() {
                if (SwingUtilities.isEventDispatchThread()) {
                    kategoriDipanggilDiEdt.set(true);
                }
                return super.semuaKategori();
            }
        };
        AtomicReference<PanelMenu> ref = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> ref.set(new PanelMenu(repo, kategoriRepository)));

        tungguPemuatanAwal(ref.get());
        assertFalse(menuDipanggilDiEdt.get());
        assertFalse(kategoriDipanggilDiEdt.get());
    }

    private static void tungguPemuatanAwal(PanelMenu panel) throws Exception {
        long batasWaktu = System.nanoTime() + java.util.concurrent.TimeUnit.SECONDS.toNanos(5);
        while (System.nanoTime() < batasWaktu) {
            AtomicReference<Boolean> selesai = new AtomicReference<>(false);
            SwingUtilities.invokeAndWait(() -> selesai.set(panel.isInitialLoadComplete()));
            if (selesai.get()) {
                return;
            }
            Thread.sleep(10);
        }
        fail("Pemuatan awal menu tidak selesai sebelum batas waktu.");
    }

    private PanelMenu buatPanel(MenuRepository repo, KategoriRepository kategoriRepository) throws Exception {
        AtomicReference<PanelMenu> ref = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> ref.set(new PanelMenu(repo, kategoriRepository)));
        PanelMenu panel = ref.get();
        tungguPemuatanAwal(panel);
        return panel;
    }

    private static void tungguKondisi(BooleanSupplier kondisi, String pesanGagal) throws Exception {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        while (System.nanoTime() < deadline) {
            AtomicBoolean terpenuhi = new AtomicBoolean();
            SwingUtilities.invokeAndWait(() -> terpenuhi.set(kondisi.getAsBoolean()));
            if (terpenuhi.get()) {
                return;
            }
            Thread.sleep(10);
        }
        fail(pesanGagal);
    }

    private static boolean rowContains(PanelMenu panel, String nama) {
        for (int row = 0; row < panel.getTabelMenu().getRowCount(); row++) {
            if (nama.equals(panel.getTabelMenu().getValueAt(row, 1))) {
                return true;
            }
        }
        return false;
    }

    private static boolean tableContainsCode(PanelMenu panel, String kode) {
        for (int row = 0; row < panel.getTabelMenu().getRowCount(); row++) {
            if (kode.equals(panel.getTabelMenu().getValueAt(row, 0))) {
                return true;
            }
        }
        return false;
    }

    private static int findViewRow(StyledTable table, String kode) {
        for (int row = 0; row < table.getRowCount(); row++) {
            if (kode.equals(table.getValueAt(row, 0))) {
                return row;
            }
        }
        return -1;
    }

    private static void pilihKode(PanelMenu panel, String kode) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            int row = findViewRow(panel.getTabelMenu(), kode);
            assertTrue(row >= 0, "Kode menu tidak ditemukan di tabel: " + kode);
            panel.getTabelMenu().setRowSelectionInterval(row, row);
        });
    }

    private static MenuItem menu(int id, String kode, String nama, KategoriMenu kategori) {
        return new MenuItem(
                id,
                kode,
                nama,
                kategori,
                new BigDecimal("10000"),
                5,
                true);
    }

    private static void siapkanKonfirmasiHapusMenu() {
        Timer timer = new Timer(40, event -> {
            for (Window window : Window.getWindows()) {
                if (window instanceof JDialog
                        && window.isVisible()
                        && ((JDialog) window).getTitle().startsWith("Hapus ")) {
                    ActionButton tombolHapus = findButtonByText(window, "Hapus menu");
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

    private static void siapkanPenutupanDialogKategori() {
        Timer timer = new Timer(40, event -> {
            for (Window window : Window.getWindows()) {
                if (window instanceof DialogKategori && window.isVisible()) {
                    ActionButton tombolTutup = findByName(
                            (DialogKategori) window,
                            "btnTutup",
                            ActionButton.class);
                    if (tombolTutup.isEnabled()) {
                        tombolTutup.doClick();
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
            if (component instanceof JButton && text.equals(((JButton) component).getText())) {
                if (component instanceof ActionButton) {
                    return (ActionButton) component;
                }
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

    private static void tungguTanpaMembatalkan(CountDownLatch latch) {
        boolean interrupted = false;
        while (true) {
            try {
                if (!latch.await(5, TimeUnit.SECONDS)) {
                    throw new IllegalStateException("Waktu tunggu test habis.");
                }
                break;
            } catch (InterruptedException exception) {
                interrupted = true;
            }
        }
        if (interrupted) {
            Thread.currentThread().interrupt();
        }
    }

    private static final class TrackingKategoriRepository extends KategoriRepositoryMemori {
        private final AtomicBoolean dipanggilDiEdt = new AtomicBoolean();
        private final AtomicInteger readCount = new AtomicInteger();

        @Override
        public List<KategoriMenu> semuaKategori() {
            catatThread();
            readCount.incrementAndGet();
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
    }

    private static final class TrackingMenuRepository extends MenuRepositoryMemori {
        private final AtomicBoolean dipanggilDiEdt = new AtomicBoolean();
        private final AtomicInteger searchCount = new AtomicInteger();
        private final AtomicInteger insertCount = new AtomicInteger();
        private final AtomicInteger detailReadCount = new AtomicInteger();
        private final AtomicInteger updateCount = new AtomicInteger();
        private final AtomicInteger deleteCount = new AtomicInteger();

        @Override
        public List<MenuItem> semuaMenu() {
            catatThread();
            return super.semuaMenu();
        }

        @Override
        public MenuItem cariKode(String kode) {
            catatThread();
            detailReadCount.incrementAndGet();
            return super.cariKode(kode);
        }

        @Override
        public List<MenuItem> cari(String kataKunci) {
            catatThread();
            searchCount.incrementAndGet();
            return super.cari(kataKunci);
        }

        @Override
        public void simpan(MenuItem menu) {
            catatThread();
            insertCount.incrementAndGet();
            super.simpan(menu);
        }

        @Override
        public void perbarui(MenuItem menu) {
            catatThread();
            updateCount.incrementAndGet();
            super.perbarui(menu);
        }

        @Override
        public boolean digunakanDalamPesanan(int idMenu) {
            catatThread();
            return super.digunakanDalamPesanan(idMenu);
        }

        @Override
        public void hapus(String kode) {
            catatThread();
            deleteCount.incrementAndGet();
            super.hapus(kode);
        }

        private void catatThread() {
            if (SwingUtilities.isEventDispatchThread()) {
                dipanggilDiEdt.set(true);
            }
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

    private static void layoutAnak(Container container) {
        container.doLayout();
        for (Component child : container.getComponents()) {
            if (child instanceof Container) {
                layoutAnak((Container) child);
            }
        }
    }
}
