package id.pbo.resjus.repository;

import java.util.ArrayList;
import java.util.List;

import id.pbo.resjus.model.KategoriMenu;

public class KategoriRepositoryMemori implements KategoriRepository {

    private final List<KategoriMenu> daftar = new ArrayList<>();
    private int idBerikutnya = 1;

    @Override
    public List<KategoriMenu> semuaKategori() {
        return new ArrayList<>(daftar);
    }

    @Override
    public KategoriMenu cariId(int id) {
        for (KategoriMenu kategori : daftar) {
            if (kategori.getIdKategori() == id) {
                return kategori;
            }
        }

        return null;
    }

    @Override
    public KategoriMenu cariNama(String nama) {
        if (nama == null || nama.isBlank()) {
            return null;
        }

        for (KategoriMenu kategori : daftar) {
            if (kategori.getNamaKategori()
                    .equalsIgnoreCase(nama.trim())) {
                return kategori;
            }
        }

        return null;
    }

    @Override
    public KategoriMenu simpan(String nama) {
        if (nama == null || nama.isBlank()) {
            throw new IllegalArgumentException(
                    "Nama kategori tidak boleh kosong");
        }

        if (cariNama(nama) != null) {
            throw new IllegalArgumentException(
                    "Nama kategori sudah digunakan");
        }

        KategoriMenu kategori = new KategoriMenu(
                idBerikutnya++,
                nama);

        daftar.add(kategori);

        return kategori;
    }

    @Override
    public void perbarui(KategoriMenu kategori) {
        if (kategori == null) {
            throw new IllegalArgumentException(
                    "Kategori tidak boleh null");
        }

        KategoriMenu kategoriLama = cariId(
                kategori.getIdKategori());

        if (kategoriLama == null) {
            throw new IllegalArgumentException(
                    "Kategori tidak ditemukan");
        }

        KategoriMenu duplikat = cariNama(
                kategori.getNamaKategori());

        if (duplikat != null
                && duplikat.getIdKategori() != kategori.getIdKategori()) {
            throw new IllegalArgumentException(
                    "Nama kategori sudah digunakan");
        }

        kategoriLama.setNamaKategori(
                kategori.getNamaKategori());
    }

    @Override
    public void hapus(int id) {
        KategoriMenu kategori = cariId(id);

        if (kategori == null) {
            throw new IllegalArgumentException(
                    "Kategori tidak ditemukan");
        }

        daftar.remove(kategori);
    }
}
