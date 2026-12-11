package id.pbo.resjus;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import id.pbo.resjus.model.KategoriMenu;
import id.pbo.resjus.model.MenuItem;
import id.pbo.resjus.repository.MenuRepositoryMemori;

class MenuRepositoryMemoriTest {

    private MenuRepositoryMemori repo;
    private KategoriMenu makanan;

    @BeforeEach
    void siapkan() {
        repo = new MenuRepositoryMemori();   // repo baru sebelum tiap tes
        makanan = new KategoriMenu(1, "Makanan");
    }

    private MenuItem buatMenu(String kode, String nama) {
        return new MenuItem(1, kode, nama, makanan, new BigDecimal("25000"), 10, true);
    }

    @Test
    void simpan_menambahkanMenu() {
        repo.simpan(buatMenu("M001", "Nasi Goreng"));
        assertEquals(1, repo.semuaMenu().size());
    }

    @Test
    void simpan_kodeDuplikatDitolak() {
        repo.simpan(buatMenu("M001", "Nasi Goreng"));
        assertThrows(IllegalArgumentException.class,
                () -> repo.simpan(buatMenu("M001", "Mie Goreng")));
    }

    @Test
    void simpan_kodeDuplikatBedaHurufBesarKecilDitolak() {
        repo.simpan(buatMenu("M001", "Nasi Goreng"));
        assertThrows(IllegalArgumentException.class,
                () -> repo.simpan(buatMenu("m001", "Mie Goreng")));
    }

    @Test
    void cariKode_menemukanMenu() {
        repo.simpan(buatMenu("M001", "Nasi Goreng"));
        MenuItem hasil = repo.cariKode("M001");
        assertNotNull(hasil);
        assertEquals("Nasi Goreng", hasil.getNama());
    }

    @Test
    void cariKode_tidakAdaMengembalikanNull() {
        assertNull(repo.cariKode("X999"));
    }

    @Test
    void cari_berdasarkanNama() {
        repo.simpan(buatMenu("M001", "Nasi Goreng"));
        repo.simpan(buatMenu("M002", "Mie Ayam"));
        List<MenuItem> hasil = repo.cari("nasi");
        assertEquals(1, hasil.size());
        assertEquals("M001", hasil.get(0).getKodeMenu());
    }

    @Test
    void cari_kataKunciKosongMengembalikanSemua() {
        repo.simpan(buatMenu("M001", "Nasi Goreng"));
        repo.simpan(buatMenu("M002", "Mie Ayam"));
        assertEquals(2, repo.cari("").size());
    }

    @Test
    void perbarui_menggantiData() {
        repo.simpan(buatMenu("M001", "Nasi Goreng"));
        repo.perbarui(buatMenu("M001", "Nasi Goreng Spesial"));
        assertEquals("Nasi Goreng Spesial", repo.cariKode("M001").getNama());
    }

    @Test
    void perbarui_kodeTidakAdaDitolak() {
        assertThrows(IllegalArgumentException.class,
                () -> repo.perbarui(buatMenu("M001", "Nasi Goreng")));
    }

    @Test
    void hapus_mengurangiJumlahMenu() {
        repo.simpan(buatMenu("M001", "Nasi Goreng"));
        repo.hapus("M001");
        assertEquals(0, repo.semuaMenu().size());
    }

    @Test
    void hapus_kodeTidakAdaDitolak() {
        assertThrows(IllegalArgumentException.class, () -> repo.hapus("X999"));
    }

    @Test
    void semuaMenu_mengembalikanSalinan() {
        repo.simpan(buatMenu("M001", "Nasi Goreng"));
        repo.semuaMenu().clear();   // mengosongkan salinan, bukan daftar asli
        assertEquals(1, repo.semuaMenu().size());
    }
}