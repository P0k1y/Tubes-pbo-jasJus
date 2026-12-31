package id.pbo.resjus.gui.koki.ui;

import static org.junit.jupiter.api.Assertions.*;

import java.awt.Component;
import java.awt.Container;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import javax.swing.JTextArea;
import javax.swing.SwingUtilities;

import org.junit.jupiter.api.Test;

import id.pbo.resjus.gui.component.ContentStatePanel;
import id.pbo.resjus.model.DetailPesanan;
import id.pbo.resjus.model.Kasir;
import id.pbo.resjus.model.KategoriMenu;
import id.pbo.resjus.model.Koki;
import id.pbo.resjus.model.MenuItem;
import id.pbo.resjus.model.Pesanan;
import id.pbo.resjus.model.StatusPesanan;
import id.pbo.resjus.model.TipePesanan;
import id.pbo.resjus.repository.PesananRepository;
import id.pbo.resjus.repository.PesananRepositoryMemori;
import id.pbo.resjus.service.AntreanService;

class PanelAntreanKokiUITest {

    private static final Koki KOKI = new Koki(3, "Dewi Koki", "koki", "hash", true);

    @Test
    void memuatPesananAktualDanMenampilkanSemuaDetail() throws Exception {
        Pesanan diproses = buatPesanan(71, 7, StatusPesanan.DIPROSES, "DINE_IN", "12",
                "Tolong dahulukan minuman.",
                List.of(new Item("Jus Alpukat", 2, "Less sugar"), new Item("Es Teh", 1, null)));
        Pesanan siap = buatPesanan(72, 8, StatusPesanan.SIAP, "TAKEAWAY", null,
                null,
                LocalDateTime.of(2026, 12, 30, 9, 45),
                List.of(new Item("Jus Jeruk", 1, null)));
        Pesanan selesai = buatPesanan(73, 9, StatusPesanan.SELESAI, "DINE_IN", "4",
                null,
                List.of(new Item("Es Teh", 1, null)));
        PesananRepositoryMemori repository = new PesananRepositoryMemori();
        repository.tambah(diproses);
        repository.tambah(siap);
        repository.tambah(selesai);

        PanelAntreanKokiUI panel = buatPanel(new AntreanService(repository));
        flushEdt();

        SwingUtilities.invokeAndWait(() -> {
            assertEquals(List.of(diproses, siap), panel.getDaftarAntrean());
            assertEquals("007", panel.getPanelDaftarAntrean().cariKartu("007")
                    .getLabelNomorAntrean().getText());
            assertEquals("10:08", panel.getPanelDaftarAntrean().cariKartu("007")
                    .getLabelWaktu().getText());
            assertEquals("DINE_IN", panel.getPanelDaftarAntrean().cariKartu("007")
                    .getLabelTipe().getText());
            assertEquals("12", panel.getPanelDaftarAntrean().cariKartu("007")
                    .getLabelMeja().getText());
            assertEquals("DIPROSES", panel.getPanelDaftarAntrean().cariKartu("007")
                    .getBadgeStatus().getText());

            PanelDetailPesananKokiUI detail = panel.getPanelDetailPesanan();
            assertEquals("007", detail.getLabelNomorAntrean().getText());
            assertEquals("DINE_IN \u00B7 Meja 12", detail.getLabelInfoTipeMeja().getText());
            assertEquals("Waktu pesan \u00B7 31 Des 2026, 10:08",
                    detail.getLabelWaktuPesan().getText());
            assertEquals("DIPROSES", detail.getBadgeStatus().getText());
            assertTrue(detail.getPanelCatatanPesanan().isVisible());
            assertEquals("Tolong dahulukan minuman.", detail.getTxtCatatanPesanan().getText());
            assertEquals(2, detail.getPanelDaftarItem().getComponentCount());
            assertEquals("Jus Alpukat \u00B7 Less sugar",
                    cariKomponenBernama(detail.getPanelDaftarItem(), "itemNama_0", JTextArea.class).getText());
            assertEquals("2", cariKomponenBernama(
                    detail.getPanelDaftarItem(), "itemJumlah_0", javax.swing.JLabel.class).getText());

            panel.pilihPesanan("008");
            assertEquals("TAKEAWAY", detail.getLabelInfoTipeMeja().getText());
            assertEquals("Waktu pesan \u00B7 30 Des 2026, 09:45",
                    detail.getLabelWaktuPesan().getText());
            assertEquals("SIAP", detail.getBadgeStatus().getText());
            assertFalse(detail.getPanelCatatanPesanan().isVisible());
            assertFalse(detail.getBtnTandaiSiap().isEnabled());
        });
    }

    @Test
    void tandaiSiapMenyimpanMelaluiServiceDanMemuatUlangSambilMenjagaPilihan() throws Exception {
        Pesanan diproses = buatPesanan(81, 11, StatusPesanan.DIPROSES, "DINE_IN", "2",
                null,
                List.of(new Item("Jus Mangga", 1, null)));
        Pesanan siap = buatPesanan(82, 12, StatusPesanan.SIAP, "TAKEAWAY", null,
                null,
                List.of(new Item("Es Teh", 2, null)));
        PesananRepositoryMemori repository = new PesananRepositoryMemori();
        repository.tambah(diproses);
        repository.tambah(siap);
        AntreanService service = new AntreanService(repository);

        PanelAntreanKokiUI panel = buatPanel(service);
        flushEdt();

        SwingUtilities.invokeAndWait(() -> {
            panel.pilihPesanan("012");
            panel.pilihPesanan("011");
            assertTrue(panel.getPanelDetailPesanan().getBtnTandaiSiap().isEnabled());
            panel.getPanelDetailPesanan().getBtnTandaiSiap().doClick();
            assertFalse(panel.getPanelDetailPesanan().getBtnTandaiSiap().isEnabled());
            assertTrue(panel.isSedangMemproses());
        });
        panel.tungguWorkerSelesai();
        flushEdt();

        assertEquals(StatusPesanan.SIAP, diproses.getStatus());
        SwingUtilities.invokeAndWait(() -> {
            assertEquals("011", panel.getPanelDetailPesanan().getLabelNomorAntrean().getText());
            assertEquals("0 DIPROSES", panel.getPanelDaftarAntrean().getBadgeJumlahDiproses().getText());
            assertEquals("2 SIAP", panel.getPanelDaftarAntrean().getBadgeJumlahSiap().getText());
            assertFalse(panel.getPanelDetailPesanan().getBtnTandaiSiap().isEnabled());
            assertTrue(panel.getPanelDetailPesanan().getLabelStatusAksi().getText().contains("berhasil"));

            panel.tandaiPesananTerpilihSiap();
            assertFalse(panel.isSedangMemproses());
        });
    }

    @Test
    void refreshMempertahankanPilihanDenganObjekPesananBaruUntukIdYangSama() throws Exception {
        Pesanan awalDiproses = buatPesanan(86, 31, StatusPesanan.DIPROSES, "DINE_IN", "5",
                null,
                List.of(new Item("Jus Awal", 1, null)));
        Pesanan awalSiap = buatPesanan(87, 32, StatusPesanan.SIAP, "TAKEAWAY", null,
                null,
                List.of(new Item("Es Awal", 1, null)));
        AtomicReference<List<Pesanan>> data = new AtomicReference<>(List.of(awalDiproses, awalSiap));
        PesananRepository repository = new PesananRepository() {
            @Override
            public List<Pesanan> cariAntreanAktif() {
                return data.get();
            }

            @Override
            public void perbaruiStatus(int idPesanan, StatusPesanan statusBaru, Integer idKoki) {
                fail("Tidak ada aksi status dalam test refresh.");
            }
        };
        PanelAntreanKokiUI panel = buatPanel(new AntreanService(repository));
        Pesanan refreshedDiproses = buatPesanan(86, 31, StatusPesanan.DIPROSES, "DINE_IN", "8",
                null,
                List.of(new Item("Jus Terbaru", 2, null)));
        Pesanan refreshedSiap = buatPesanan(87, 32, StatusPesanan.SIAP, "TAKEAWAY", null,
                null,
                List.of(new Item("Es Terbaru", 3, null)));

        SwingUtilities.invokeAndWait(() -> {
            panel.pilihPesanan("032");
            data.set(List.of(refreshedDiproses, refreshedSiap));
            panel.muatData();
        });
        panel.tungguWorkerSelesai();
        flushEdt();

        SwingUtilities.invokeAndWait(() -> {
            assertSame(refreshedSiap, panel.getPesananTerpilih());
            assertSame(refreshedSiap, panel.getPanelDetailPesanan().getPesananAktif());
            assertEquals("032", panel.getPanelDetailPesanan().getLabelNomorAntrean().getText());
            assertTrue(panel.getPanelDaftarAntrean().cariKartu("032").isSelected());
            assertEquals("Es Terbaru",
                    cariKomponenBernama(panel.getPanelDetailPesanan().getPanelDaftarItem(),
                            "itemNama_0",
                            JTextArea.class).getText());
        });
    }

    @Test
    void simpanBerhasilRefreshGagalDanRetryTidakMengulangiPenyimpanan() throws Exception {
        Pesanan tersimpan = buatPesanan(89, 39, StatusPesanan.DIPROSES, "TAKEAWAY", null,
                null,
                List.of(new Item("Jus Tersimpan", 1, null)));
        Pesanan hasilRefresh = buatPesanan(89, 39, StatusPesanan.SIAP, "TAKEAWAY", null,
                null,
                List.of(new Item("Jus Tersimpan", 1, null)));
        AtomicInteger pemuatan = new AtomicInteger();
        AtomicInteger penyimpanan = new AtomicInteger();
        PesananRepository repository = new PesananRepository() {
            @Override
            public List<Pesanan> cariAntreanAktif() {
                int urutan = pemuatan.incrementAndGet();
                if (urutan == 2) {
                    throw new IllegalStateException("refresh ditolak");
                }
                return urutan == 1 ? List.of(tersimpan) : List.of(hasilRefresh);
            }

            @Override
            public void perbaruiStatus(int idPesanan, StatusPesanan statusBaru, Integer idKoki) {
                penyimpanan.incrementAndGet();
                tersimpan.tandaiSiap();
            }
        };
        PanelAntreanKokiUI panel = buatPanel(new AntreanService(repository));
        SwingUtilities.invokeAndWait(() ->
                panel.getPanelDetailPesanan().getBtnTandaiSiap().doClick());
        panel.tungguWorkerSelesai();
        flushEdt();

        SwingUtilities.invokeAndWait(() -> {
            assertEquals(1, penyimpanan.get());
            assertEquals(StatusPesanan.SIAP, tersimpan.getStatus());
            assertTrue(panel.isDalamModeError());
            assertTrue(panel.getDaftarAntrean().isEmpty());
            assertNull(panel.getPesananTerpilih());
            assertTrue(panel.getPanelDaftarAntrean().getStateErrorAtauMemuat()
                    .getDescriptionText().contains("berhasil ditandai SIAP"));
            assertTrue(panel.getPanelDaftarAntrean().getStateErrorAtauMemuat()
                    .getDescriptionText().contains("refresh ditolak"));
            assertTrue(panel.getPanelDetailPesanan().getLabelStatusAksi()
                    .getText().contains("sudah tersimpan"));
        });

        SwingUtilities.invokeAndWait(() ->
                cariTombol(panel.getPanelDaftarAntrean().getStateErrorAtauMemuat(), "Coba lagi").doClick());
        panel.tungguWorkerSelesai();
        flushEdt();

        SwingUtilities.invokeAndWait(() -> {
            assertEquals(1, penyimpanan.get());
            assertEquals(3, pemuatan.get());
            assertFalse(panel.isDalamModeError());
            assertSame(hasilRefresh, panel.getPesananTerpilih());
            assertEquals("SIAP", panel.getPanelDetailPesanan().getBadgeStatus().getText());
        });
    }

    @Test
    void kegagalanPemuatanMembersihkanStateDanRetryMemulihkanAntrean() throws Exception {
        Pesanan awal = buatPesanan(85, 15, StatusPesanan.DIPROSES, "DINE_IN", "3",
                "Catatan lama",
                List.of(new Item("Jus Lama", 1, null)));
        Pesanan setelahRetry = buatPesanan(85, 15, StatusPesanan.DIPROSES, "TAKEAWAY", null,
                null,
                List.of(new Item("Jus Baru", 2, null)));
        AtomicInteger percobaan = new AtomicInteger();
        AtomicInteger perubahanStatus = new AtomicInteger();
        PesananRepository repository = new PesananRepository() {
            @Override
            public List<Pesanan> cariAntreanAktif() {
                int nomorPercobaan = percobaan.incrementAndGet();
                if (nomorPercobaan == 2) {
                    throw new IllegalStateException("database tidak tersedia");
                }
                return nomorPercobaan == 1 ? List.of(awal) : List.of(setelahRetry);
            }

            @Override
            public void perbaruiStatus(int idPesanan, StatusPesanan statusBaru, Integer idKoki) {
                perubahanStatus.incrementAndGet();
                fail("Tidak seharusnya memperbarui status saat pemuatan gagal.");
            }
        };
        PanelAntreanKokiUI panel = buatPanel(new AntreanService(repository));
        flushEdt();

        SwingUtilities.invokeAndWait(panel::muatData);
        panel.tungguWorkerSelesai();

        SwingUtilities.invokeAndWait(() -> {
            assertTrue(panel.isDalamModeError());
            assertTrue(panel.getDaftarAntrean().isEmpty());
            assertNull(panel.getPesananTerpilih());
            assertNull(panel.getPanelDetailPesanan().getPesananAktif());
            assertEquals(ContentStatePanel.State.ERROR,
                    panel.getPanelDaftarAntrean().getStateErrorAtauMemuat().getState());
            assertTrue(panel.getPanelDaftarAntrean().getStateErrorAtauMemuat()
                    .getDescriptionText().contains("database tidak tersedia"));
            assertFalse(panel.getPanelDetailPesanan().getBtnTandaiSiap().isEnabled());
            assertTrue(panel.getPanelDaftarAntrean().getKartuPesananList().isEmpty());
        });
        SwingUtilities.invokeAndWait(panel::tandaiPesananTerpilihSiap);
        panel.tungguWorkerSelesai();
        assertEquals(0, perubahanStatus.get());

        SwingUtilities.invokeAndWait(() ->
                cariTombol(panel.getPanelDaftarAntrean().getStateErrorAtauMemuat(), "Coba lagi").doClick());
        panel.tungguWorkerSelesai();
        flushEdt();

        SwingUtilities.invokeAndWait(() -> {
            assertEquals(3, percobaan.get());
            assertFalse(panel.isDalamModeError());
            assertEquals(List.of(setelahRetry), panel.getDaftarAntrean());
            assertEquals("015", panel.getPanelDetailPesanan().getLabelNomorAntrean().getText());
            assertEquals("TAKEAWAY", panel.getPanelDetailPesanan().getLabelInfoTipeMeja().getText());
            assertFalse(panel.getPanelDetailPesanan().getPanelCatatanPesanan().isVisible());
            assertEquals("Jus Baru",
                    cariKomponenBernama(panel.getPanelDetailPesanan().getPanelDaftarItem(),
                            "itemNama_0",
                            JTextArea.class).getText());
        });
    }

    @Test
    void antreanKosongDanDaftarDuplikatMenjagaStateSecaraKonsisten() throws Exception {
        Pesanan pesanan = buatPesanan(90, 40, StatusPesanan.DIPROSES, "TAKEAWAY", null,
                null,
                List.of(new Item("Jus", 1, null)));
        PesananRepositoryMemori repository = new PesananRepositoryMemori();
        repository.tambah(pesanan);
        PanelAntreanKokiUI panel = buatPanel(new AntreanService(repository));

        SwingUtilities.invokeAndWait(() -> {
            panel.pilihPesanan("040");
            Pesanan duplikat = buatPesanan(90, 41, StatusPesanan.SIAP, "DINE_IN", "4",
                    null,
                    List.of(new Item("Es", 1, null)));
            assertThrows(IllegalArgumentException.class,
                    () -> panel.muatAntrean(List.of(pesanan, duplikat)));
            assertEquals(List.of(pesanan), panel.getDaftarAntrean());
            assertSame(pesanan, panel.getPesananTerpilih());

            panel.tampilkanAntreanKosong();
            assertTrue(panel.getDaftarAntrean().isEmpty());
            assertNull(panel.getPesananTerpilih());
            assertNull(panel.getPanelDetailPesanan().getPesananAktif());
            assertEquals(ContentStatePanel.State.EMPTY,
                    panel.getPanelDaftarAntrean().getStateKosong().getState());
            assertFalse(panel.getPanelDetailPesanan().getBtnTandaiSiap().isEnabled());
        });
    }

    @Test
    void kegagalanTandaiSiapMemberiNotifikasiDanMempertahankanStatus() throws Exception {
        Pesanan pesanan = buatPesanan(88, 18, StatusPesanan.DIPROSES, "TAKEAWAY", null,
                null,
                List.of(new Item("Jus Sirsak", 1, null)));
        PesananRepository repository = new PesananRepository() {
            @Override
            public List<Pesanan> cariAntreanAktif() {
                return List.of(pesanan);
            }

            @Override
            public void perbaruiStatus(int idPesanan, StatusPesanan statusBaru, Integer idKoki) {
                throw new IllegalStateException("penyimpanan ditolak");
            }
        };
        PanelAntreanKokiUI panel = buatPanel(new AntreanService(repository));
        flushEdt();

        SwingUtilities.invokeAndWait(() ->
                panel.getPanelDetailPesanan().getBtnTandaiSiap().doClick());
        panel.tungguWorkerSelesai();
        flushEdt();

        SwingUtilities.invokeAndWait(() -> {
            assertEquals(StatusPesanan.DIPROSES, pesanan.getStatus());
            assertTrue(panel.getPanelDetailPesanan().getLabelStatusAksi()
                    .getText().contains("Gagal menandai siap: penyimpanan ditolak"));
            assertTrue(panel.getPanelDetailPesanan().getBtnTandaiSiap().isEnabled());
        });
    }

    @Test
    void tombolDinonaktifkanSelamaWorkerDanAksiBerulangTidakDijalankan() throws Exception {
        Pesanan pesanan = buatPesanan(91, 21, StatusPesanan.DIPROSES, "TAKEAWAY", null,
                null,
                List.of(new Item("Jus Naga", 1, null)));
        CountDownLatch aksiDimulai = new CountDownLatch(1);
        CountDownLatch lanjutkanAksi = new CountDownLatch(1);
        AtomicInteger jumlahPerubahan = new AtomicInteger();
        PesananRepository repository = new PesananRepository() {
            @Override
            public List<Pesanan> cariAntreanAktif() {
                return pesanan.getStatus() == StatusPesanan.DIPROSES
                        || pesanan.getStatus() == StatusPesanan.SIAP
                                ? List.of(pesanan)
                                : List.of();
            }

            @Override
            public void perbaruiStatus(int idPesanan, StatusPesanan statusBaru, Integer idKoki) {
                jumlahPerubahan.incrementAndGet();
                aksiDimulai.countDown();
                try {
                    if (!lanjutkanAksi.await(5, TimeUnit.SECONDS)) {
                        throw new IllegalStateException("Waktu tunggu test habis.");
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    throw new IllegalStateException(e);
                }
                pesanan.tandaiSiap();
            }
        };
        PanelAntreanKokiUI panel = buatPanel(new AntreanService(repository));
        flushEdt();

        try {
            SwingUtilities.invokeAndWait(() ->
                    panel.getPanelDetailPesanan().getBtnTandaiSiap().doClick());
            assertTrue(aksiDimulai.await(5, TimeUnit.SECONDS));

            SwingUtilities.invokeAndWait(() -> {
                assertTrue(panel.isSedangMemproses());
                assertFalse(panel.getPanelDetailPesanan().getBtnTandaiSiap().isEnabled());
                panel.getPanelDetailPesanan().getBtnTandaiSiap().doClick();
                panel.tandaiPesananTerpilihSiap();
            });
            assertEquals(1, jumlahPerubahan.get());
        } finally {
            lanjutkanAksi.countDown();
        }

        panel.tungguWorkerSelesai();
        flushEdt();
        assertEquals(StatusPesanan.SIAP, pesanan.getStatus());
        assertEquals(1, jumlahPerubahan.get());
    }

    @Test
    void layoutAntreanKokiTetapTerbacaPadaUkuranDesktopBerbeda() throws Exception {
        AtomicReference<PanelAntreanKokiUI> ref = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> {
            PanelAntreanKokiUI panel = new PanelAntreanKokiUI();
            panel.setSize(760, 560);
            layoutRekursif(panel);
            ref.set(panel);
        });

        PanelAntreanKokiUI panel = ref.get();
        SwingUtilities.invokeAndWait(() -> {
            assertEquals(ContentStatePanel.State.EMPTY,
                    panel.getPanelDaftarAntrean().getStateKosong().getState());
            assertTrue(panel.getPanelDaftarAntrean().getWidth() > 300);
            assertTrue(panel.getPanelDetailPesanan().getWidth() > 200);
            assertTrue(panel.getPanelDaftarAntrean().getHeight() > 400);

            panel.setSize(1180, 760);
            layoutRekursif(panel);
            assertTrue(panel.getPanelDaftarAntrean().getWidth() > 600);
            assertTrue(panel.getPanelDetailPesanan().getWidth() > 350);
        });
    }

    private static PanelAntreanKokiUI buatPanel(AntreanService service) throws Exception {
        AtomicReference<PanelAntreanKokiUI> ref = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> ref.set(new PanelAntreanKokiUI(service, KOKI)));
        PanelAntreanKokiUI panel = ref.get();
        panel.tungguWorkerSelesai();
        return panel;
    }

    private static Pesanan buatPesanan(
            int id,
            int nomorAntrean,
            StatusPesanan status,
            String tipe,
            String nomorMeja,
            String catatanPesanan,
            List<Item> items) {
        return buatPesanan(
                id,
                nomorAntrean,
                status,
                tipe,
                nomorMeja,
                catatanPesanan,
                LocalDateTime.of(2026, 12, 31, 10, 8),
                items);
    }

    private static Pesanan buatPesanan(
            int id,
            int nomorAntrean,
            StatusPesanan status,
            String tipe,
            String nomorMeja,
            String catatanPesanan,
            LocalDateTime waktuPesan,
            List<Item> items) {
        KategoriMenu kategori = new KategoriMenu(1, "Menu");
        List<DetailPesanan> detail = items.stream()
                .map(item -> new DetailPesanan(
                        new MenuItem(
                                item.idMenu,
                                "K" + item.idMenu,
                                item.nama,
                                kategori,
                                new BigDecimal("10000"),
                                20,
                                true),
                        item.jumlah,
                        item.catatan))
                .toList();
        return Pesanan.dariDatabase(
                id,
                new Kasir(2, "Kasir", "kasir", "hash", true),
                TipePesanan.valueOf(tipe),
                nomorMeja,
                waktuPesan,
                detail,
                catatanPesanan,
                status,
                nomorAntrean,
                LocalDate.of(2026, 12, 31));
    }

    private static void flushEdt() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            // Menunggu callback done() SwingWorker yang berjalan di EDT.
        });
    }

    private static javax.swing.JButton cariTombol(Container parent, String text) {
        for (Component component : parent.getComponents()) {
            if (component instanceof javax.swing.JButton && text.equals(((javax.swing.JButton) component).getText())) {
                return (javax.swing.JButton) component;
            }
            if (component instanceof Container) {
                javax.swing.JButton result = cariTombol((Container) component, text);
                if (result != null) {
                    return result;
                }
            }
        }
        return null;
    }

    private static <T extends Component> T cariKomponenBernama(
            Container parent,
            String name,
            Class<T> type) {
        for (Component component : parent.getComponents()) {
            if (name.equals(component.getName()) && type.isInstance(component)) {
                return type.cast(component);
            }
            if (component instanceof Container) {
                T result = cariKomponenBernama((Container) component, name, type);
                if (result != null) {
                    return result;
                }
            }
        }
        return null;
    }

    private static void layoutRekursif(Container container) {
        container.doLayout();
        for (Component component : container.getComponents()) {
            if (component instanceof Container) {
                layoutRekursif((Container) component);
            }
        }
    }

    private static final class Item {

        private static int nextId = 1;

        private final int idMenu = nextId++;
        private final String nama;
        private final int jumlah;
        private final String catatan;

        private Item(String nama, int jumlah, String catatan) {
            this.nama = nama;
            this.jumlah = jumlah;
            this.catatan = catatan;
        }
    }
}
