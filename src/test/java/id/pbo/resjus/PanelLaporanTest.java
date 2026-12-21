
package id.pbo.resjus;

import id.pbo.resjus.gui.PanelLaporan;
import id.pbo.resjus.model.LaporanTransaksi;
import id.pbo.resjus.model.MenuTerlaris;
import id.pbo.resjus.repository.LaporanRepository;
import id.pbo.resjus.service.LaporanService;

import org.junit.jupiter.api.Test;

import javax.swing.SwingUtilities;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class PanelLaporanTest {

    private PanelLaporan buatPanel(
            RepositoryLaporanPalsu repository) throws Exception {

        AtomicReference<PanelLaporan> hasil = new AtomicReference<>();

        SwingUtilities.invokeAndWait(() -> hasil.set(new PanelLaporan(
                new LaporanService(repository))));

        return hasil.get();
    }

    @Test
    void panelLaporanBerhasilDibuat() throws Exception {
        RepositoryLaporanPalsu repository = new RepositoryLaporanPalsu();

        PanelLaporan panel = buatPanel(repository);

        assertNotNull(panel);
        assertEquals(1, repository.jumlahCariTransaksi);
        assertEquals(1, repository.jumlahHitungPendapatan);
        assertEquals(1, repository.jumlahCariMenuTerlaris);
    }

    @Test
    void muatLaporanMemanggilRepositoryKembali() throws Exception {
        RepositoryLaporanPalsu repository = new RepositoryLaporanPalsu();

        PanelLaporan panel = buatPanel(repository);

        SwingUtilities.invokeAndWait(panel::muatLaporan);

        assertEquals(2, repository.jumlahCariTransaksi);
        assertEquals(2, repository.jumlahHitungPendapatan);
        assertEquals(2, repository.jumlahCariMenuTerlaris);
    }

    @Test
    void panelLaporanDapatMemprosesDataKosong() throws Exception {
        RepositoryLaporanPalsu repository = new RepositoryLaporanPalsu();

        repository.transaksi = List.of();
        repository.menuTerlaris = List.of();
        repository.pendapatan = BigDecimal.ZERO;

        assertDoesNotThrow(() -> buatPanel(repository));
    }

    @Test
    void panelLaporanMenolakServiceNull() {
        assertThrows(
                NullPointerException.class,
                () -> new PanelLaporan(null));
    }

    private static class RepositoryLaporanPalsu
            implements LaporanRepository {

        private List<LaporanTransaksi> transaksi = List.of(
                new LaporanTransaksi(
                        "P001",
                        LocalDateTime.of(2026, 12, 10, 10, 30),
                        new BigDecimal("50000"),
                        "LUNAS"));

        private List<MenuTerlaris> menuTerlaris = List.of(
                new MenuTerlaris("Nasi Goreng", 10));

        private BigDecimal pendapatan = new BigDecimal("50000");

        private int jumlahCariTransaksi;
        private int jumlahHitungPendapatan;
        private int jumlahCariMenuTerlaris;

        @Override
        public List<LaporanTransaksi> cariTransaksi(
                LocalDate tanggalAwal,
                LocalDate tanggalAkhir) {

            jumlahCariTransaksi++;
            return transaksi;
        }

        @Override
        public BigDecimal hitungPendapatanLunas(
                LocalDate tanggalAwal,
                LocalDate tanggalAkhir) {

            jumlahHitungPendapatan++;
            return pendapatan;
        }

        @Override
        public List<MenuTerlaris> cariMenuTerlaris(
                LocalDate tanggalAwal,
                LocalDate tanggalAkhir) {

            jumlahCariMenuTerlaris++;
            return menuTerlaris;
        }
    }
}
