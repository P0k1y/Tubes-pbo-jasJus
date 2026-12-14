package id.pbo.resjus;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import id.pbo.resjus.model.KategoriMenu;
import id.pbo.resjus.repository.KategoriRepositoryMemori;

class KategoriRepositoryMemoriTest {

    private KategoriRepositoryMemori repository;

    @BeforeEach
    void setUp() {
        repository = new KategoriRepositoryMemori();
    }

    @Test
    void harusMenyimpanKategori() {
        KategoriMenu kategori = repository.simpan("Makanan");

        assertEquals("Makanan", kategori.getNamaKategori());
        assertEquals(1, kategori.getIdKategori());
        assertEquals(1, repository.semuaKategori().size());
    }

    @Test
    void harusMencariKategoriBerdasarkanId() {
        KategoriMenu kategori = repository.simpan("Minuman");

        assertNotNull(repository.cariId(kategori.getIdKategori()));
        assertEquals(
                "Minuman",
                repository.cariId(kategori.getIdKategori())
                        .getNamaKategori());
    }

    @Test
    void harusMencariKategoriTanpaMemperhatikanHurufBesarKecil() {
        repository.simpan("Makanan");

        assertNotNull(repository.cariNama("makanan"));
    }

    @Test
    void harusMenolakNamaKategoriDuplikat() {
        repository.simpan("Makanan");

        assertThrows(
                IllegalArgumentException.class,
                () -> repository.simpan("makanan"));
    }

    @Test
    void harusMengubahNamaKategori() {
        KategoriMenu kategori = repository.simpan("Makanan");
        kategori.setNamaKategori("Makanan Berat");

        repository.perbarui(kategori);

        assertEquals(
                "Makanan Berat",
                repository.cariId(kategori.getIdKategori())
                        .getNamaKategori());
    }

    @Test
    void harusMenghapusKategori() {
        KategoriMenu kategori = repository.simpan("Makanan");

        repository.hapus(kategori.getIdKategori());

        assertNull(repository.cariId(kategori.getIdKategori()));
        assertTrue(repository.semuaKategori().isEmpty());
    }

    @Test
    void harusMenolakNamaKosong() {
        assertThrows(
                IllegalArgumentException.class,
                () -> repository.simpan(" "));
    }
}
