
package id.pbo.resjus.service;

import java.util.List;
import java.util.Objects;

import id.pbo.resjus.model.KategoriMenu;
import id.pbo.resjus.model.MenuItem;
import id.pbo.resjus.repository.KategoriRepository;
import id.pbo.resjus.repository.MenuRepository;

public class KategoriService {

    private final KategoriRepository kategoriRepository;
    private final MenuRepository menuRepository;

    public KategoriService(
            KategoriRepository kategoriRepository,
            MenuRepository menuRepository) {
        this.kategoriRepository = Objects.requireNonNull(
                kategoriRepository,
                "Repository kategori tidak boleh null");

        this.menuRepository = Objects.requireNonNull(
                menuRepository,
                "Repository menu tidak boleh null");
    }

    /**
     * Mengambil seluruh kategori.
     */
    public List<KategoriMenu> semuaKategori() {
        return kategoriRepository.semuaKategori();
    }

    /**
     * Mencari kategori berdasarkan ID.
     */
    public KategoriMenu cariId(int id) {
        return kategoriRepository.cariId(id);
    }

    /**
     * Menambahkan kategori baru.
     */
    public KategoriMenu tambahKategori(String nama) {
        validasiNama(nama);

        if (kategoriRepository.cariNama(nama.trim()) != null) {
            throw new IllegalArgumentException(
                    "Nama kategori sudah digunakan");
        }

        return kategoriRepository.simpan(nama.trim());
    }

    /**
     * Mengubah nama kategori.
     */
    public KategoriMenu ubahKategori(int id, String nama) {
        if (id <= 0) {
            throw new IllegalArgumentException(
                    "ID kategori harus lebih besar dari 0");
        }

        validasiNama(nama);

        KategoriMenu kategoriLama = kategoriRepository.cariId(id);

        if (kategoriLama == null) {
            throw new IllegalArgumentException(
                    "Kategori tidak ditemukan");
        }

        KategoriMenu duplikat = kategoriRepository.cariNama(nama.trim());

        if (duplikat != null
                && duplikat.getIdKategori() != id) {
            throw new IllegalArgumentException(
                    "Nama kategori sudah digunakan");
        }

        KategoriMenu kategoriBaru = new KategoriMenu(id, nama);

        kategoriRepository.perbarui(kategoriBaru);

        return kategoriRepository.cariId(id);
    }

    /**
     * Menghapus kategori jika tidak digunakan oleh menu.
     */
    public void hapusKategori(int id) {
        if (id <= 0) {
            throw new IllegalArgumentException(
                    "ID kategori harus lebih besar dari 0");
        }

        KategoriMenu kategori = kategoriRepository.cariId(id);

        if (kategori == null) {
            throw new IllegalArgumentException(
                    "Kategori tidak ditemukan");
        }

        boolean sedangDigunakan = menuRepository.semuaMenu()
                .stream()
                .map(MenuItem::getKategori)
                .filter(Objects::nonNull)
                .anyMatch(menuKategori -> menuKategori.getIdKategori() == id);

        if (sedangDigunakan) {
            throw new IllegalArgumentException(
                    "Kategori tidak dapat dihapus karena masih digunakan oleh menu");
        }

        kategoriRepository.hapus(id);
    }

    private void validasiNama(String nama) {
        if (nama == null || nama.isBlank()) {
            throw new IllegalArgumentException(
                    "Nama kategori tidak boleh kosong");
        }
    }
}
