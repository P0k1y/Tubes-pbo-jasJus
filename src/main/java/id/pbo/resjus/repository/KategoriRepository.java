package id.pbo.resjus.repository;

import java.util.List;
import id.pbo.resjus.model.KategoriMenu;

public interface KategoriRepository {

    List<KategoriMenu> semuaKategori();

    KategoriMenu cariId(int id);

    KategoriMenu cariNama(String nama);

    KategoriMenu simpan(String nama);

    void perbarui(KategoriMenu kategori);

    void hapus(int id);
}
