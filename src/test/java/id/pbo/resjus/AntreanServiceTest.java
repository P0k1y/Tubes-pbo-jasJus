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
    private final Kasir kasir = new Kasir(2, "Budi", "kasir", "hash", true);
    private final Koki koki = new Koki(3, "Sari", "koki", "hash", true);

    @Test
    void alurDiprosesSiapSelesaiBerjalanDanMenghapusDariAntreanAktif() {
        PembayaranRepositoryMemori bayarRepo = new PembayaranRepositoryMemori();
        PembayaranService bayarService = new PembayaranService(bayarRepo);
        PesananRepositoryMemori pesananRepo = new PesananRepositoryMemori(bayarRepo);
        AntreanService antreanService = new AntreanService(pesananRepo);

        MenuItem jus = new MenuItem(1, "J001", "Jus Jeruk", kategori,
                new BigDecimal("10000"), 10, true);
        Pesanan p = new Pesanan(kasir, TipePesanan.DINE_IN, "2",
                LocalDateTime.now(), List.of(new DetailPesanan(jus, 1, null)));

        bayarService.prosesPembayaran(
                p, new PembayaranTunai(new BigDecimal("10000")),
                BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO);

        assertEquals(1, antreanService.daftarAntrean().size());
        assertEquals(StatusPesanan.DIPROSES, antreanService.daftarAntrean().get(0).getStatus());

        // Menyerahkan pesanan yang masih DIPROSES harus ditolak.
        assertThrows(IllegalStateException.class, () -> antreanService.serahkanPesanan(p));
        assertEquals(StatusPesanan.DIPROSES, p.getStatus());

        antreanService.tandaiSiap(p, koki);
        assertEquals(StatusPesanan.SIAP, p.getStatus());
        assertEquals(1, antreanService.daftarAntrean().size());

        // Menandai SIAP ulang harus ditolak.
        assertThrows(IllegalStateException.class, () -> antreanService.tandaiSiap(p, koki));

        antreanService.serahkanPesanan(p);
        assertEquals(StatusPesanan.SELESAI, p.getStatus());
        assertTrue(antreanService.daftarAntrean().isEmpty());
    }

    @Test
    void repositoryDatabaseMemuatPesananWalauStokMenuSudahHabis() {
        SumberKoneksi sumber = () -> (Connection) Proxy.newProxyInstance(
                Connection.class.getClassLoader(),
                new Class<?>[]{Connection.class},
                (p, m, a) -> switch (m.getName()) {
                    case "prepareStatement" -> fakeQueryStatement();
                    case "close" -> null;
                    default -> throw new UnsupportedOperationException(m.getName());
                });

        PesananRepositoryDatabase repo = new PesananRepositoryDatabase(sumber);
        List<Pesanan> daftar = repo.cariAntreanAktif();

        assertEquals(1, daftar.size());
        Pesanan pesanan = daftar.get(0);
        assertEquals(15, pesanan.getIdPesanan());
        assertEquals(4, pesanan.getNomorAntrean());
        assertEquals(StatusPesanan.DIPROSES, pesanan.getStatus());
        assertEquals(1, pesanan.getDetail().size());
        assertEquals(0, pesanan.getDetail().get(0).getMenu().getStok());
        assertEquals(2, pesanan.getDetail().get(0).getJumlah());
    }

    @Test
    void repositoryDatabaseMenolakUpdateJikaBarisStatusTidakSesuai() {
        SumberKoneksi sumber = () -> (Connection) Proxy.newProxyInstance(
                Connection.class.getClassLoader(),
                new Class<?>[]{Connection.class},
                (p, m, a) -> switch (m.getName()) {
                    case "prepareStatement" -> (PreparedStatement) Proxy.newProxyInstance(
                            PreparedStatement.class.getClassLoader(),
                            new Class<?>[]{PreparedStatement.class},
                            (sp, sm, sa) -> switch (sm.getName()) {
                                case "setInt", "setNull", "close" -> null;
                                case "executeUpdate" -> 0;
                                default -> throw new UnsupportedOperationException(sm.getName());
                            });
                    case "close" -> null;
                    default -> throw new UnsupportedOperationException(m.getName());
                });

        PesananRepositoryDatabase repo = new PesananRepositoryDatabase(sumber);
        assertThrows(IllegalStateException.class,
                () -> repo.perbaruiStatus(15, StatusPesanan.SIAP, 3));
        assertThrows(IllegalStateException.class,
                () -> repo.perbaruiStatus(15, StatusPesanan.SELESAI, null));
    }

    private static PreparedStatement fakeQueryStatement() {
        boolean[] dibaca = {false};
        ResultSet rs = (ResultSet) Proxy.newProxyInstance(
                ResultSet.class.getClassLoader(),
                new Class<?>[]{ResultSet.class},
                (p, m, a) -> switch (m.getName()) {
                    case "next" -> {
                        if (dibaca[0]) {
                            yield false;
                        }
                        dibaca[0] = true;
                        yield true;
                    }
                    case "getInt" -> switch ((String) a[0]) {
                        case "id_pesanan" -> 15;
                        case "id_kasir" -> 2;
                        case "nomor_antrean" -> 4;
                        case "id_detail" -> 99;
                        case "id_menu" -> 7;
                        case "jumlah" -> 2;
                        case "stok" -> 0;
                        case "id_kategori" -> 1;
                        default -> throw new UnsupportedOperationException((String) a[0]);
                    };
                    case "getString" -> switch ((String) a[0]) {
                        case "nama_kasir" -> "Budi";
                        case "username_kasir" -> "kasir";
                        case "tipe_pesanan" -> "dine_in";
                        case "nomor_meja" -> "3";
                        case "status_pesanan" -> "diproses";
                        case "catatan_pesanan" -> null;
                        case "catatan_detail" -> "tanpa es";
                        case "kode_menu" -> "J007";
                        case "nama_menu" -> "Jus Mangga";
                        case "nama_kategori" -> "Minuman";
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
