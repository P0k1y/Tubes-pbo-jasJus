package id.pbo.resjus;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import id.pbo.resjus.config.DbConnection;
import id.pbo.resjus.model.DetailPesanan;
import id.pbo.resjus.model.Kasir;
import id.pbo.resjus.model.MenuItem;
import id.pbo.resjus.model.MetodePembayaran;
import id.pbo.resjus.model.PembayaranNonTunai;
import id.pbo.resjus.model.PembayaranTunai;
import id.pbo.resjus.model.Pesanan;
import id.pbo.resjus.model.TipePesanan;
import id.pbo.resjus.repository.KoneksiDatabase;
import id.pbo.resjus.repository.MenuRepositoryDatabase;
import id.pbo.resjus.repository.PembayaranRepository.HasilSimpan;
import id.pbo.resjus.repository.PembayaranRepositoryDatabase;
import id.pbo.resjus.repository.PenggunaRepositoryJdbc;

/**
 * Pengujian integrasi terhadap database MySQL nyata (`config.properties`).
 * Dilewati otomatis jika `config.properties` atau MySQL tidak tersedia.
 * Semua data uji memakai tanggal jauh (2099-12-31) dan dibersihkan kembali di `finally`.
 */
class PembayaranDatabaseIntegrationTest {

    private static final LocalDate TANGGAL_UJI = LocalDate.of(2099, 12, 31);
    private static final LocalDateTime WAKTU_UJI = TANGGAL_UJI.atTime(10, 0);

    private static boolean dbTersedia;

    @BeforeAll
    static void cekDatabase() {
        if (!Files.exists(Path.of("config.properties"))) {
            dbTersedia = false;
            return;
        }
        try (Connection c = DbConnection.getConnection()) {
            dbTersedia = c.isValid(2);
        } catch (Exception e) {
            dbTersedia = false;
        }
    }

    private Kasir ambilKasirNyata() {
        var pengguna = new PenggunaRepositoryJdbc(new KoneksiDatabase()).cariByUsername("kasir");
        Assumptions.assumeTrue(pengguna instanceof Kasir, "Akun kasir tidak tersedia di DB.");
        return (Kasir) pengguna;
    }

    private MenuItem ambilMenuDenganStok(int minimalStok) {
        return new MenuRepositoryDatabase().semuaMenu().stream()
                .filter(m -> m.getStok() >= minimalStok)
                .findFirst()
                .orElse(null);
    }

    @Test
    void transaksiAtomikSimpanDanRollbackStokTerverifikasiDiMySql() throws Exception {
        Assumptions.assumeTrue(dbTersedia, "Database MySQL tidak tersedia.");
        Kasir kasir = ambilKasirNyata();
        MenuItem menu = ambilMenuDenganStok(2);
        Assumptions.assumeTrue(menu != null, "Tidak ada menu dengan stok >= 2.");

        int stokAwal = menu.getStok();
        List<Integer> idPesananDibuat = new ArrayList<>();
        PembayaranRepositoryDatabase repo = new PembayaranRepositoryDatabase(new KoneksiDatabase());

        try {
            Pesanan pesanan = new Pesanan(
                    kasir, TipePesanan.DINE_IN, "T1", WAKTU_UJI,
                    List.of(new DetailPesanan(menu, 2, "uji integrasi")));
            PembayaranTunai tunai = new PembayaranTunai(
                    menu.getHarga().multiply(BigDecimal.valueOf(2)).add(new BigDecimal("5000")));
            tunai.hitungTagihan(pesanan.hitungSubtotal(), BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO);
            tunai.setWaktuBayar(WAKTU_UJI);
            assertTrue(tunai.prosesPembayaran());

            HasilSimpan hasil = repo.simpan(pesanan, tunai);
            idPesananDibuat.add(hasil.idPesanan());
            assertEquals(1, hasil.nomorAntrean());

            // Stok di DB benar-benar berkurang 2.
            assertEquals(stokAwal - 2, bacaStokDb(menu.getIdMenu()));

            // Paksa gagal stok di DB (permintaan > stok saat ini di DB).
            MenuItem menuStokBesar = new MenuItem(
                    menu.getIdMenu(), menu.getKodeMenu(), menu.getNama(),
                    menu.getKategori(), menu.getHarga(), stokAwal + 10, true);
            Pesanan pesananGagal = new Pesanan(
                    kasir, TipePesanan.TAKEAWAY, null, WAKTU_UJI,
                    List.of(new DetailPesanan(menuStokBesar, stokAwal + 5, "uji rollback")));
            PembayaranNonTunai qris = new PembayaranNonTunai(
                    MetodePembayaran.QRIS, "UJI-ROLLBACK", true);
            qris.hitungTagihan(
                    pesananGagal.hitungSubtotal(), BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO);
            qris.setWaktuBayar(WAKTU_UJI);
            assertTrue(qris.prosesPembayaran());

            assertThrows(IllegalStateException.class, () -> repo.simpan(pesananGagal, qris));

            // Tidak ada pesanan tambahan tersimpan & stok tetap stokAwal - 2.
            assertEquals(1, hitungPesananPadaTanggal(TANGGAL_UJI));
            assertEquals(stokAwal - 2, bacaStokDb(menu.getIdMenu()));
        } finally {
            bersihkanDataUji(idPesananDibuat, menu.getIdMenu(), stokAwal);
        }
    }

    @Test
    void konkurensiLimaTransaksiMenghasilkanNomorAntreanUnik() throws Exception {
        Assumptions.assumeTrue(dbTersedia, "Database MySQL tidak tersedia.");
        Kasir kasir = ambilKasirNyata();
        int jumlahThread = 5;
        MenuItem menu = ambilMenuDenganStok(jumlahThread);
        Assumptions.assumeTrue(menu != null, "Tidak ada menu dengan stok >= 5.");

        int stokAwal = menu.getStok();
        List<Integer> idPesananDibuat = Collections.synchronizedList(new ArrayList<>());
        Set<Integer> nomorAntrean = Collections.synchronizedSet(new HashSet<>());
        PembayaranRepositoryDatabase repo = new PembayaranRepositoryDatabase(new KoneksiDatabase());

        ExecutorService pool = Executors.newFixedThreadPool(jumlahThread);
        CountDownLatch mulaiBersamaan = new CountDownLatch(1);
        List<Future<HasilSimpan>> futures = new ArrayList<>();

        try {
            for (int i = 0; i < jumlahThread; i++) {
                final int idx = i;
                futures.add(pool.submit(() -> {
                    MenuItem salinan = new MenuItem(
                            menu.getIdMenu(), menu.getKodeMenu(), menu.getNama(),
                            menu.getKategori(), menu.getHarga(), stokAwal, true);
                    Pesanan pesanan = new Pesanan(
                            kasir, TipePesanan.TAKEAWAY, null, WAKTU_UJI,
                            List.of(new DetailPesanan(salinan, 1, "uji konkuren " + idx)));
                    PembayaranNonTunai qris = new PembayaranNonTunai(
                            MetodePembayaran.QRIS, "UJI-K-" + idx, true);
                    qris.hitungTagihan(
                            pesanan.hitungSubtotal(), BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO);
                    qris.setWaktuBayar(WAKTU_UJI);
                    assertTrue(qris.prosesPembayaran());

                    mulaiBersamaan.await();
                    HasilSimpan hasil = repo.simpan(pesanan, qris);
                    idPesananDibuat.add(hasil.idPesanan());
                    nomorAntrean.add(hasil.nomorAntrean());
                    return hasil;
                }));
            }

            mulaiBersamaan.countDown();
            for (Future<HasilSimpan> f : futures) {
                f.get();
            }

            assertEquals(jumlahThread, nomorAntrean.size());
            assertEquals(Set.of(1, 2, 3, 4, 5), nomorAntrean);
            assertEquals(stokAwal - jumlahThread, bacaStokDb(menu.getIdMenu()));
        } finally {
            pool.shutdownNow();
            bersihkanDataUji(idPesananDibuat, menu.getIdMenu(), stokAwal);
        }
    }

    private static int bacaStokDb(int idMenu) throws Exception {
        try (Connection c = DbConnection.getConnection();
                PreparedStatement ps = c.prepareStatement("SELECT stok FROM menu WHERE id_menu = ?")) {
            ps.setInt(1, idMenu);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    private static int hitungPesananPadaTanggal(LocalDate tanggal) throws Exception {
        try (Connection c = DbConnection.getConnection();
                PreparedStatement ps = c.prepareStatement(
                        "SELECT COUNT(*) FROM pesanan WHERE tanggal_antrean = ?")) {
            ps.setDate(1, java.sql.Date.valueOf(tanggal));
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    private static void bersihkanDataUji(
            List<Integer> idPesananDibuat, int idMenu, int stokAwal) throws Exception {
        try (Connection c = DbConnection.getConnection()) {
            for (Integer id : idPesananDibuat) {
                try (PreparedStatement ps = c.prepareStatement(
                        "DELETE FROM pembayaran WHERE id_pesanan = ?")) {
                    ps.setInt(1, id);
                    ps.executeUpdate();
                }
                try (PreparedStatement ps = c.prepareStatement(
                        "DELETE FROM detail_pesanan WHERE id_pesanan = ?")) {
                    ps.setInt(1, id);
                    ps.executeUpdate();
                }
                try (PreparedStatement ps = c.prepareStatement(
                        "DELETE FROM pesanan WHERE id_pesanan = ?")) {
                    ps.setInt(1, id);
                    ps.executeUpdate();
                }
            }
            try (PreparedStatement ps = c.prepareStatement(
                    "UPDATE menu SET stok = ? WHERE id_menu = ?")) {
                ps.setInt(1, stokAwal);
                ps.setInt(2, idMenu);
                ps.executeUpdate();
            }
        }
    }
}
