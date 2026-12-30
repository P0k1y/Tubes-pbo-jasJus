package id.pbo.resjus.gui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.awt.Component;
import java.awt.Container;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.List;
import id.pbo.resjus.repository.MenuRepository;

import javax.swing.SwingUtilities;

import org.junit.jupiter.api.Test;

import id.pbo.resjus.gui.component.ActionButton;
import id.pbo.resjus.model.Kasir;
import id.pbo.resjus.model.KategoriMenu;
import id.pbo.resjus.model.MenuItem;
import id.pbo.resjus.model.MetodePembayaran;
import id.pbo.resjus.model.Pesanan;
import id.pbo.resjus.model.TipePesanan;
import id.pbo.resjus.repository.MenuRepositoryMemori;
import id.pbo.resjus.repository.PembayaranRepository;
import id.pbo.resjus.repository.PembayaranRepositoryMemori;
import id.pbo.resjus.service.PembayaranService;
import id.pbo.resjus.service.StrukFormatter;

class PanelKasirTest {

    private static class Fixture {
        final MenuRepositoryMemori menuRepo = new MenuRepositoryMemori();
        final PembayaranRepositoryMemori bayarRepo = new PembayaranRepositoryMemori();
        final PembayaranService bayarService = new PembayaranService(bayarRepo);
        final MenuItem jus;
        final PanelKasir panel;
        final AtomicReference<StrukFormatter.Data> strukTerakhir = new AtomicReference<>();
        final AtomicInteger suksesCallback = new AtomicInteger();

        Fixture() throws Exception {
            KategoriMenu kategori = new KategoriMenu(1, "Minuman");
            jus = new MenuItem(1, "J001", "Jus Jeruk", kategori,
                    new BigDecimal("10000"), 5, true);
            menuRepo.simpan(jus);

            AtomicReference<PanelKasir> ref = new AtomicReference<>();
            SwingUtilities.invokeAndWait(() -> {
                PanelKasir p = new PanelKasir(
                        menuRepo,
                        bayarService,
                        new Kasir(2, "Budi", "kasir", "hash", true));
                p.setStrukHandler(strukTerakhir::set);
                p.setOnPembayaranBerhasil(suksesCallback::incrementAndGet);
                ref.set(p);
            });
            panel = ref.get();
        }

        void tungguDanFlushEdt() throws Exception {
            panel.tungguWorkerSelesai();
            SwingUtilities.invokeAndWait(() -> {
                // Pastikan callback SwingWorker.done() selesai dijalankan di EDT.
            });
        }

        void tambahItem(MenuItem menu, int jumlah, String catatan) throws Exception {
            SwingUtilities.invokeAndWait(() -> panel.tambahItemLangsung(menu, jumlah, catatan));
            tungguDanFlushEdt();
        }

        void cariKatalog(String kataKunci) throws Exception {
            SwingUtilities.invokeAndWait(() -> panel.getTxtCariKatalog().setText(kataKunci));
            TimeUnit.MILLISECONDS.sleep(350);
            tungguDanFlushEdt();
        }
    }

    @Test
    void katalogMemuatMenuDariRepositoryDanMenampilkanDetailUtama() throws Exception {
        Fixture f = new Fixture();
        f.tungguDanFlushEdt();

        SwingUtilities.invokeAndWait(() -> {
            assertEquals(1, f.panel.getTabelKatalog().getRowCount());
            assertEquals("J001", f.panel.getTabelKatalog().getValueAt(0, 0));
            assertEquals("Jus Jeruk", f.panel.getTabelKatalog().getValueAt(0, 1));
            assertTrue(f.panel.getTabelKatalog().getValueAt(0, 2).toString().contains("10.000"));
            assertEquals(5, f.panel.getTabelKatalog().getValueAt(0, 3));
            assertEquals("Tersedia", f.panel.getTabelKatalog().getValueAt(0, 4));
            assertTrue(f.panel.isKatalogDimuat());
        });
    }

    @Test
    void pencarianKatalogMendukungNamaDanKode() throws Exception {
        Fixture f = new Fixture();
        f.tungguDanFlushEdt();

        f.cariKatalog("jeruk");
        SwingUtilities.invokeAndWait(() -> {
            assertEquals(1, f.panel.getTabelKatalog().getRowCount());
            assertEquals("J001", f.panel.getTabelKatalog().getValueAt(0, 0));
        });

        f.cariKatalog("J001");
        SwingUtilities.invokeAndWait(() -> {
            assertEquals(1, f.panel.getTabelKatalog().getRowCount());
            assertEquals("Jus Jeruk", f.panel.getTabelKatalog().getValueAt(0, 1));
        });

        f.cariKatalog("menu-tidak-ada");
        SwingUtilities.invokeAndWait(() -> {
            assertEquals(0, f.panel.getTabelKatalog().getRowCount());
            assertEquals(
                    id.pbo.resjus.gui.component.ContentStatePanel.State.EMPTY,
                    f.panel.getStateKatalog().getState());
            assertEquals("Menu tidak ditemukan", f.panel.getStateKatalog().getTitleText());
        });
    }

    @Test
    void gagalMuatKatalogDapatDicobaLagiTanpaFallbackData() throws Exception {
        MenuRepositoryMemori data = new MenuRepositoryMemori();
        MenuItem jus = buatMenu(1, "J001", "Jus Jeruk", 5, true);
        data.simpan(jus);
        AtomicInteger percobaan = new AtomicInteger();
        MenuRepository repoGagalSekali = new MenuRepository() {
            @Override
            public List<MenuItem> semuaMenu() {
                if (percobaan.getAndIncrement() == 0) {
                    throw new IllegalStateException("database tidak tersedia");
                }
                return data.semuaMenu();
            }

            @Override
            public MenuItem cariKode(String kode) {
                return data.cariKode(kode);
            }

            @Override
            public List<MenuItem> cari(String kataKunci) {
                return data.cari(kataKunci);
            }

            @Override
            public void simpan(MenuItem menu) {
                data.simpan(menu);
            }

            @Override
            public void perbarui(MenuItem menu) {
                data.perbarui(menu);
            }

            @Override
            public boolean digunakanDalamPesanan(int idMenu) {
                return data.digunakanDalamPesanan(idMenu);
            }

            @Override
            public void hapus(String kode) {
                data.hapus(kode);
            }
        };
        PanelKasir panel = buatPanel(repoGagalSekali);
        panel.tungguWorkerSelesai();
        SwingUtilities.invokeAndWait(() -> {
            assertEquals(
                    id.pbo.resjus.gui.component.ContentStatePanel.State.ERROR,
                    panel.getStateKatalog().getState());
            assertEquals(0, panel.getTabelKatalog().getRowCount());
        });

        SwingUtilities.invokeAndWait(() -> {
            ActionButton tombolCobaLagi = cariTombolCobaLagi(panel.getStateKatalog());
            assertNotNull(tombolCobaLagi);
            tombolCobaLagi.doClick();
        });
        panel.tungguWorkerSelesai();
        SwingUtilities.invokeAndWait(() -> {
            assertEquals(1, panel.getTabelKatalog().getRowCount());
            assertEquals("J001", panel.getTabelKatalog().getValueAt(0, 0));
            assertTrue(panel.isKatalogDimuat());
        });
    }

    @Test
    void menuHabisAtauTidakTersediaTidakDapatDitambahkanDariKatalog() throws Exception {
        MenuRepositoryMemori data = new MenuRepositoryMemori();
        MenuItem habis = buatMenu(1, "J001", "Jus Habis", 0, true);
        MenuItem nonaktif = buatMenu(2, "J002", "Jus Nonaktif", 4, false);
        data.simpan(habis);
        data.simpan(nonaktif);
        PanelKasir panel = buatPanel(data);
        panel.tungguWorkerSelesai();

        SwingUtilities.invokeAndWait(() -> {
            assertEquals("Habis", panel.getTabelKatalog().getValueAt(0, 4));
            assertEquals("Tidak tersedia", panel.getTabelKatalog().getValueAt(1, 4));
            panel.getTabelKatalog().setRowSelectionInterval(0, 0);
            assertFalse(panel.getBtnTambah().isEnabled());
            panel.onTambahItem();
            assertTrue(panel.getKeranjangItems().isEmpty());
            panel.getTabelKatalog().setRowSelectionInterval(1, 1);
            assertFalse(panel.getBtnTambah().isEnabled());
            panel.onTambahItem();
            assertTrue(panel.getKeranjangItems().isEmpty());
        });
    }

    @Test
    void menuTerpilihMasukKeranjangDenganJumlahCatatanDanTotalYangBenar() throws Exception {
        Fixture f = new Fixture();
        f.tungguDanFlushEdt();

        SwingUtilities.invokeAndWait(() -> {
            f.panel.getTabelKatalog().setRowSelectionInterval(0, 0);
            assertTrue(f.panel.getLblMenuTerpilih().getText().contains("Jus Jeruk"));
            f.panel.getSpnJumlah().setValue(2);
            f.panel.getTxtCatatanItem().setText("tanpa gula");
            f.panel.getBtnTambah().doClick();
        });
        f.tungguDanFlushEdt();

        SwingUtilities.invokeAndWait(() -> {
            assertEquals(1, f.panel.getKeranjangItems().size());
            assertEquals(2, f.panel.getKeranjangItems().get(0).getJumlah());
            assertEquals("tanpa gula", f.panel.getKeranjangItems().get(0).getCatatan());
            assertEquals(0, f.panel.hitungSubtotalKeranjang().compareTo(new BigDecimal("20000")));
        });
    }

    @Test
    void hasilPencarianLamaTidakMenimpaHasilTerbaru() throws Exception {
        MenuRepositoryMemori data = new MenuRepositoryMemori();
        data.simpan(buatMenu(1, "J001", "Jus Jeruk", 5, true));
        data.simpan(buatMenu(2, "J002", "Es Teh", 5, true));
        CountDownLatch pencarianLamaDimulai = new CountDownLatch(1);
        CountDownLatch lanjutkanPencarianLama = new CountDownLatch(1);
        CountDownLatch pencarianLamaSelesai = new CountDownLatch(1);
        MenuRepository repoTertahan = new MenuRepository() {
            @Override
            public List<MenuItem> semuaMenu() {
                return data.semuaMenu();
            }

            @Override
            public MenuItem cariKode(String kode) {
                return data.cariKode(kode);
            }

            @Override
            public List<MenuItem> cari(String kataKunci) {
                if ("lama".equalsIgnoreCase(kataKunci)) {
                    pencarianLamaDimulai.countDown();
                    try {
                        if (!lanjutkanPencarianLama.await(5, TimeUnit.SECONDS)) {
                            throw new IllegalStateException("Timeout menunggu pencarian lama.");
                        }
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        throw new IllegalStateException("Pencarian lama terinterupsi.", e);
                    } finally {
                        pencarianLamaSelesai.countDown();
                    }
                }
                return data.cari(kataKunci);
            }

            @Override
            public void simpan(MenuItem menu) {
                data.simpan(menu);
            }

            @Override
            public void perbarui(MenuItem menu) {
                data.perbarui(menu);
            }

            @Override
            public boolean digunakanDalamPesanan(int idMenu) {
                return data.digunakanDalamPesanan(idMenu);
            }

            @Override
            public void hapus(String kode) {
                data.hapus(kode);
            }
        };
        PanelKasir panel = buatPanel(repoTertahan);
        panel.tungguWorkerSelesai();

        SwingUtilities.invokeAndWait(() -> panel.getTxtCariKatalog().setText("lama"));
        assertTrue(pencarianLamaDimulai.await(5, TimeUnit.SECONDS));
        SwingUtilities.invokeAndWait(() -> panel.getTxtCariKatalog().setText("J002"));
        TimeUnit.MILLISECONDS.sleep(350);
        panel.tungguWorkerSelesai();
        SwingUtilities.invokeAndWait(() -> {
            assertEquals(1, panel.getTabelKatalog().getRowCount());
            assertEquals("J002", panel.getTabelKatalog().getValueAt(0, 0));
        });

        lanjutkanPencarianLama.countDown();
        assertTrue(pencarianLamaSelesai.await(5, TimeUnit.SECONDS));
        SwingUtilities.invokeAndWait(() -> {
        });
        SwingUtilities.invokeAndWait(() -> {
            assertEquals(1, panel.getTabelKatalog().getRowCount());
            assertEquals("J002", panel.getTabelKatalog().getValueAt(0, 0));
        });
    }

    @Test
    void inputKodeManualTetapMenambahkanMenuKeKeranjang() throws Exception {
        Fixture f = new Fixture();
        f.tungguDanFlushEdt();

        SwingUtilities.invokeAndWait(() -> {
            f.panel.getTxtKode().setText("J001");
            f.panel.getSpnJumlah().setValue(1);
            f.panel.getBtnTambah().doClick();
        });
        f.tungguDanFlushEdt();

        assertEquals(1, f.panel.getKeranjangItems().size());
        assertEquals("J001", f.panel.getKeranjangItems().get(0).getMenu().getKodeMenu());
    }

    private static MenuItem buatMenu(
            int id, String kode, String nama, int stok, boolean tersedia) {
        return new MenuItem(
                id,
                kode,
                nama,
                new KategoriMenu(1, "Minuman"),
                new BigDecimal("10000"),
                stok,
                tersedia);
    }

    private static PanelKasir buatPanel(MenuRepository menuRepository) throws Exception {
        AtomicReference<PanelKasir> ref = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> {
            PanelKasir panel = new PanelKasir(
                    menuRepository,
                    new PembayaranService(new PembayaranRepositoryMemori()),
                    new Kasir(2, "Budi", "kasir", "hash", true));
            panel.setStrukHandler(data -> {
            });
            ref.set(panel);
        });
        return ref.get();
    }

    private static ActionButton cariTombolCobaLagi(Component komponen) {
        if (komponen instanceof ActionButton) {
            ActionButton tombol = (ActionButton) komponen;
            if ("Coba lagi".equalsIgnoreCase(tombol.getText())) {
                return tombol;
            }
        }
        if (komponen instanceof Container) {
            for (Component anak : ((Container) komponen).getComponents()) {
                ActionButton hasil = cariTombolCobaLagi(anak);
                if (hasil != null) {
                    return hasil;
                }
            }
        }
        return null;
    }

    @Test
    void tambahHapusDanBatalKeranjangTidakMenyimpanKeRepository() throws Exception {
        Fixture f = new Fixture();

        f.tambahItem(f.jus, 2, "less sugar");
        SwingUtilities.invokeAndWait(() -> {
            assertEquals(1, f.panel.getKeranjangItems().size());
            assertEquals(0, f.panel.hitungSubtotalKeranjang().compareTo(new BigDecimal("20000")));

            f.panel.getTabelKeranjang().setRowSelectionInterval(0, 0);
            f.panel.onHapusItem();
            assertTrue(f.panel.getKeranjangItems().isEmpty());
        });

        f.tambahItem(f.jus, 1, null);
        SwingUtilities.invokeAndWait(() -> {
            f.panel.onBatal();
            assertTrue(f.panel.getKeranjangItems().isEmpty());
        });

        assertEquals(0, f.bayarRepo.semuaPembayaran().size());
        assertEquals(5, f.jus.getStok());
    }

    @Test
    void pembayaranTunaiBerhasilMenampilkanStrukDanMengosongkanKeranjang() throws Exception {
        Fixture f = new Fixture();

        f.tambahItem(f.jus, 2, null);
        SwingUtilities.invokeAndWait(() -> {
            f.panel.getTxtDiskon().setText("10");
            f.panel.getTxtUang().setText("25000");
            f.panel.onBayar();
        });
        f.tungguDanFlushEdt();

        assertEquals(1, f.bayarRepo.semuaPembayaran().size());
        assertEquals(1, f.suksesCallback.get());
        assertEquals(3, f.jus.getStok());
        assertTrue(f.panel.getKeranjangItems().isEmpty());
        assertNotNull(f.strukTerakhir.get());
        assertEquals("1", f.strukTerakhir.get().getNomorAntrean());
        assertEquals(0, f.strukTerakhir.get().getKembalian().compareTo(new BigDecimal("7000")));
        assertEquals(0, f.strukTerakhir.get().getPajak().compareTo(BigDecimal.ZERO));
        assertEquals(0, f.strukTerakhir.get().getServiceCharge().compareTo(BigDecimal.ZERO));
    }

    @Test
    void nonTunaiDitolakKasirMempertahankanKeranjangDanTidakMenyimpan() throws Exception {
        Fixture f = new Fixture();

        f.tambahItem(f.jus, 2, null);
        SwingUtilities.invokeAndWait(() -> {
            f.panel.setKonfirmasiNonTunaiHandler((metode, total) -> false);
            f.panel.getRbNonTunai().setSelected(true);
            f.panel.getCmbJenisNonTunai().setSelectedItem(MetodePembayaran.QRIS);
            f.panel.onBayar();
        });

        assertEquals(1, f.panel.getKeranjangItems().size());
        assertEquals(0, f.bayarRepo.semuaPembayaran().size());
        assertEquals(5, f.jus.getStok());
    }

    @Test
    void nonTunaiDikonfirmasiKasirMenyimpanTransaksiDanTakeawayBerjalan() throws Exception {
        Fixture f = new Fixture();

        f.tambahItem(f.jus, 1, null);
        SwingUtilities.invokeAndWait(() -> {
            f.panel.setKonfirmasiNonTunaiHandler((metode, total) -> true);
            f.panel.getCmbTipe().setSelectedItem(TipePesanan.TAKEAWAY);
            f.panel.getRbNonTunai().setSelected(true);
            f.panel.getCmbJenisNonTunai().setSelectedItem(MetodePembayaran.TRANSFER);
            f.panel.onBayar();
        });
        f.tungguDanFlushEdt();

        assertEquals(1, f.bayarRepo.semuaPembayaran().size());
        assertEquals("TRANSFER", f.bayarRepo.semuaPembayaran().get(0).getNamaMetode());
        assertEquals(0, f.bayarRepo.semuaPembayaran().get(0).getPajak().compareTo(BigDecimal.ZERO));
        assertEquals(0, f.bayarRepo.semuaPembayaran().get(0).getServiceCharge().compareTo(BigDecimal.ZERO));
        assertTrue(f.panel.getKeranjangItems().isEmpty());
    }

    @Test
    void inputHurufPadaUangTidakMenutupAplikasiDanMenjagaKeranjang() throws Exception {
        Fixture f = new Fixture();

        f.tambahItem(f.jus, 1, null);
        SwingUtilities.invokeAndWait(() -> {
            f.panel.getTxtUang().setText("abc");
            f.panel.onBayar();
        });

        assertEquals(1, f.panel.getKeranjangItems().size());
        assertEquals(0, f.bayarRepo.semuaPembayaran().size());
    }

    @Test
    void kirimKePembayaranMeneruskanPesananDenganIdentitasKasirLogin() throws Exception {
        Fixture f = new Fixture();
        AtomicReference<Pesanan> diteruskan = new AtomicReference<>();

        f.tambahItem(f.jus, 2, "tanpa es");
        SwingUtilities.invokeAndWait(() -> {
            f.panel.setOnLanjutPembayaran(diteruskan::set);
            f.panel.onKirimKePembayaran();
        });

        assertNotNull(diteruskan.get());
        assertEquals(2, diteruskan.get().getKasir().getIdPengguna());
        assertEquals(1, diteruskan.get().getDetail().size());
        assertEquals(2, diteruskan.get().getDetail().get(0).getJumlah());
        assertEquals(0, f.bayarRepo.semuaPembayaran().size());

        // Pastikan DetailPesanan merupakan snapshot independen dari objek keranjang.
        assertNotSame(f.panel.getKeranjangItems().get(0), diteruskan.get().getDetail().get(0));
        SwingUtilities.invokeAndWait(() -> {
            f.panel.getKeranjangItems().get(0).ubahJumlah(4);
            f.panel.getKeranjangItems().get(0).setCatatan("ubah setelah kirim");
        });
        assertEquals(2, diteruskan.get().getDetail().get(0).getJumlah());
        assertEquals("tanpa es", diteruskan.get().getDetail().get(0).getCatatan());
    }

    @Test
    void pembayaranDitolakSaatPencarianMenuMasihBerlangsung() throws Exception {
        MenuRepositoryMemori dataMenu = new MenuRepositoryMemori();

        KategoriMenu kategori = new KategoriMenu(1, "Minuman");

        MenuItem jus = new MenuItem(1, "J001", "Jus Jeruk", kategori,
                new BigDecimal("10000"), 5, true);

        MenuItem teh = new MenuItem(2, "J002", "Es Teh", kategori,
                new BigDecimal("5000"), 5, true);

        dataMenu.simpan(jus);
        dataMenu.simpan(teh);

        CountDownLatch mulaiPencarian = new CountDownLatch(1);
        CountDownLatch lanjutPencarian = new CountDownLatch(1);

        MenuRepository menuRepoTertahan = new MenuRepository() {
            @Override
            public List<MenuItem> semuaMenu() {
                return dataMenu.semuaMenu();
            }

            @Override
            public MenuItem cariKode(String kode) {
                if ("J002".equalsIgnoreCase(kode)) {
                    mulaiPencarian.countDown();

                    try {
                        if (!lanjutPencarian.await(5, TimeUnit.SECONDS)) {
                            throw new IllegalStateException(
                                    "Timeout menunggu pencarian menu.");
                        }
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        throw new IllegalStateException(
                                "Pencarian menu terinterupsi.", e);
                    }
                }

                return dataMenu.cariKode(kode);
            }

            @Override
            public List<MenuItem> cari(String kataKunci) {
                return dataMenu.cari(kataKunci);
            }

            @Override
            public void simpan(MenuItem menu) {
                dataMenu.simpan(menu);
            }

            @Override
            public void perbarui(MenuItem menu) {
                dataMenu.perbarui(menu);
            }

            @Override
            public boolean digunakanDalamPesanan(int idMenu) {
                return dataMenu.digunakanDalamPesanan(idMenu);
            }

            @Override
            public void hapus(String kode) {
                dataMenu.hapus(kode);
            }
        };

        PembayaranRepositoryMemori pembayaranRepo = new PembayaranRepositoryMemori();

        AtomicReference<PanelKasir> panelRef = new AtomicReference<>();
        AtomicReference<Pesanan> pesananDiteruskan = new AtomicReference<>();

        SwingUtilities.invokeAndWait(() -> {
            PanelKasir panel = new PanelKasir(
                    menuRepoTertahan,
                    new PembayaranService(pembayaranRepo),
                    new Kasir(2, "Budi", "kasir", "hash", true));

            panel.setStrukHandler(data -> {
            });
            panel.setOnLanjutPembayaran(pesananDiteruskan::set);

            panelRef.set(panel);
        });

        PanelKasir panel = panelRef.get();

        // Masukkan item pertama ke keranjang.
        SwingUtilities.invokeAndWait(() -> panel.tambahItemLangsung(jus, 1, null));

        panel.tungguWorkerSelesai();
        SwingUtilities.invokeAndWait(() -> {
        });

        // Mulai pencarian item kedua dan tahan proses repository.
        SwingUtilities.invokeAndWait(() -> {
            panel.getTxtUang().setText("20000");
            panel.tambahItemLangsung(teh, 1, null);
        });

        try {
            assertTrue(
                    mulaiPencarian.await(5, TimeUnit.SECONDS),
                    "Pencarian menu kedua seharusnya sudah dimulai.");

            SwingUtilities.invokeAndWait(() -> {
                assertTrue(panel.isSedangMencariMenu());

                // Kontrol harus terkunci selama pencarian.
                assertFalse(panel.getBtnTambah().isEnabled());
                assertFalse(panel.getTxtCariKatalog().isEnabled());
                assertFalse(panel.getTabelKatalog().isEnabled());
                assertFalse(panel.getBtnBayar().isEnabled());
                assertFalse(panel.getBtnLanjut().isEnabled());

                // Pembayaran dan penerusan pesanan harus ditolak.
                panel.onBayar();
                panel.onKirimKePembayaran();

                assertEquals(1, panel.getKeranjangItems().size());
                assertEquals(
                        0,
                        panel.hitungSubtotalKeranjang()
                                .compareTo(new BigDecimal("10000")));
            });

            assertTrue(pembayaranRepo.semuaPembayaran().isEmpty());
            assertTrue(pesananDiteruskan.get() == null);
        } finally {
            // Pastikan worker tidak tertahan jika assertion gagal.
            lanjutPencarian.countDown();
        }

        panel.tungguWorkerSelesai();
        SwingUtilities.invokeAndWait(() -> {
            assertFalse(panel.isSedangMencariMenu());

            // Kontrol kembali aktif setelah pencarian selesai.
            assertTrue(panel.getBtnTambah().isEnabled());
            assertTrue(panel.getTxtCariKatalog().isEnabled());
            assertTrue(panel.getTabelKatalog().isEnabled());
            assertTrue(panel.getBtnBayar().isEnabled());
            assertTrue(panel.getBtnLanjut().isEnabled());

            // Kedua item sekarang sudah masuk ke keranjang.
            assertEquals(2, panel.getKeranjangItems().size());
            assertEquals(
                    0,
                    panel.hitungSubtotalKeranjang()
                            .compareTo(new BigDecimal("15000")));
        });

        assertTrue(pembayaranRepo.semuaPembayaran().isEmpty());
    }

    @Test
    void kontrolKeranjangTerkunciSaatPembayaranSedangDiproses() throws Exception {
        MenuRepositoryMemori menuRepo = new MenuRepositoryMemori();
        KategoriMenu kategori = new KategoriMenu(1, "Minuman");
        MenuItem jus = new MenuItem(1, "J001", "Jus Jeruk", kategori,
                new BigDecimal("10000"), 5, true);
        menuRepo.simpan(jus);

        CountDownLatch mulaiSimpan = new CountDownLatch(1);
        CountDownLatch lanjutSimpan = new CountDownLatch(1);
        AtomicReference<Pesanan> pesananTersimpan = new AtomicReference<>();
        PembayaranRepository repoTertahan = (pesanan, pembayaran) -> {
            pesananTersimpan.set(pesanan);
            mulaiSimpan.countDown();
            try {
                if (!lanjutSimpan.await(5, TimeUnit.SECONDS)) {
                    throw new IllegalStateException("Timeout menunggu pelepasan latch pengujian.");
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException("Terinterupsi.", e);
            }
            return new PembayaranRepository.HasilSimpan(101, 202, 1, LocalDate.now());
        };

        AtomicReference<PanelKasir> panelRef = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> {
            PanelKasir p = new PanelKasir(
                    menuRepo,
                    new PembayaranService(repoTertahan),
                    new Kasir(2, "Budi", "kasir", "hash", true));
            p.setStrukHandler(data -> {
            });
            panelRef.set(p);
        });
        PanelKasir panel = panelRef.get();

        SwingUtilities.invokeAndWait(() -> panel.tambahItemLangsung(jus, 2, "normal"));
        panel.tungguWorkerSelesai();
        SwingUtilities.invokeAndWait(() -> {
            panel.getTxtUang().setText("25000");
            panel.onBayar();
        });

        assertTrue(mulaiSimpan.await(5, TimeUnit.SECONDS));

        // Selama pembayaran berjalan di SwingWorker, seluruh kontrol keranjang harus
        // terkunci.
        SwingUtilities.invokeAndWait(() -> {
            assertTrue(panel.isSedangMembayar());
            assertFalse(panel.getBtnTambah().isEnabled());
            assertFalse(panel.getTxtCariKatalog().isEnabled());
            assertFalse(panel.getTabelKatalog().isEnabled());
            assertFalse(panel.getBtnUbah().isEnabled());
            assertFalse(panel.getBtnHapus().isEnabled());
            assertFalse(panel.getBtnBatal().isEnabled());
            assertFalse(panel.getBtnBayar().isEnabled());
            assertFalse(panel.getBtnLanjut().isEnabled());

            // Pemanggilan programatis tidak boleh mengubah keranjang selama pembayaran
            // berjalan.
            panel.getTabelKeranjang().setRowSelectionInterval(0, 0);
            panel.onHapusItem();
            panel.onBatal();
            panel.onTambahItem();
            assertEquals(1, panel.getKeranjangItems().size());
        });

        // Snapshot detail pesanan independen dari objek keranjang.
        assertNotSame(panel.getKeranjangItems().get(0), pesananTersimpan.get().getDetail().get(0));

        // Lepas transaksi & pastikan seluruh kontrol kembali aktif.
        lanjutSimpan.countDown();
        panel.tungguWorkerSelesai();
        SwingUtilities.invokeAndWait(() -> {
            assertFalse(panel.isSedangMembayar());
            assertTrue(panel.getBtnTambah().isEnabled());
            assertTrue(panel.getBtnUbah().isEnabled());
            assertTrue(panel.getBtnHapus().isEnabled());
            assertTrue(panel.getBtnBatal().isEnabled());
            assertTrue(panel.getBtnBayar().isEnabled());
            assertTrue(panel.getBtnLanjut().isEnabled());
            assertTrue(panel.getKeranjangItems().isEmpty());
        });
        assertEquals(2, pesananTersimpan.get().getDetail().get(0).getJumlah());
        assertEquals("normal", pesananTersimpan.get().getDetail().get(0).getCatatan());
    }
}
