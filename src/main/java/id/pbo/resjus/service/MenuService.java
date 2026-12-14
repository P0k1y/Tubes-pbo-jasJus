package id.pbo.resjus.service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;

import id.pbo.resjus.model.KategoriMenu;
import id.pbo.resjus.model.MenuItem;
import id.pbo.resjus.repository.KategoriRepository;
import id.pbo.resjus.repository.MenuRepository;

public class MenuService {

    private final MenuRepository menuRepository;
    private final KategoriRepository kategoriRepository;

    public MenuService(
            MenuRepository menuRepository,
            KategoriRepository kategoriRepository) {
        this.menuRepository = Objects.requireNonNull(menuRepository);
        this.kategoriRepository = Objects.requireNonNull(kategoriRepository);
    }

    public List<MenuItem> semuaMenu() {
        return menuRepository.semuaMenu();
    }

    public MenuItem cariKode(String kode) {
        return menuRepository.cariKode(kode);
    }

    public List<MenuItem> cariMenu(String kataKunci) {
        return menuRepository.cari(kataKunci);
    }

    public MenuItem tambahMenu(
            String kode,
            String nama,
            int idKategori,
            BigDecimal harga,
            int stok,
            boolean tersedia) {
        validasiKode(kode);

        if (menuRepository.cariKode(kode) != null) {
            throw new IllegalArgumentException(
                    "Kode menu sudah digunakan");
        }

        KategoriMenu kategori = ambilKategori(idKategori);

        int idBaru = menuRepository.semuaMenu()
                .stream()
                .mapToInt(MenuItem::getIdMenu)
                .max()
                .orElse(0) + 1;

        MenuItem menu = new MenuItem(
                idBaru,
                kode,
                nama,
                kategori,
                harga,
                stok,
                tersedia);

        menuRepository.simpan(menu);

        return menu;
    }

    public MenuItem ubahMenu(
            String kode,
            String nama,
            int idKategori,
            BigDecimal harga,
            int stok,
            boolean tersedia) {
        validasiKode(kode);

        MenuItem menuLama = menuRepository.cariKode(kode);

        if (menuLama == null) {
            throw new IllegalArgumentException(
                    "Menu tidak ditemukan");
        }

        KategoriMenu kategori = ambilKategori(idKategori);

        MenuItem menuBaru = new MenuItem(
                menuLama.getIdMenu(),
                menuLama.getKodeMenu(),
                nama,
                kategori,
                harga,
                stok,
                tersedia);

        menuRepository.perbarui(menuBaru);

        return menuBaru;
    }

    public void hapusMenu(String kode) {
        validasiKode(kode);

        if (menuRepository.cariKode(kode) == null) {
            throw new IllegalArgumentException(
                    "Menu tidak ditemukan");
        }

        menuRepository.hapus(kode);
    }

    private KategoriMenu ambilKategori(int idKategori) {
        KategoriMenu kategori = kategoriRepository.cariId(idKategori);

        if (kategori == null) {
            throw new IllegalArgumentException(
                    "Kategori tidak ditemukan");
        }

        return kategori;
    }

    private void validasiKode(String kode) {
        if (kode == null || kode.isBlank()) {
            throw new IllegalArgumentException(
                    "Kode menu tidak boleh kosong");
        }
    }
}
