package id.pbo.resjus;

import id.pbo.resjus.model.KategoriMenu;
import id.pbo.resjus.model.MenuItem;
import id.pbo.resjus.repository.KategoriRepositoryMemori;
import id.pbo.resjus.repository.MenuRepositoryMemori;
import id.pbo.resjus.service.KategoriService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class KategoriServiceTest {

    private KategoriRepositoryMemori kategoriRepository;
    private MenuRepositoryMemori menuRepository;
    private KategoriService service;

    @BeforeEach
    void setUp() {
        kategoriRepository = new KategoriRepositoryMemori();
        menuRepository = new MenuRepositoryMemori();

        service = new KategoriService(
                kategoriRepository,
                menuRepository);
    }

    @Test
    void tambahKategoriBerhasil() {
        KategoriMenu kategori = service.tambahKategori("Makanan");

        assertNotNull(kategori);
        assertEquals("Makanan", kategori.getNamaKategori());
        assertEquals(1, kategori.getIdKategori());
    }

    @Test
    void tambahKategoriMenolakNamaKosong() {
        assertThrows(
                IllegalArgumentException.class,
                () -> service.tambahKategori(" "));
    }

    @Test
    void tambahKategoriMenolakNamaDuplikat() {
        service.tambahKategori("Makanan");

        assertThrows(
                IllegalArgumentException.class,
                () -> service.tambahKategori("makanan"));
    }

    @Test
    void ubahKategoriBerhasil() {
        KategoriMenu kategori = service.tambahKategori("Makanan");

        KategoriMenu hasil = service.ubahKategori(
                kategori.getIdKategori(),
                "Makanan Berat");

        assertEquals(
                "Makanan Berat",
                hasil.getNamaKategori());
    }

    @Test
    void ubahKategoriMenolakIdTidakDitemukan() {
        assertThrows(
                IllegalArgumentException.class,
                () -> service.ubahKategori(100, "Makanan"));
    }

    @Test
    void ubahKategoriMenolakNamaDuplikat() {
        service.tambahKategori("Makanan");
        KategoriMenu minuman = service.tambahKategori("Minuman");

        assertThrows(
                IllegalArgumentException.class,
                () -> service.ubahKategori(
                        minuman.getIdKategori(),
                        "Makanan"));
    }

    @Test
    void hapusKategoriBerhasilJikaTidakDigunakan() {
        KategoriMenu kategori = service.tambahKategori("Dessert");

        service.hapusKategori(kategori.getIdKategori());

        assertNull(
                service.cariId(kategori.getIdKategori()));
    }

    @Test
    void hapusKategoriDitolakJikaMasihDigunakanMenu() {
        KategoriMenu kategori = service.tambahKategori("Makanan");

        MenuItem menu = new MenuItem(
                1,
                "M001",
                "Nasi Goreng",
                kategori,
                new BigDecimal("25000"),
                10,
                true);

        menuRepository.simpan(menu);

        assertThrows(
                IllegalArgumentException.class,
                () -> service.hapusKategori(
                        kategori.getIdKategori()));

        assertNotNull(
                service.cariId(kategori.getIdKategori()));
    }
}
