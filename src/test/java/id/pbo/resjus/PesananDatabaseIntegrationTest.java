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
import java.util.List;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import id.pbo.resjus.config.DbConnection;
import id.pbo.resjus.model.DetailPesanan;
import id.pbo.resjus.model.Kasir;
import id.pbo.resjus.model.Koki;
import id.pbo.resjus.model.MenuItem;
import id.pbo.resjus.model.PembayaranTunai;
import id.pbo.resjus.model.Pesanan;
import id.pbo.resjus.model.StatusPesanan;
import id.pbo.resjus.model.TipePesanan;
import id.pbo.resjus.repository.KoneksiDatabase;
import id.pbo.resjus.repository.MenuRepositoryDatabase;
import id.pbo.resjus.repository.PembayaranRepository.HasilSimpan;
import id.pbo.resjus.repository.PembayaranRepositoryDatabase;
import id.pbo.resjus.repository.PenggunaRepositoryJdbc;
import id.pbo.resjus.repository.PesananRepositoryDatabase;
import id.pbo.resjus.service.AntreanService;

/**
 * Pengujian integrasi `PesananRepositoryDatabase` dan `AntreanService`
 * terhadap database MySQL nyata (`config.properties`).
 * Dilewati otomatis jika `config.properties` atau MySQL tidak tersedia.
 */
class PesananDatabaseIntegrationTest {

    private static final LocalDate TANGGAL_UJI = LocalDate.of(2099, 12, 30);
    private static final LocalDateTime WAKTU_UJI = TANGGAL_UJI.atTime(9, 0);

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

    @Test
    void alurAntreanDatabaseDiprosesSiapSelesaiBesertaOtorisasiPeran() throws Exception {
        Assumptions.assumeTrue(dbTersedia, "Database MySQL tidak tersedia.");

        PenggunaRepositoryJdbc penggunaRepo = new PenggunaRepositoryJdbc(new KoneksiDatabase());
        var pKasir = penggunaRepo.cariByUsername("kasir");
        var pKoki = penggunaRepo.cariByUsername("koki");
        Assumptions.assumeTrue(pKasir instanceof Kasir && pKoki instanceof Koki,
                "Akun kasir dan koki diperlukan di DB.");
        Kasir kasir = (Kasir) pKasir;
        Koki koki = (Koki) pKoki;

        MenuItem menu = new MenuRepositoryDatabase().semuaMenu().stream()
                .filter(m -> m.getStok() >= 1)
                .findFirst()
                .orElse(null);
        Assumptions.assumeTrue(menu != null, "Tidak ada menu dengan stok >= 1.");

        int stokAwal = menu.getStok();
        Integer idPesanan = null;
        KoneksiDatabase koneksi = new KoneksiDatabase();
        PembayaranRepositoryDatabase bayarRepo = new PembayaranRepositoryDatabase(koneksi);
        PesananRepositoryDatabase pesananRepo = new PesananRepositoryDatabase(koneksi);
        AntreanService antreanService = new AntreanService(pesananRepo);

        try {
            Pesanan draft = new Pesanan(
                    kasir, TipePesanan.DINE_IN, "A1", WAKTU_UJI,
                    List.of(new DetailPesanan(menu, 1, "uji antrean db")));
            PembayaranTunai tunai = new PembayaranTunai(menu.getHarga());
            tunai.hitungTagihan(draft.hitungSubtotal(), BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO);
            tunai.setWaktuBayar(WAKTU_UJI);
            assertTrue(tunai.prosesPembayaran());

            HasilSimpan hasil = bayarRepo.simpan(draft, tunai);
            idPesanan = hasil.idPesanan();

            // Pastikan termuat di antrean aktif sebagai DIPROSES.
            final int idTarget = idPesanan;
            Pesanan aktif = antreanService.daftarAntrean().stream()
                    .filter(p -> p.getIdPesanan() == idTarget)
                    .findFirst()
                    .orElseThrow();
            assertEquals(StatusPesanan.DIPROSES, aktif.getStatus());

            // Kasir tidak boleh menandai SIAP.
            assertThrows(SecurityException.class, () -> antreanService.tandaiSiap(aktif, kasir));

            // Koki menandai SIAP -> terverifikasi di DB beserta id_koki.
            antreanService.tandaiSiap(aktif, koki);
            assertEquals("siap", bacaStatusDb(idPesanan));
            assertEquals(koki.getIdPengguna(), bacaIdKokiDb(idPesanan));

            // Koki tidak boleh menyerahkan pesanan.
            assertThrows(SecurityException.class, () -> antreanService.serahkanPesanan(aktif, koki));

            // Kasir menyerahkan pesanan -> SELESAI & hilang dari antrean aktif.
            antreanService.serahkanPesanan(aktif, kasir);
            assertEquals("selesai", bacaStatusDb(idPesanan));
            assertTrue(antreanService.daftarAntrean().stream()
                    .noneMatch(p -> p.getIdPesanan() == idTarget));
        } finally {
            if (idPesanan != null) {
                try (Connection c = DbConnection.getConnection()) {
                    try (PreparedStatement ps = c.prepareStatement(
                            "DELETE FROM pembayaran WHERE id_pesanan = ?")) {
                        ps.setInt(1, idPesanan);
                        ps.executeUpdate();
                    }
                    try (PreparedStatement ps = c.prepareStatement(
                            "DELETE FROM detail_pesanan WHERE id_pesanan = ?")) {
                        ps.setInt(1, idPesanan);
                        ps.executeUpdate();
                    }
                    try (PreparedStatement ps = c.prepareStatement(
                            "DELETE FROM pesanan WHERE id_pesanan = ?")) {
                        ps.setInt(1, idPesanan);
                        ps.executeUpdate();
                    }
                    try (PreparedStatement ps = c.prepareStatement(
                            "UPDATE menu SET stok = ? WHERE id_menu = ?")) {
                        ps.setInt(1, stokAwal);
                        ps.setInt(2, menu.getIdMenu());
                        ps.executeUpdate();
                    }
                }
            }
        }
    }

    private static String bacaStatusDb(int idPesanan) throws Exception {
        try (Connection c = DbConnection.getConnection();
                PreparedStatement ps = c.prepareStatement(
                        "SELECT status_pesanan FROM pesanan WHERE id_pesanan = ?")) {
            ps.setInt(1, idPesanan);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getString(1);
            }
        }
    }

    private static int bacaIdKokiDb(int idPesanan) throws Exception {
        try (Connection c = DbConnection.getConnection();
                PreparedStatement ps = c.prepareStatement(
                        "SELECT id_koki FROM pesanan WHERE id_pesanan = ?")) {
            ps.setInt(1, idPesanan);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }
}
