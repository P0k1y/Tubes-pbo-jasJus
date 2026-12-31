package id.pbo.resjus;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import id.pbo.resjus.model.DetailPesanan;
import id.pbo.resjus.model.Kasir;
import id.pbo.resjus.model.KategoriMenu;
import id.pbo.resjus.model.MenuItem;
import id.pbo.resjus.model.MetodePembayaran;
import id.pbo.resjus.model.PembayaranNonTunai;
import id.pbo.resjus.model.PembayaranTunai;
import id.pbo.resjus.model.Pesanan;
import id.pbo.resjus.model.StatusPesanan;
import id.pbo.resjus.model.TipePesanan;
import id.pbo.resjus.repository.PembayaranRepository.HasilSimpan;
import id.pbo.resjus.repository.PembayaranRepositoryDatabase;
import id.pbo.resjus.repository.SumberKoneksi;

/**
 * Menguji alur transaksi SQL (INSERT pesanan -> INSERT detail_pesanan ->
 * UPDATE stok menu -> INSERT pembayaran -> COMMIT / ROLLBACK) tanpa MySQL nyata.
 */
class PembayaranRepositoryDatabaseTest {

    private static class FakeDbState {
        final List<String> sqlLog = new ArrayList<>();
        boolean autoCommit = true;
        boolean committed = false;
        boolean rolledBack = false;
        boolean dibuka = false;
        int stokUpdateCount = 1;
        final List<Timestamp> timestamps = new ArrayList<>();
        SQLException errorDetail = null;
        SQLException errorPembayaran = null;
        int nextAntrean = 3;
        int generatedPesananId = 41;
        int generatedPembayaranId = 88;
    }

    private static SumberKoneksi fakeSumber(FakeDbState state) {
        return () -> {
            state.dibuka = true;
            return (Connection) Proxy.newProxyInstance(
                    Connection.class.getClassLoader(),
                    new Class<?>[]{Connection.class},
                    (p, m, a) -> switch (m.getName()) {
                        case "setAutoCommit" -> {
                            state.autoCommit = (boolean) a[0];
                            yield null;
                        }
                        case "commit" -> {
                            state.committed = true;
                            yield null;
                        }
                        case "rollback" -> {
                            state.rolledBack = true;
                            yield null;
                        }
                        case "prepareStatement" -> {
                            String sql = (String) a[0];
                            state.sqlLog.add(sql);
                            yield fakeStatement(state, sql);
                        }
                        case "close" -> null;
                        default -> throw new UnsupportedOperationException(m.getName());
                    });
        };
    }

    private static PreparedStatement fakeStatement(FakeDbState state, String sql) {
        return (PreparedStatement) Proxy.newProxyInstance(
                PreparedStatement.class.getClassLoader(),
                new Class<?>[]{PreparedStatement.class},
                (p, m, a) -> switch (m.getName()) {
                    case "setTimestamp" -> {
                        state.timestamps.add((Timestamp) a[1]);
                        yield null;
                    }
                    case "setInt", "setString", "setBigDecimal",
                            "setDate", "setNull", "close" -> null;
                    case "executeQuery" -> fakeIntResult(state.nextAntrean);
                    case "executeUpdate" -> {
                        if (sql.startsWith("INSERT INTO detail_pesanan") && state.errorDetail != null) {
                            throw state.errorDetail;
                        }
                        if (sql.startsWith("INSERT INTO pembayaran") && state.errorPembayaran != null) {
                            throw state.errorPembayaran;
                        }
                        if (sql.startsWith("UPDATE menu")) {
                            yield state.stokUpdateCount;
                        }
                        yield 1;
                    }
                    case "getGeneratedKeys" -> {
                        int id = sql.startsWith("INSERT INTO pesanan")
                                ? state.generatedPesananId
                                : state.generatedPembayaranId;
                        yield fakeIntResult(id);
                    }
                    default -> throw new UnsupportedOperationException(m.getName());
                });
    }

    private static ResultSet fakeIntResult(int value) {
        boolean[] sudahDibaca = {false};
        return (ResultSet) Proxy.newProxyInstance(
                ResultSet.class.getClassLoader(),
                new Class<?>[]{ResultSet.class},
                (p, m, a) -> switch (m.getName()) {
                    case "next" -> {
                        if (sudahDibaca[0]) {
                            yield false;
                        }
                        sudahDibaca[0] = true;
                        yield true;
                    }
                    case "getInt" -> value;
                    case "close" -> null;
                    default -> throw new UnsupportedOperationException(m.getName());
                });
    }

    private static Pesanan buatPesanan(Kasir kasir) {
        KategoriMenu kategori = new KategoriMenu(1, "Minuman");
        MenuItem menu = new MenuItem(
                10, "J010", "Jus Alpukat", kategori, new BigDecimal("15000"), 5, true);
        return new Pesanan(
                kasir,
                TipePesanan.DINE_IN,
                "7",
                LocalDateTime.of(2026, 12, 27, 13, 30, 0, 123_456_789),
                List.of(new DetailPesanan(menu, 2, "sedikit es")));
    }

    @Test
    void transaksiSuksesMenyimpanSemuaTabelDanCommit() {
        FakeDbState state = new FakeDbState();
        PembayaranRepositoryDatabase repo = new PembayaranRepositoryDatabase(fakeSumber(state));
        Pesanan pesanan = buatPesanan(new Kasir(2, "Budi", "kasir", "hash", true));
        PembayaranTunai tunai = new PembayaranTunai(new BigDecimal("50000"));
        tunai.hitungTagihan(pesanan.hitungSubtotal(), BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO);
        assertTrue(tunai.prosesPembayaran());

        HasilSimpan hasil = repo.simpan(pesanan, tunai);

        assertEquals(41, hasil.idPesanan());
        assertEquals(88, hasil.idPembayaran());
        assertEquals(3, hasil.nomorAntrean());
        assertTrue(state.committed);
        assertFalse(state.rolledBack);
        assertTrue(state.autoCommit);
        assertEquals(5, state.sqlLog.size());
        assertTrue(state.sqlLog.get(0).contains("MAX(nomor_antrean)"));
        assertTrue(state.sqlLog.get(1).startsWith("INSERT INTO pesanan"));
        assertTrue(state.sqlLog.get(1).contains("'diproses'"));
        assertTrue(state.sqlLog.get(2).startsWith("INSERT INTO detail_pesanan"));
        assertTrue(state.sqlLog.get(3).startsWith("UPDATE menu SET stok = stok - ?"));
        assertTrue(state.sqlLog.get(4).startsWith("INSERT INTO pembayaran"));
        assertTrue(state.sqlLog.get(4).contains("'lunas'"));
        assertEquals(2, state.timestamps.size());
        for (Timestamp timestamp : state.timestamps) {
            assertNotNull(timestamp);
            assertEquals(0, timestamp.getNanos() % 1_000);
        }
        assertEquals(123_456_000, state.timestamps.get(0).getNanos());

        // Repository tidak mengubah objek memori sebelum service menerapkan hasil commit.
        assertEquals(StatusPesanan.DRAFT, pesanan.getStatus());
        assertNull(pesanan.getNomorAntrean());
        assertEquals(5, pesanan.getDetail().get(0).getMenu().getStok());
    }

    @Test
    void pembayaranLunasTanpaWaktuTetapMenyimpanDatetimeNotNull() {
        FakeDbState state = new FakeDbState();
        PembayaranRepositoryDatabase repo = new PembayaranRepositoryDatabase(fakeSumber(state));
        Pesanan pesanan = buatPesanan(new Kasir(2, "Budi", "kasir", "hash", true));
        PembayaranTunai tunai = new PembayaranTunai(new BigDecimal("50000"));
        tunai.hitungTagihan(pesanan.hitungSubtotal(), BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO);
        assertTrue(tunai.prosesPembayaran());
        tunai.setWaktuBayar(null);

        repo.simpan(pesanan, tunai);

        assertEquals(2, state.timestamps.size());
        assertNotNull(state.timestamps.get(1));
        assertEquals(0, state.timestamps.get(1).getNanos() % 1_000);
    }

    @Test
    void stokTidakCukupMemicuRollback() {
        FakeDbState state = new FakeDbState();
        state.stokUpdateCount = 0;
        PembayaranRepositoryDatabase repo = new PembayaranRepositoryDatabase(fakeSumber(state));
        Pesanan pesanan = buatPesanan(new Kasir(2, "Budi", "kasir", "hash", true));
        PembayaranTunai tunai = new PembayaranTunai(new BigDecimal("50000"));
        tunai.hitungTagihan(pesanan.hitungSubtotal(), BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO);
        tunai.prosesPembayaran();

        assertThrows(IllegalStateException.class, () -> repo.simpan(pesanan, tunai));

        assertFalse(state.committed);
        assertTrue(state.rolledBack);
        assertTrue(state.autoCommit);
    }

    @Test
    void gagalInsertDetailMemicuRollback() {
        FakeDbState state = new FakeDbState();
        state.errorDetail = new SQLException("detail gagal");
        PembayaranRepositoryDatabase repo = new PembayaranRepositoryDatabase(fakeSumber(state));
        Pesanan pesanan = buatPesanan(new Kasir(2, "Budi", "kasir", "hash", true));
        PembayaranNonTunai qris = new PembayaranNonTunai(MetodePembayaran.QRIS, "QR-1", true);
        qris.hitungTagihan(pesanan.hitungSubtotal(), BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO);
        qris.prosesPembayaran();

        assertThrows(IllegalStateException.class, () -> repo.simpan(pesanan, qris));

        assertFalse(state.committed);
        assertTrue(state.rolledBack);
        assertTrue(state.autoCommit);
    }

    @Test
    void gagalInsertPembayaranMemicuRollback() {
        FakeDbState state = new FakeDbState();
        state.errorPembayaran = new SQLException("pembayaran gagal");
        PembayaranRepositoryDatabase repo = new PembayaranRepositoryDatabase(fakeSumber(state));
        Pesanan pesanan = buatPesanan(new Kasir(2, "Budi", "kasir", "hash", true));
        PembayaranNonTunai transfer = new PembayaranNonTunai(MetodePembayaran.TRANSFER, "TRF-1", true);
        transfer.hitungTagihan(pesanan.hitungSubtotal(), BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO);
        transfer.prosesPembayaran();

        assertThrows(IllegalStateException.class, () -> repo.simpan(pesanan, transfer));

        assertFalse(state.committed);
        assertTrue(state.rolledBack);
        assertTrue(state.autoCommit);
    }

    @Test
    void pembayaranBelumLunasDitolakSebelumMembukaKoneksi() {
        FakeDbState state = new FakeDbState();
        PembayaranRepositoryDatabase repo = new PembayaranRepositoryDatabase(fakeSumber(state));
        Pesanan pesanan = buatPesanan(new Kasir(2, "Budi", "kasir", "hash", true));
        PembayaranNonTunai qris = new PembayaranNonTunai(MetodePembayaran.QRIS, null, false);
        qris.hitungTagihan(pesanan.hitungSubtotal(), BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO);

        assertThrows(IllegalStateException.class, () -> repo.simpan(pesanan, qris));
        assertFalse(state.dibuka);
    }

    @Test
    void kasirTanpaIdDatabaseDitolakSebelumMembukaKoneksi() {
        FakeDbState state = new FakeDbState();
        PembayaranRepositoryDatabase repo = new PembayaranRepositoryDatabase(fakeSumber(state));
        Pesanan pesanan = buatPesanan(new Kasir("K001", "Budi Demo"));
        PembayaranTunai tunai = new PembayaranTunai(new BigDecimal("50000"));
        tunai.hitungTagihan(pesanan.hitungSubtotal(), BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO);
        tunai.prosesPembayaran();

        assertThrows(IllegalArgumentException.class, () -> repo.simpan(pesanan, tunai));
        assertFalse(state.dibuka);
    }

    @Test
    void bentrokNomorAntreanDuplicateKeyDiulangHinggaBerhasil() {
        int[] insertPesananKe = {0};
        int[] jumlahRollback = {0};
        boolean[] committed = {false};

        SumberKoneksi sumber = () -> (Connection) Proxy.newProxyInstance(
                Connection.class.getClassLoader(),
                new Class<?>[]{Connection.class},
                (p, m, a) -> switch (m.getName()) {
                    case "setAutoCommit" -> null;
                    case "commit" -> {
                        committed[0] = true;
                        yield null;
                    }
                    case "rollback" -> {
                        jumlahRollback[0]++;
                        yield null;
                    }
                    case "prepareStatement" -> {
                        String sql = (String) a[0];
                        yield (PreparedStatement) Proxy.newProxyInstance(
                                PreparedStatement.class.getClassLoader(),
                                new Class<?>[]{PreparedStatement.class},
                                (sp, sm, sa) -> switch (sm.getName()) {
                                    case "setInt", "setString", "setBigDecimal",
                                            "setDate", "setTimestamp", "setNull", "close" -> null;
                                    case "executeQuery" -> fakeIntResult(insertPesananKe[0] + 1);
                                    case "executeUpdate" -> {
                                        if (sql.startsWith("INSERT INTO pesanan")) {
                                            insertPesananKe[0]++;
                                            if (insertPesananKe[0] == 1) {
                                                throw new SQLException(
                                                        "Duplicate entry for key 'uq_antrean_harian'",
                                                        "23000", 1062);
                                            }
                                        }
                                        yield 1;
                                    }
                                    case "getGeneratedKeys" -> fakeIntResult(
                                            sql.startsWith("INSERT INTO pesanan") ? 55 : 99);
                                    default -> throw new UnsupportedOperationException(sm.getName());
                                });
                    }
                    case "close" -> null;
                    default -> throw new UnsupportedOperationException(m.getName());
                });

        PembayaranRepositoryDatabase repo = new PembayaranRepositoryDatabase(sumber);
        Pesanan pesanan = buatPesanan(new Kasir(2, "Budi", "kasir", "hash", true));
        PembayaranTunai tunai = new PembayaranTunai(new BigDecimal("50000"));
        tunai.hitungTagihan(pesanan.hitungSubtotal(), BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO);
        tunai.prosesPembayaran();

        HasilSimpan hasil = repo.simpan(pesanan, tunai);

        assertEquals(1, jumlahRollback[0]);
        assertEquals(2, insertPesananKe[0]);
        assertEquals(2, hasil.nomorAntrean());
        assertEquals(55, hasil.idPesanan());
        assertEquals(99, hasil.idPembayaran());
        assertTrue(committed[0]);
    }
}
