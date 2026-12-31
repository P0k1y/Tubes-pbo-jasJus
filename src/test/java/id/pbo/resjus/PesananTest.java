package id.pbo.resjus;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;

import id.pbo.resjus.model.DetailPesanan;
import id.pbo.resjus.model.Kasir;
import id.pbo.resjus.model.KategoriMenu;
import id.pbo.resjus.model.MenuItem;
import id.pbo.resjus.model.Pesanan;
import id.pbo.resjus.model.StatusPesanan;
import id.pbo.resjus.model.TipePesanan;

class PesananTest {
    private final Kasir kasir = new Kasir(1, "Kasir", "kasir", "hash", true);
    private final MenuItem menu = new MenuItem(
            1, "M001", "Jus", new KategoriMenu(1, "Minuman"),
            new BigDecimal("10000.00"), 10, true);

    @Test
    void nomorMejaDibatasiSesuaiVarchar() {
        assertThrows(IllegalArgumentException.class,
                () -> buatPesanan("m".repeat(256), null));

        assertEquals("m".repeat(255), buatPesanan("m".repeat(255), null).getNomorMeja());
    }

    @Test
    void catatanPesananDanItemDibatasiBerdasarkanByteText() {
        String melebihiText = "é".repeat(32_768);
        Pesanan pesanan = buatPesanan("1", "catatan awal");
        DetailPesanan detail = pesanan.getDetail().get(0);

        assertThrows(IllegalArgumentException.class, () -> pesanan.setCatatan(melebihiText));
        assertThrows(IllegalArgumentException.class, () -> detail.setCatatan(melebihiText));

        assertEquals("catatan awal", pesanan.getCatatan());
        assertEquals("catatan awal", detail.getCatatan());
    }

    @Test
    void teksTextYangTepatDalamBatasByteDiterima() {
        String batasText = "é".repeat(32_767);

        assertEquals(batasText, buatPesanan("1", batasText).getCatatan());
    }

    @Test
    void konstruktorKeranjangTetapDraftTanpaNomorAntrean() {
        Pesanan draft = buatPesanan("1", null);

        assertEquals(0, draft.getIdPesanan());
        assertEquals(StatusPesanan.DRAFT, draft.getStatus());
        assertNull(draft.getNomorAntrean());
        assertNull(draft.getTanggalAntrean());
    }

    @Test
    void dariDatabaseMemerlukanIdDanDataAntreanValid() {
        assertThrows(IllegalArgumentException.class,
                () -> pesananTersimpan(0, 1, LocalDate.now(), StatusPesanan.DIPROSES));
        assertThrows(IllegalArgumentException.class,
                () -> pesananTersimpan(1, null, LocalDate.now(), StatusPesanan.DIPROSES));
        assertThrows(IllegalArgumentException.class,
                () -> pesananTersimpan(1, 0, LocalDate.now(), StatusPesanan.DIPROSES));
        assertThrows(IllegalArgumentException.class,
                () -> pesananTersimpan(1, -1, LocalDate.now(), StatusPesanan.DIPROSES));
        assertThrows(IllegalArgumentException.class,
                () -> pesananTersimpan(1, 1, null, StatusPesanan.DIPROSES));
        assertThrows(IllegalArgumentException.class,
                () -> pesananTersimpan(1, 1, LocalDate.now(), null));
    }

    @Test
    void dariDatabaseMenerimaPesananTersimpanDanMenyamakanPresisiWaktu() {
        LocalDateTime waktu = LocalDateTime.of(2026, 12, 31, 10, 15, 20, 123_456_789);
        Pesanan tersimpan = Pesanan.dariDatabase(
                7,
                kasir,
                TipePesanan.DINE_IN,
                "1",
                waktu,
                List.of(new DetailPesanan(menu, 1, null)),
                null,
                StatusPesanan.DIPROSES,
                2,
                LocalDate.of(2026, 12, 31));

        assertEquals(7, tersimpan.getIdPesanan());
        assertEquals(2, tersimpan.getNomorAntrean());
        assertEquals(LocalDate.of(2026, 12, 31), tersimpan.getTanggalAntrean());
        assertEquals(123_456_000, tersimpan.getWaktuPesan().getNano());
    }

    @Test
    void detailDariDatabaseHarusMemilikiIdPositifTetapiSalinanDraftBolehIdNol() {
        DetailPesanan draft = new DetailPesanan(menu, 1, null);

        assertEquals(0, draft.salin().getIdDetail());
        assertThrows(IllegalArgumentException.class,
                () -> DetailPesanan.dariDatabase(0, menu, 1, new BigDecimal("10000"), null));
        assertThrows(IllegalArgumentException.class,
                () -> DetailPesanan.dariDatabase(-1, menu, 1, new BigDecimal("10000"), null));
    }

    private Pesanan buatPesanan(String nomorMeja, String catatan) {
        return new Pesanan(
                0,
                kasir,
                TipePesanan.DINE_IN,
                nomorMeja,
                LocalDateTime.now(),
                List.of(new DetailPesanan(menu, 1, catatan)),
                catatan);
    }

    private Pesanan pesananTersimpan(
            int id,
            Integer nomorAntrean,
            LocalDate tanggalAntrean,
            StatusPesanan status) {
        return Pesanan.dariDatabase(
                id,
                kasir,
                TipePesanan.DINE_IN,
                "1",
                LocalDateTime.now(),
                List.of(new DetailPesanan(menu, 1, null)),
                null,
                status,
                nomorAntrean,
                tanggalAntrean);
    }
}
