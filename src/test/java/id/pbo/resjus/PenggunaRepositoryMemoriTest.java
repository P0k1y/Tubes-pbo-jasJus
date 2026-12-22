package id.pbo.resjus;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import org.junit.jupiter.api.Test;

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
}