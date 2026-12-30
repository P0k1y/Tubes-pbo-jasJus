package id.pbo.resjus.gui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.List;
import id.pbo.resjus.repository.MenuRepository;

import javax.swing.SwingUtilities;

import org.junit.jupiter.api.Test;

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
