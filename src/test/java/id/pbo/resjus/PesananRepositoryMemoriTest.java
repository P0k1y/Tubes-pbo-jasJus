package id.pbo.resjus;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;

import id.pbo.resjus.model.DetailPesanan;
import id.pbo.resjus.model.Kasir;
import id.pbo.resjus.model.KategoriMenu;
import id.pbo.resjus.model.Koki;
import id.pbo.resjus.model.MenuItem;
import id.pbo.resjus.model.Pesanan;
import id.pbo.resjus.model.StatusPesanan;
import id.pbo.resjus.model.TipePesanan;
import id.pbo.resjus.repository.PesananRepositoryMemori;
import id.pbo.resjus.service.AntreanService;

class PesananRepositoryMemoriTest {

    private final KategoriMenu kategori = new KategoriMenu(1, "Minuman");
    private final Kasir kasir = new Kasir(2, "Budi", "kasir", "hash", true);
    private final Koki koki = new Koki(3, "Sari", "koki", "hash", true);

    private Pesanan buatPesanan(int id, StatusPesanan status, Integer antrean) {
        MenuItem jus = new MenuItem(1, "J001", "Jus Jeruk", kategori,
                new BigDecimal("10000"), 10, true);
        LocalDateTime waktuPesan = LocalDateTime.of(2026, 12, 30, 14, 0);
        List<DetailPesanan> detail = List.of(new DetailPesanan(jus, 1, null));
        if (status == StatusPesanan.DRAFT) {
            return new Pesanan(
                    id, kasir, TipePesanan.DINE_IN, "1", waktuPesan, detail);
        }
        return Pesanan.dariDatabase(
                id,
                kasir,
                TipePesanan.DINE_IN,
                "1",
                waktuPesan,
                detail,
                null,
                status,
                antrean,
                LocalDate.of(2026, 12, 30));
    }

    @Test
    void perbaruiStatusValidBenarBenarMemperbaruiStatusObjekTersimpan() {
        PesananRepositoryMemori repo = new PesananRepositoryMemori();
        Pesanan pesanan = buatPesanan(10, StatusPesanan.DIPROSES, 1);
        repo.tambah(pesanan);

        repo.perbaruiStatus(10, StatusPesanan.SIAP, koki.getIdPengguna());
        assertEquals(StatusPesanan.SIAP, pesanan.getStatus());
        assertEquals(1, repo.cariAntreanAktif().size());
        assertEquals(StatusPesanan.SIAP, repo.cariAntreanAktif().get(0).getStatus());

        repo.perbaruiStatus(10, StatusPesanan.SELESAI, null);
        assertEquals(StatusPesanan.SELESAI, pesanan.getStatus());
        assertTrue(repo.cariAntreanAktif().isEmpty());
    }

    @Test
    void perbaruiStatusTransisiTidakValidDitolak() {
        PesananRepositoryMemori repo = new PesananRepositoryMemori();
        Pesanan diproses = buatPesanan(1, StatusPesanan.DIPROSES, 1);
        Pesanan siap = buatPesanan(2, StatusPesanan.SIAP, 2);
        Pesanan selesai = buatPesanan(3, StatusPesanan.SELESAI, 3);
        Pesanan draft = buatPesanan(4, StatusPesanan.DRAFT, null);
        Pesanan batal = buatPesanan(5, StatusPesanan.DIBATALKAN, 5);
        repo.tambah(diproses);
        repo.tambah(siap);
        repo.tambah(selesai);
        repo.tambah(draft);
        repo.tambah(batal);

        // Transisi loncat atau mundur harus ditolak.
        assertThrows(IllegalStateException.class,
                () -> repo.perbaruiStatus(1, StatusPesanan.SELESAI, null));
        assertThrows(IllegalStateException.class,
                () -> repo.perbaruiStatus(2, StatusPesanan.SIAP, 3));
        assertThrows(IllegalStateException.class,
                () -> repo.perbaruiStatus(3, StatusPesanan.SIAP, 3));
        assertThrows(IllegalStateException.class,
                () -> repo.perbaruiStatus(4, StatusPesanan.SIAP, 3));
        assertThrows(IllegalStateException.class,
                () -> repo.perbaruiStatus(5, StatusPesanan.SIAP, 3));

        // Status tujuan yang tidak diizinkan untuk alur antrean.
        assertThrows(IllegalArgumentException.class,
                () -> repo.perbaruiStatus(1, StatusPesanan.DIPROSES, null));
        assertThrows(IllegalArgumentException.class,
                () -> repo.perbaruiStatus(1, StatusPesanan.DRAFT, null));
        assertThrows(IllegalArgumentException.class,
                () -> repo.perbaruiStatus(1, StatusPesanan.DIBATALKAN, null));

        // ID pesanan tidak ditemukan.
        assertThrows(IllegalArgumentException.class,
                () -> repo.perbaruiStatus(999, StatusPesanan.SIAP, 3));

        // Pastikan status objek awal tidak berubah.
        assertEquals(StatusPesanan.DIPROSES, diproses.getStatus());
        assertEquals(StatusPesanan.SIAP, siap.getStatus());
        assertEquals(StatusPesanan.SELESAI, selesai.getStatus());
    }

    @Test
    void integrasiAntreanServiceTidakMengubahStatusDuaKali() {
        PesananRepositoryMemori repo = new PesananRepositoryMemori();
        Pesanan pesanan = buatPesanan(20, StatusPesanan.DIPROSES, 1);
        repo.tambah(pesanan);
        AntreanService service = new AntreanService(repo);

        service.tandaiSiap(pesanan, koki);
        assertEquals(StatusPesanan.SIAP, pesanan.getStatus());

        service.serahkanPesanan(pesanan, kasir);
        assertEquals(StatusPesanan.SELESAI, pesanan.getStatus());
        assertTrue(repo.cariAntreanAktif().isEmpty());
    }
}
