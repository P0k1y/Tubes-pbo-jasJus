package id.pbo.resjus;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;

import id.pbo.resjus.model.Admin;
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
import id.pbo.resjus.repository.PesananRepositoryDatabase;
import id.pbo.resjus.repository.PesananRepositoryMemori;
import id.pbo.resjus.repository.SumberKoneksi;
import id.pbo.resjus.service.AntreanService;
import id.pbo.resjus.service.PembayaranService;

class AntreanServiceTest {

    private final KategoriMenu kategori = new KategoriMenu(1, "Minuman");
    private final Admin admin = new Admin(1, "Admin", "admin", "hash", true);
    private final Kasir kasir = new Kasir(2, "Budi", "kasir", "hash", true);
    private final Koki koki = new Koki(3, "Sari", "koki", "hash", true);
    private final Koki kokiNonaktif = new Koki(4, "Nonaktif", "koki2", "hash", false);
    private final Kasir kasirNonaktif = new Kasir(5, "Nonaktif", "kasir2", "hash", false);

    private Pesanan siapkanPesananDiproses(PembayaranRepositoryMemori bayarRepo) {
        MenuItem jus = new MenuItem(1, "J001", "Jus Jeruk", kategori,
                new BigDecimal("10000"), 10, true);
        Pesanan p = new Pesanan(kasir, TipePesanan.DINE_IN, "2",
                LocalDateTime.now(), List.of(new DetailPesanan(jus, 1, null)));
        new PembayaranService(bayarRepo).prosesPembayaran(
                p, new PembayaranTunai(new BigDecimal("10000")),
                BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO);
        return p;
    }

    @Test
    void alurDiprosesSiapSelesaiBerjalanDanMenghapusDariAntreanAktif() {
        PembayaranRepositoryMemori bayarRepo = new PembayaranRepositoryMemori();
        Pesanan p = siapkanPesananDiproses(bayarRepo);
        AntreanService antreanService = new AntreanService(new PesananRepositoryMemori(bayarRepo));

        assertEquals(1, antreanService.daftarAntrean().size());
        assertEquals(StatusPesanan.DIPROSES, antreanService.daftarAntrean().get(0).getStatus());

        // Menyerahkan pesanan yang masih DIPROSES harus ditolak.
        assertThrows(IllegalStateException.class, () -> antreanService.serahkanPesanan(p, kasir));
        assertEquals(StatusPesanan.DIPROSES, p.getStatus());

        antreanService.tandaiSiap(p, koki);
        assertEquals(StatusPesanan.SIAP, p.getStatus());
        assertEquals(1, antreanService.daftarAntrean().size());

        // Menandai SIAP ulang harus ditolak.
        assertThrows(IllegalStateException.class, () -> antreanService.tandaiSiap(p, koki));

        antreanService.serahkanPesanan(p, kasir);
        assertEquals(StatusPesanan.SELESAI, p.getStatus());
        assertTrue(antreanService.daftarAntrean().isEmpty());
    }

    @Test
    void otorisasiPeranDitegakkanDiLapisanService() {
        PembayaranRepositoryMemori bayarRepo = new PembayaranRepositoryMemori();
        Pesanan p = siapkanPesananDiproses(bayarRepo);
        AntreanService antreanService = new AntreanService(new PesananRepositoryMemori(bayarRepo));

        // Hanya Koki aktif yang boleh tandaiSiap.
        assertThrows(SecurityException.class, () -> antreanService.tandaiSiap(p, null));
        assertThrows(SecurityException.class, () -> antreanService.tandaiSiap(p, admin));
        assertThrows(SecurityException.class, () -> antreanService.tandaiSiap(p, kasir));
        assertThrows(SecurityException.class, () -> antreanService.tandaiSiap(p, kokiNonaktif));
        assertEquals(StatusPesanan.DIPROSES, p.getStatus());

        antreanService.tandaiSiap(p, koki);

        // Hanya Kasir aktif yang boleh serahkanPesanan.
        assertThrows(SecurityException.class, () -> antreanService.serahkanPesanan(p, null));
        assertThrows(SecurityException.class, () -> antreanService.serahkanPesanan(p, admin));
        assertThrows(SecurityException.class, () -> antreanService.serahkanPesanan(p, koki));
        assertThrows(SecurityException.class, () -> antreanService.serahkanPesanan(p, kasirNonaktif));
        assertEquals(StatusPesanan.SIAP, p.getStatus());
    }

    @Test
    void repositoryDatabaseMengelompokkanMultiPesananDanMultiDetail() {
        // 3 baris: pesanan 15 punya 2 item (stok 0 dan stok 5), pesanan 16 punya 1 item.
        Object[][] rows = {
                {15, 2, 4, 99, 7, 2, 0, 1, "Budi", "kasir", "dine_in", "3", "diproses", "tanpa es", "J007", "Jus Mangga", "Minuman"},
                {15, 2, 4, 100, 8, 1, 5, 1, "Budi", "kasir", "dine_in", "3", "diproses", null, "J008", "Es Teh", "Minuman"},
                {16, 2, 5, 101, 7, 1, 0, 1, "Budi", "kasir", "takeaway", null, "siap", null, "J007", "Jus Mangga", "Minuman"}
        };
        SumberKoneksi sumber = () -> (Connection) Proxy.newProxyInstance(
                Connection.class.getClassLoader(),
                new Class<?>[]{Connection.class},
                (p, m, a) -> switch (m.getName()) {
                    case "prepareStatement" -> fakeQueryStatement(rows);
                    case "close" -> null;
                    default -> throw new UnsupportedOperationException(m.getName());
                });

        PesananRepositoryDatabase repo = new PesananRepositoryDatabase(sumber);
        List<Pesanan> daftar = repo.cariAntreanAktif();

        assertEquals(2, daftar.size());
        assertEquals(15, daftar.get(0).getIdPesanan());
        assertEquals(2, daftar.get(0).getDetail().size());
        assertEquals(0, daftar.get(0).getDetail().get(0).getMenu().getStok());
        assertEquals(StatusPesanan.DIPROSES, daftar.get(0).getStatus());

        assertEquals(16, daftar.get(1).getIdPesanan());
        assertEquals(1, daftar.get(1).getDetail().size());
        assertEquals(StatusPesanan.SIAP, daftar.get(1).getStatus());
    }

    @Test
    void repositoryDatabaseMemvalidasiUpdateStatusDanIdKoki() {
        int[] recordedIdKoki = {-1};
        String[] recordedSql = {null};
        int[] updateCount = {1};

        SumberKoneksi sumber = () -> (Connection) Proxy.newProxyInstance(
                Connection.class.getClassLoader(),
                new Class<?>[]{Connection.class},
                (p, m, a) -> switch (m.getName()) {
                    case "prepareStatement" -> {
                        recordedSql[0] = (String) a[0];
                        yield (PreparedStatement) Proxy.newProxyInstance(
                                PreparedStatement.class.getClassLoader(),
                                new Class<?>[]{PreparedStatement.class},
                                (sp, sm, sa) -> switch (sm.getName()) {
                                    case "setInt" -> {
                                        if ((int) sa[0] == 1 && recordedSql[0].contains("id_koki")) {
                                            recordedIdKoki[0] = (int) sa[1];
                                        }
                                        yield null;
                                    }
                                    case "setNull", "close" -> null;
                                    case "executeUpdate" -> updateCount[0];
                                    default -> throw new UnsupportedOperationException(sm.getName());
                                });
                    }
                    case "close" -> null;
                    default -> throw new UnsupportedOperationException(m.getName());
                });

        PesananRepositoryDatabase repo = new PesananRepositoryDatabase(sumber);
        repo.perbaruiStatus(15, StatusPesanan.SIAP, 3);
        assertEquals(3, recordedIdKoki[0]);
        assertTrue(recordedSql[0].contains("status_pesanan = 'diproses'"));

        repo.perbaruiStatus(15, StatusPesanan.SELESAI, null);
        assertTrue(recordedSql[0].contains("status_pesanan = 'siap'"));

        assertThrows(IllegalArgumentException.class,
                () -> repo.perbaruiStatus(0, StatusPesanan.SIAP, 3));
        assertThrows(IllegalArgumentException.class,
                () -> repo.perbaruiStatus(15, StatusPesanan.DRAFT, null));

        updateCount[0] = 0;
        assertThrows(IllegalStateException.class,
                () -> repo.perbaruiStatus(15, StatusPesanan.SIAP, 3));
        assertThrows(IllegalStateException.class,
                () -> repo.perbaruiStatus(15, StatusPesanan.SELESAI, null));
    }

    private static PreparedStatement fakeQueryStatement(Object[][] rows) {
        int[] index = {-1};
        ResultSet rs = (ResultSet) Proxy.newProxyInstance(
                ResultSet.class.getClassLoader(),
                new Class<?>[]{ResultSet.class},
                (p, m, a) -> switch (m.getName()) {
                    case "next" -> {
                        index[0]++;
                        yield index[0] < rows.length;
                    }
                    case "getInt" -> switch ((String) a[0]) {
                        case "id_pesanan" -> rows[index[0]][0];
                        case "id_kasir" -> rows[index[0]][1];
                        case "nomor_antrean" -> rows[index[0]][2];
                        case "id_detail" -> rows[index[0]][3];
                        case "id_menu" -> rows[index[0]][4];
                        case "jumlah" -> rows[index[0]][5];
                        case "stok" -> rows[index[0]][6];
                        case "id_kategori" -> rows[index[0]][7];
                        default -> throw new UnsupportedOperationException((String) a[0]);
                    };
                    case "getString" -> switch ((String) a[0]) {
                        case "nama_kasir" -> rows[index[0]][8];
                        case "username_kasir" -> rows[index[0]][9];
                        case "tipe_pesanan" -> rows[index[0]][10];
                        case "nomor_meja" -> rows[index[0]][11];
                        case "status_pesanan" -> rows[index[0]][12];
                        case "catatan_pesanan" -> null;
                        case "catatan_detail" -> rows[index[0]][13];
                        case "kode_menu" -> rows[index[0]][14];
                        case "nama_menu" -> rows[index[0]][15];
                        case "nama_kategori" -> rows[index[0]][16];
                        default -> throw new UnsupportedOperationException((String) a[0]);
                    };
                    case "getBigDecimal" -> new BigDecimal("12000");
                    case "getBoolean" -> true;
                    case "getTimestamp" -> Timestamp.valueOf(LocalDateTime.of(2026, 12, 27, 13, 0));
                    case "getDate" -> Date.valueOf(LocalDate.of(2026, 12, 27));
                    case "close" -> null;
                    default -> throw new UnsupportedOperationException(m.getName());
                });
        return (PreparedStatement) Proxy.newProxyInstance(
                PreparedStatement.class.getClassLoader(),
                new Class<?>[]{PreparedStatement.class},
                (p, m, a) -> switch (m.getName()) {
                    case "executeQuery" -> rs;
                    case "close" -> null;
                    default -> throw new UnsupportedOperationException(m.getName());
                });
    }
}
