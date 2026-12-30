package id.pbo.resjus;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import id.pbo.resjus.model.DetailPesanan;
import id.pbo.resjus.model.Kasir;
import id.pbo.resjus.model.KategoriMenu;
import id.pbo.resjus.model.MenuItem;
import id.pbo.resjus.model.MetodePembayaran;
import id.pbo.resjus.model.Pembayaran;
import id.pbo.resjus.model.PembayaranNonTunai;
import id.pbo.resjus.model.PembayaranTunai;
import id.pbo.resjus.model.Pesanan;
import id.pbo.resjus.model.StatusPembayaran;
import id.pbo.resjus.model.StatusPesanan;
import id.pbo.resjus.model.TipePesanan;
import id.pbo.resjus.repository.PembayaranRepository;
import id.pbo.resjus.repository.PembayaranRepositoryMemori;
import id.pbo.resjus.service.PembayaranService;

class PembayaranServiceTest {
    private PembayaranService service;
    private PembayaranRepositoryMemori repository;
    private KategoriMenu kategori;
    private Kasir kasir;

    @BeforeEach
    void setUp() {
        repository = new PembayaranRepositoryMemori();
        service = new PembayaranService(repository);
        kategori = new KategoriMenu(1, "Minuman");
        kasir = new Kasir(2, "Budi", "kasir", "hash", true);
    }

    private MenuItem buatMenu(int id, String kode, String nama, String harga, int stok) {
        return new MenuItem(id, kode, nama, kategori, new BigDecimal(harga), stok, true);
    }

    private Pesanan buatPesanan(TipePesanan tipe, String nomorMeja) {
        MenuItem menu = buatMenu(1, "J001", "Jus Jeruk", "10000", 10);
        return new Pesanan(
                kasir,
                tipe,
                nomorMeja,
                LocalDateTime.now(),
                List.of(new DetailPesanan(menu, 2, null)));
    }

    @Test
    void pembayaranTunaiBerhasilMenghitungKembalianDanMengurangiStok() {
        Pesanan pesanan = buatPesanan(TipePesanan.DINE_IN, "12");
        PembayaranTunai tunai = new PembayaranTunai(new BigDecimal("25000"));

        Pembayaran hasil = service.prosesPembayaran(
                pesanan,
                tunai,
                new BigDecimal("10"),
                new BigDecimal("1000"),
                BigDecimal.ZERO);

        assertSame(tunai, hasil);
        assertTrue(hasil.isBerhasil());
        assertEquals(StatusPembayaran.LUNAS, hasil.getStatus());
        assertEquals("TUNAI", hasil.getNamaMetode());
        assertEquals(0, hasil.getDiskonNominal().compareTo(new BigDecimal("2000")));
        assertEquals(0, hasil.getTotalTagihan().compareTo(new BigDecimal("19000")));
        assertEquals(0, hasil.getKembalian().compareTo(new BigDecimal("6000")));
        assertEquals(StatusPesanan.DIPROSES, pesanan.getStatus());
        assertEquals(1, pesanan.getNomorAntrean());
        assertSame(hasil, pesanan.getPembayaran());
        assertEquals(8, pesanan.getDetail().get(0).getMenu().getStok());
        assertEquals(1, repository.semuaPembayaran().size());
        assertEquals(1, repository.semuaPesanan().size());
    }

    @Test
    void pembayaranTunaiKurangDariTotalDitolakTanpaMengubahPesananDanStok() {
        Pesanan pesanan = buatPesanan(TipePesanan.DINE_IN, null);
        PembayaranTunai tunai = new PembayaranTunai(new BigDecimal("19000"));

        assertThrows(IllegalArgumentException.class,
                () -> service.prosesPembayaran(
                        pesanan, tunai, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO));

        assertFalse(tunai.isBerhasil());
        assertEquals(StatusPembayaran.GAGAL, tunai.getStatus());
        assertEquals(StatusPesanan.DRAFT, pesanan.getStatus());
        assertNull(pesanan.getNomorAntrean());
        assertNull(pesanan.getPembayaran());
        assertEquals(10, pesanan.getDetail().get(0).getMenu().getStok());
        assertEquals(0, repository.semuaPembayaran().size());
    }

    @Test
    void pembayaranNonTunaiDikonfirmasiBerhasilDanTidakMemakaiUangDiterima() {
        Pesanan pesanan = buatPesanan(TipePesanan.DINE_IN, "5");
        PembayaranNonTunai qris = new PembayaranNonTunai(
                MetodePembayaran.QRIS, "QR-REF-001", true);

        Pembayaran hasil = service.prosesPembayaran(
                pesanan, qris, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO);

        assertEquals("QRIS", hasil.getNamaMetode());
        assertEquals("QR-REF-001", hasil.getKodeReferensi());
        assertNull(hasil.getUangDiterima());
        assertNull(hasil.getKembalian());
        assertEquals(StatusPembayaran.LUNAS, hasil.getStatus());
        assertEquals(StatusPesanan.DIPROSES, pesanan.getStatus());
    }

    @Test
    void pembayaranNonTunaiBelumDikonfirmasiDitolakTanpaMengubahData() {
        Pesanan pesanan = buatPesanan(TipePesanan.DINE_IN, "5");
        PembayaranNonTunai transfer = new PembayaranNonTunai(
                MetodePembayaran.TRANSFER, "TRF-001", false);

        assertThrows(IllegalArgumentException.class,
                () -> service.prosesPembayaran(
                        pesanan, transfer, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO));

        assertFalse(transfer.isBerhasil());
        assertEquals(StatusPembayaran.GAGAL, transfer.getStatus());
        assertEquals(StatusPesanan.DRAFT, pesanan.getStatus());
        assertEquals(10, pesanan.getDetail().get(0).getMenu().getStok());
        assertEquals(0, repository.semuaPembayaran().size());
    }

    @Test
    void pembayaranNonTunaiMenolakMetodeTunai() {
        assertThrows(IllegalArgumentException.class,
                () -> new PembayaranNonTunai(MetodePembayaran.TUNAI, null, true));
    }

    @Test
    void diskonDiLuarRentangDitolak() {
        Pesanan pesanan = buatPesanan(TipePesanan.DINE_IN, "1");
        PembayaranTunai tunai = new PembayaranTunai(new BigDecimal("30000"));

        assertThrows(IllegalArgumentException.class,
                () -> service.prosesPembayaran(
                        pesanan, tunai, new BigDecimal("101"), BigDecimal.ZERO, BigDecimal.ZERO));
        assertThrows(IllegalArgumentException.class,
                () -> service.prosesPembayaran(
                        pesanan, tunai, new BigDecimal("-1"), BigDecimal.ZERO, BigDecimal.ZERO));
        assertEquals(StatusPesanan.DRAFT, pesanan.getStatus());
    }

    @Test
    void takeawayTidakDikenakanServiceCharge() {
        Pesanan pesanan = buatPesanan(TipePesanan.TAKEAWAY, "99");
        assertNull(pesanan.getNomorMeja());

        PembayaranTunai tunai = new PembayaranTunai(new BigDecimal("20000"));
        Pembayaran hasil = service.prosesPembayaran(
                pesanan,
                tunai,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                new BigDecimal("5000"));

        assertEquals(0, hasil.getServiceCharge().compareTo(BigDecimal.ZERO));
        assertEquals(0, hasil.getTotalTagihan().compareTo(new BigDecimal("20000")));
        assertEquals(0, hasil.getKembalian().compareTo(BigDecimal.ZERO));
    }

    @Test
    void dineInBolehTanpaNomorMeja() {
        Pesanan pesanan = buatPesanan(TipePesanan.DINE_IN, "   ");
        assertNull(pesanan.getNomorMeja());
    }

    @Test
    void duaPembayaranBerturutTurutMendapatNomorAntreanBerurutan() {
        Pesanan p1 = buatPesanan(TipePesanan.DINE_IN, "1");
        Pesanan p2 = buatPesanan(TipePesanan.TAKEAWAY, null);

        service.prosesPembayaran(
                p1, new PembayaranTunai(new BigDecimal("20000")),
                BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO);
        service.prosesPembayaran(
                p2, new PembayaranNonTunai(MetodePembayaran.TRANSFER, "TRF-2", true),
                BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO);

        assertEquals(1, p1.getNomorAntrean());
        assertEquals(2, p2.getNomorAntrean());
    }

    @Test
    void gagalSimpanRepositoryTidakMengubahStatusPesananMaupunStok() {
        PembayaranRepository gagalRepo = (p, pb) -> {
            throw new IllegalStateException("Simulasi gagal DB");
        };
        PembayaranService serviceGagal = new PembayaranService(gagalRepo);
        Pesanan pesanan = buatPesanan(TipePesanan.DINE_IN, "3");
        PembayaranTunai tunai = new PembayaranTunai(new BigDecimal("25000"));

        assertThrows(IllegalStateException.class,
                () -> serviceGagal.prosesPembayaran(
                        pesanan, tunai, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO));

        assertFalse(tunai.isBerhasil());
        assertEquals(StatusPembayaran.GAGAL, tunai.getStatus());
        assertEquals(StatusPesanan.DRAFT, pesanan.getStatus());
        assertNull(pesanan.getNomorAntrean());
        assertNull(pesanan.getPembayaran());
        assertEquals(10, pesanan.getDetail().get(0).getMenu().getStok());
    }

    @Test
    void stokAgregatItemDuplikatDalamSatuPesananDitolakJikaKurang() {
        MenuItem jus = buatMenu(1, "J001", "Jus Mangga", "12000", 3);
        Pesanan pesanan = new Pesanan(
                kasir,
                TipePesanan.DINE_IN,
                null,
                LocalDateTime.now(),
                List.of(
                        new DetailPesanan(jus, 2, null),
                        new DetailPesanan(jus, 2, "tanpa gula")));

        assertThrows(IllegalArgumentException.class,
                () -> service.prosesPembayaran(
                        pesanan,
                        new PembayaranTunai(new BigDecimal("60000")),
                        BigDecimal.ZERO,
                        BigDecimal.ZERO,
                        BigDecimal.ZERO));

        assertEquals(StatusPesanan.DRAFT, pesanan.getStatus());
        assertEquals(3, jus.getStok());
    }

    @Test
    void operasiKeranjangDanPerubahanJumlahBerjalan() {
        MenuItem jus = buatMenu(1, "J001", "Jus Alpukat", "15000", 5);
        MenuItem teh = buatMenu(2, "T001", "Es Teh", "5000", 10);
        Pesanan pesanan = new Pesanan(
                kasir,
                TipePesanan.DINE_IN,
                "4",
                LocalDateTime.now(),
                List.of(new DetailPesanan(jus, 1, null)));

        pesanan.tambahItem(teh, 2, "manis");
        assertEquals(2, pesanan.getDetail().size());
        assertEquals(0, pesanan.hitungSubtotal().compareTo(new BigDecimal("25000")));

        pesanan.tambahItem(jus, 1, "sedikit es");
        assertEquals(2, pesanan.getDetail().get(0).getJumlah());
        assertEquals(0, pesanan.hitungSubtotal().compareTo(new BigDecimal("40000")));

        pesanan.hapusItem(2);
        assertEquals(1, pesanan.getDetail().size());
        assertEquals(0, pesanan.hitungSubtotal().compareTo(new BigDecimal("30000")));

        pesanan.batalkan();
        assertEquals(StatusPesanan.DIBATALKAN, pesanan.getStatus());
    }

    @Test
    void kasirTidakAktifDitolakSaatMemprosesPembayaran() {
        Kasir kasirNonaktif = new Kasir(9, "Nonaktif", "kasir9", "hash", false);
        MenuItem menu = buatMenu(1, "J001", "Jus Jeruk", "10000", 5);
        Pesanan pesanan = new Pesanan(
                kasirNonaktif,
                TipePesanan.TAKEAWAY,
                null,
                LocalDateTime.now(),
                List.of(new DetailPesanan(menu, 1, null)));

        assertThrows(SecurityException.class,
                () -> service.prosesPembayaran(
                        pesanan,
                        new PembayaranTunai(new BigDecimal("10000")),
                        BigDecimal.ZERO,
                        BigDecimal.ZERO,
                        BigDecimal.ZERO));
        assertEquals(StatusPesanan.DRAFT, pesanan.getStatus());
        assertEquals(5, menu.getStok());
    }
}
