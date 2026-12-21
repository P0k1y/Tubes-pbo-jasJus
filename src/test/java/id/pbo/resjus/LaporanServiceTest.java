
package id.pbo.resjus;

import id.pbo.resjus.model.LaporanTransaksi;
import id.pbo.resjus.model.MenuTerlaris;
import id.pbo.resjus.repository.LaporanRepository;
import id.pbo.resjus.service.LaporanService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class LaporanServiceTest {

    private LaporanRepositoryPalsu repository;
    private LaporanService service;

    private final LocalDate tanggalAwal = LocalDate.of(2026, 12, 1);

    private final LocalDate tanggalAkhir = LocalDate.of(2026, 12, 31);

    @BeforeEach
    void setUp() {
        repository = new LaporanRepositoryPalsu();
        service = new LaporanService(repository);
    }

    @Test
    void constructorMenolakRepositoryNull() {
        assertThrows(
                NullPointerException.class,
                () -> new LaporanService(null));
    }

    @Test
    void semuaTransaksiMengembalikanDataRepository() {
        LaporanTransaksi transaksi = new LaporanTransaksi(
                "P001",
                LocalDateTime.of(2026, 12, 10, 10, 30),
                new BigDecimal("50000"),
                "LUNAS");

        List<LaporanTransaksi> data = List.of(transaksi);
        repository.dataTransaksi = data;

        List<LaporanTransaksi> hasil = service.semuaTransaksi(
                tanggalAwal,
                tanggalAkhir);

        assertSame(data, hasil);
        assertEquals(tanggalAwal, repository.tanggalAwalTerakhir);
        assertEquals(tanggalAkhir, repository.tanggalAkhirTerakhir);
        assertEquals(1, repository.jumlahPanggilanTransaksi);
    }

    @Test
    void semuaTransaksiMenolakTanggalAwalNull() {
        assertThrows(
                IllegalArgumentException.class,
                () -> service.semuaTransaksi(
                        null,
                        tanggalAkhir));

        assertEquals(0, repository.jumlahPanggilanTransaksi);
    }

    @Test
    void semuaTransaksiMenolakTanggalAkhirNull() {
        assertThrows(
                IllegalArgumentException.class,
                () -> service.semuaTransaksi(
                        tanggalAwal,
                        null));

        assertEquals(0, repository.jumlahPanggilanTransaksi);
    }

    @Test
    void semuaTransaksiMenolakRentangTanggalTidakValid() {
        assertThrows(
                IllegalArgumentException.class,
                () -> service.semuaTransaksi(
                        tanggalAkhir,
                        tanggalAwal));

        assertEquals(0, repository.jumlahPanggilanTransaksi);
    }

    @Test
    void totalPendapatanMengembalikanDataRepository() {
        repository.pendapatan = new BigDecimal("150000");

        BigDecimal hasil = service.totalPendapatan(
                tanggalAwal,
                tanggalAkhir);

        assertEquals(new BigDecimal("150000"), hasil);
        assertEquals(1, repository.jumlahPanggilanPendapatan);
    }

    @Test
    void totalPendapatanMengembalikanNolJikaRepositoryNull() {
        repository.pendapatan = null;

        BigDecimal hasil = service.totalPendapatan(
                tanggalAwal,
                tanggalAkhir);

        assertEquals(BigDecimal.ZERO, hasil);
        assertEquals(1, repository.jumlahPanggilanPendapatan);
    }

    @Test
    void totalPendapatanMenolakRentangTanggalTidakValid() {
        assertThrows(
                IllegalArgumentException.class,
                () -> service.totalPendapatan(
                        tanggalAkhir,
                        tanggalAwal));

        assertEquals(0, repository.jumlahPanggilanPendapatan);
    }

    @Test
    void menuTerlarisMengembalikanDataRepository() {
        MenuTerlaris menu = new MenuTerlaris(
                "Nasi Goreng",
                15);

        List<MenuTerlaris> data = List.of(menu);
        repository.dataMenuTerlaris = data;

        List<MenuTerlaris> hasil = service.menuTerlaris(
                tanggalAwal,
                tanggalAkhir);

        assertSame(data, hasil);
        assertEquals(1, repository.jumlahPanggilanMenuTerlaris);
        assertEquals(tanggalAwal, repository.tanggalAwalTerakhir);
        assertEquals(tanggalAkhir, repository.tanggalAkhirTerakhir);
    }

    @Test
    void menuTerlarisMenolakTanggalNull() {
        assertThrows(
                IllegalArgumentException.class,
                () -> service.menuTerlaris(
                        null,
                        tanggalAkhir));

        assertEquals(0, repository.jumlahPanggilanMenuTerlaris);
    }

    @Test
    void menuTerlarisMenolakRentangTanggalTidakValid() {
        assertThrows(
                IllegalArgumentException.class,
                () -> service.menuTerlaris(
                        tanggalAkhir,
                        tanggalAwal));

        assertEquals(0, repository.jumlahPanggilanMenuTerlaris);
    }

    // Repository palsu untuk pengujian tanpa MySQL.
    private static class LaporanRepositoryPalsu
            implements LaporanRepository {

        private List<LaporanTransaksi> dataTransaksi = List.of();

        private List<MenuTerlaris> dataMenuTerlaris = List.of();

        private BigDecimal pendapatan = BigDecimal.ZERO;

        private LocalDate tanggalAwalTerakhir;
        private LocalDate tanggalAkhirTerakhir;

        private int jumlahPanggilanTransaksi;
        private int jumlahPanggilanPendapatan;
        private int jumlahPanggilanMenuTerlaris;

        @Override
        public List<LaporanTransaksi> cariTransaksi(
                LocalDate tanggalAwal,
                LocalDate tanggalAkhir) {

            jumlahPanggilanTransaksi++;

            this.tanggalAwalTerakhir = tanggalAwal;
            this.tanggalAkhirTerakhir = tanggalAkhir;

            return dataTransaksi;
        }

        @Override
        public BigDecimal hitungPendapatanLunas(
                LocalDate tanggalAwal,
                LocalDate tanggalAkhir) {

            jumlahPanggilanPendapatan++;

            this.tanggalAwalTerakhir = tanggalAwal;
            this.tanggalAkhirTerakhir = tanggalAkhir;

            return pendapatan;
        }

        @Override
        public List<MenuTerlaris> cariMenuTerlaris(
                LocalDate tanggalAwal,
                LocalDate tanggalAkhir) {

            jumlahPanggilanMenuTerlaris++;

            this.tanggalAwalTerakhir = tanggalAwal;
            this.tanggalAkhirTerakhir = tanggalAkhir;

            return dataMenuTerlaris;
        }
    }
}
