package id.pbo.resjus.gui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import javax.swing.SwingUtilities;

import org.junit.jupiter.api.Test;

import id.pbo.resjus.model.DetailPesanan;
import id.pbo.resjus.model.Kasir;
import id.pbo.resjus.model.KategoriMenu;
import id.pbo.resjus.model.Koki;
import id.pbo.resjus.model.MenuItem;
import id.pbo.resjus.model.PembayaranTunai;
import id.pbo.resjus.model.Pesanan;
import id.pbo.resjus.model.StatusPesanan;
import id.pbo.resjus.model.TipePesanan;
import id.pbo.resjus.repository.PembayaranRepositoryMemori;
import id.pbo.resjus.repository.PesananRepositoryMemori;
import id.pbo.resjus.service.AntreanService;
import id.pbo.resjus.service.PembayaranService;

class PanelAntreanTest {

    private static Pesanan siapkanPesananDiproses(PembayaranRepositoryMemori bayarRepo) {
        KategoriMenu kategori = new KategoriMenu(1, "Minuman");
        MenuItem menu = new MenuItem(1, "J001", "Jus Jeruk", kategori,
                new BigDecimal("10000"), 10, true);
        Kasir kasir = new Kasir(2, "Budi", "kasir", "hash", true);
        Pesanan pesanan = new Pesanan(kasir, TipePesanan.DINE_IN, "1",
                LocalDateTime.now(), List.of(new DetailPesanan(menu, 1, null)));
        new PembayaranService(bayarRepo).prosesPembayaran(
                pesanan, new PembayaranTunai(new BigDecimal("10000")),
                BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO);
        return pesanan;
    }

    private static void tungguDanFlush(PanelAntrean panel) throws Exception {
        panel.tungguWorkerSelesai();
        SwingUtilities.invokeAndWait(() -> {
            // Pastikan callback SwingWorker.done() selesai dijalankan di EDT.
        });
    }

    @Test
    void penggunaNullDitolakAgarOtorisasiPeranTidakTerbuka() {
        AntreanService service = new AntreanService(new PesananRepositoryMemori());
        assertThrows(NullPointerException.class, () -> new PanelAntrean(service, null));
    }

    @Test
    void alurTombolKokiDanKasirMenyesuaikanPeranDanStatus() throws Exception {
        PembayaranRepositoryMemori bayarRepo = new PembayaranRepositoryMemori();
        Pesanan pesanan = siapkanPesananDiproses(bayarRepo);
        PesananRepositoryMemori pesananRepo = new PesananRepositoryMemori(bayarRepo);
        AntreanService service = new AntreanService(pesananRepo);
        Koki koki = new Koki(3, "Sari", "koki", "hash", true);
        Kasir kasir = new Kasir(2, "Budi", "kasir", "hash", true);

        AtomicReference<PanelAntrean> ref = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> ref.set(new PanelAntrean(service, koki)));
        PanelAntrean panel = ref.get();
        tungguDanFlush(panel);

        SwingUtilities.invokeAndWait(() -> {
            assertEquals(1, panel.getTabelAntrean().getRowCount());
            panel.getTabelAntrean().setRowSelectionInterval(0, 0);
            assertTrue(panel.getBtnSiap().isEnabled());
            assertFalse(panel.getBtnSerahkan().isEnabled());
            panel.onTandaiSiap();
        });
        tungguDanFlush(panel);

        assertEquals(StatusPesanan.SIAP, pesanan.getStatus());

        SwingUtilities.invokeAndWait(() -> {
            panel.setPenggunaAktif(kasir);
            panel.getTabelAntrean().setRowSelectionInterval(0, 0);
            assertFalse(panel.getBtnSiap().isEnabled());
            assertTrue(panel.getBtnSerahkan().isEnabled());
            panel.onSerahkan();
        });
        tungguDanFlush(panel);

        assertEquals(StatusPesanan.SELESAI, pesanan.getStatus());
        assertEquals(0, panel.getTabelAntrean().getRowCount());
    }
}
