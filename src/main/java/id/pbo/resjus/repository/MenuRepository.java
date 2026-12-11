package id.pbo.resjus.repository;

import java.util.List;

import id.pbo.resjus.model.MenuItem;

public interface MenuRepository {
    List<MenuItem> semuaMenu();
    MenuItem cariKode(String kode);          // null jika tidak ditemukan
    List<MenuItem> cari(String kataKunci);   // cocok di kode atau nama
    void simpan(MenuItem menu);              // tolak kode duplikat
    void perbarui(MenuItem menu);            // kode harus sudah ada
    void hapus(String kode);                 // kode harus sudah ada
}