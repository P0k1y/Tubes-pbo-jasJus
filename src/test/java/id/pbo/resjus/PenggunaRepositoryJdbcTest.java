package id.pbo.resjus;

import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

import id.pbo.resjus.model.Admin;
import id.pbo.resjus.model.Kasir;
import id.pbo.resjus.model.Koki;
import id.pbo.resjus.model.Pengguna;
import id.pbo.resjus.repository.PenggunaRepositoryJdbc;
import id.pbo.resjus.repository.SumberKoneksi;

/** Menguji pemetaan hasil kueri tanpa database nyata (koneksi, statement, dan hasil dipalsukan). */
class PenggunaRepositoryJdbcTest {

    // baris = {id, nama, username, password_hash, aktif, nama_peran}; null berarti tidak ada baris
    private static SumberKoneksi koneksi(Object[] baris) {
        return () -> (Connection) Proxy.newProxyInstance(
                Connection.class.getClassLoader(), new Class<?>[]{Connection.class},
                (p, m, a) -> switch (m.getName()) {
                    case "prepareStatement" -> statement(baris);
                    case "close" -> null;
                    default -> throw new UnsupportedOperationException(m.getName());
                });
    }

    private static PreparedStatement statement(Object[] baris) {
        return (PreparedStatement) Proxy.newProxyInstance(
                PreparedStatement.class.getClassLoader(), new Class<?>[]{PreparedStatement.class},
                (p, m, a) -> switch (m.getName()) {
                    case "setString", "close" -> null;
                    case "executeQuery" -> hasil(baris);
                    default -> throw new UnsupportedOperationException(m.getName());
                });
    }

    private static ResultSet hasil(Object[] baris) {
        boolean[] sudahDibaca = {false};
        return (ResultSet) Proxy.newProxyInstance(
                ResultSet.class.getClassLoader(), new Class<?>[]{ResultSet.class},
                (p, m, a) -> switch (m.getName()) {
                    case "next" -> {
                        if (baris == null || sudahDibaca[0]) {
                            yield false;
                        }
                        sudahDibaca[0] = true;
                        yield true;
                    }
                    case "getInt" -> baris[0];
                    case "getBoolean" -> baris[4];
                    case "getString" -> switch ((String) a[0]) {
                        case "nama" -> baris[1];
                        case "username" -> baris[2];
                        case "password_hash" -> baris[3];
                        case "nama_peran" -> baris[5];
                        default -> throw new UnsupportedOperationException((String) a[0]);
                    };
                    case "close" -> null;
                    default -> throw new UnsupportedOperationException(m.getName());
                });
    }

    private static Pengguna cari(String peran) {
        Object[] baris = {7, "Budi", "budi", "hash", true, peran};
        return new PenggunaRepositoryJdbc(koneksi(baris)).cariByUsername("budi");
    }

    @Test
    void peranDipetakanKeSubclassYangBenarTanpaMembedakanHurufBesarKecil() {
        assertTrue(cari("admin") instanceof Admin);
        assertTrue(cari("kasir") instanceof Kasir);
        assertTrue(cari("KOKI") instanceof Koki);
    }

    @Test
    void dataPenggunaTerbacaLengkap() {
        Pengguna p = cari("kasir");
        assertEquals(7, p.getIdPengguna());
        assertEquals("Budi", p.getNama());
        assertEquals("budi", p.getUsername());
        assertTrue(p.isAktif());
    }

    @Test
    void penggunaTidakDitemukanMengembalikanNull() {
        assertNull(new PenggunaRepositoryJdbc(koneksi(null)).cariByUsername("tidakada"));
    }

    @Test
    void peranTidakDikenalMelemparExceptionYangJelas() {
        IllegalStateException e = assertThrows(IllegalStateException.class, () -> cari("manajer"));
        assertTrue(e.getMessage().contains("manajer"));
        assertTrue(e.getMessage().contains("budi"));
    }

    @Test
    void peranKosongJugaDianggapTidakDikenal() {
        assertThrows(IllegalStateException.class, () -> cari(""));
        assertThrows(IllegalStateException.class, () -> cari(null));
    }

    @Test
    void kegagalanDatabaseDibungkusJadiIllegalStateException() {
        SumberKoneksi rusak = () -> {
            throw new SQLException("koneksi putus");
        };
        IllegalStateException e = assertThrows(IllegalStateException.class,
                () -> new PenggunaRepositoryJdbc(rusak).cariByUsername("budi"));
        assertTrue(e.getMessage().contains("koneksi putus"));
    }
}