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
}