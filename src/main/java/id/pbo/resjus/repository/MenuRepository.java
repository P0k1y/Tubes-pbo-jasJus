package id.pbo.resjus.repository;

import java.util.List;
import id.pbo.resjus.model.MenuItem;

public interface MenuRepository {

    List<MenuItem> semuaMenu();

    MenuItem cariKode(String kode);

    List<MenuItem> cari(String kataKunci);

    void simpan(MenuItem menu);

    void perbarui(MenuItem menu);

    void hapus(String kode);
}
