package id.pbo.resjus;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.api.Test;

import id.pbo.resjus.model.Admin;
import id.pbo.resjus.model.Kasir;
import id.pbo.resjus.model.Pengguna;
import id.pbo.resjus.repository.PenggunaRepositoryMemori;

class PenggunaRepositoryMemoriTest {

    @Test
    void cariByUsernameMengembalikanPenggunaYangDisimpan() {
        PenggunaRepositoryMemori repo = new PenggunaRepositoryMemori();
        repo.simpan(new Kasir(2, "Budi", "kasir", Pengguna.hash("kasir123"), true));
        assertEquals("Budi", repo.cariByUsername("kasir").getNama());
    }

    @Test
    void usernameTidakAdaMengembalikanNull() {
        assertNull(new PenggunaRepositoryMemori().cariByUsername("tidakada"));
    }

    @Test
    void usernameNullMengembalikanNull() {
        assertNull(new PenggunaRepositoryMemori().cariByUsername(null));
    }

    @Test
    void usernameDuplikatDitolakSepertiUniqueDiDatabase() {
        PenggunaRepositoryMemori repo = new PenggunaRepositoryMemori();
        repo.simpan(new Kasir(2, "Budi", "kasir", "h", true));
        assertThrows(IllegalArgumentException.class,
                () -> repo.simpan(new Admin(9, "Lain", "kasir", "h", true)));
        assertEquals("Budi", repo.cariByUsername("kasir").getNama()); // data lama tidak tertimpa
    }

    @Test
    void usernameTidakMembedakanHurufBesarKecilSepertiDatabase() {
        PenggunaRepositoryMemori repo = new PenggunaRepositoryMemori();
        repo.simpan(new Kasir(2, "Budi", "kasir", "h", true));
        assertEquals("Budi", repo.cariByUsername("KASIR").getNama());
        assertThrows(IllegalArgumentException.class,
                () -> repo.simpan(new Admin(9, "Lain", "Kasir", "h", true)));
    }
}