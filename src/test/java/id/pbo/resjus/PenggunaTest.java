package id.pbo.resjus;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

import id.pbo.resjus.model.Admin;
import id.pbo.resjus.model.Kasir;
import id.pbo.resjus.model.Koki;
import id.pbo.resjus.model.Pengguna;

class PenggunaTest {

    @Test
    void hashTidakSamaDenganPasswordDanCocokSaatDicek() {
        String hash = Pengguna.hash("rahasia");
        assertNotEquals("rahasia", hash);
        assertTrue(new Kasir(1, "Budi", "budi", hash, true).cekLogin("budi", "rahasia"));
    }

    @Test
    void passwordSalahDitolak() {
        Pengguna p = new Kasir(1, "Budi", "budi", Pengguna.hash("rahasia"), true);
        assertFalse(p.cekLogin("budi", "salah"));
        assertFalse(p.cekLogin("orang", "rahasia"));
    }

    @Test
    void akunNonaktifDitolak() {
        Pengguna p = new Kasir(1, "Budi", "budi", Pengguna.hash("rahasia"), false);
        assertFalse(p.cekLogin("budi", "rahasia"));
    }

    @Test
    void inputNullDanHashRusakDitolakTanpaException() {
        Pengguna p = new Admin(1, "A", "a", "bukan-hash", true);
        assertFalse(p.cekLogin("a", "x"));
        assertFalse(p.cekLogin(null, null));
    }

    @Test
    void peranTiapSubclass() {
        assertEquals("ADMIN", new Admin(1, "A", "a", "h", true).getPeran());
        assertEquals("KASIR", new Kasir(2, "K", "k", "h", true).getPeran());
        assertEquals("KOKI", new Koki(3, "O", "o", "h", true).getPeran());
    }

    @Test
    void konstruktorRingkasKasirTetapBerfungsiUntukStruk() {
        Kasir k = new Kasir("K001", "Budi");
        assertEquals("Budi", k.getNama());
        assertEquals("K001", k.getIdKasir());
        assertFalse(k.cekLogin("K001", "apa saja"));

        Kasir proyeksiAntrean = new Kasir(2, "Budi", "kasir", true);
        assertFalse(proyeksiAntrean.cekLogin("kasir", "apa saja"));
    }

        @Test
    void usernameNullDitolakDiKonstruktor() {
        assertThrows(IllegalArgumentException.class,
                () -> new Kasir(1, "Budi", null, "h", true));
    }

    @Test
    void usernameKosongAtauSpasiSajaDitolakDiKonstruktor() {
        assertThrows(IllegalArgumentException.class,
                () -> new Admin(1, "A", "", "h", true));
        assertThrows(IllegalArgumentException.class,
                () -> new Koki(1, "O", "   ", "h", true));
    }

    @Test
    void namaPenggunaWajibAdaDanTidakDapatDikosongkan() {
        assertThrows(IllegalArgumentException.class,
                () -> new Admin(1, null, "admin", "h", true));

        Pengguna pengguna = new Admin(1, "Admin", "admin", "h", true);
        assertThrows(IllegalArgumentException.class, () -> pengguna.setNama(null));
        assertEquals("Admin", pengguna.getNama());
    }

    @Test
    void passwordHashWajibTidakNull() {
        assertThrows(IllegalArgumentException.class,
                () -> new Kasir(1, "Budi", "budi", null, true));

        assertTrue(new Kasir(1, "Budi", "budi", Pengguna.hash("rahasia"), true)
                .cekLogin("budi", "rahasia"));
    }

    @Test
    void panjangNilaiPenggunaSesuaiKolomDatabase() {
        assertThrows(IllegalArgumentException.class,
                () -> new Kasir(1, "Budi", "u".repeat(256), "h", true));
        assertThrows(IllegalArgumentException.class,
                () -> new Kasir(1, "n".repeat(256), "budi", "h", true));
        assertThrows(IllegalArgumentException.class,
                () -> new Kasir(1, "Budi", "budi", "h".repeat(61), true));

        Pengguna pengguna = new Kasir(1, "Budi", "budi", "h", true);
        assertThrows(IllegalArgumentException.class,
                () -> pengguna.setNama("n".repeat(256)));
        assertEquals("Budi", pengguna.getNama());
    }
}