package id.pbo.resjus.repository;

import java.util.ArrayList;
import java.util.List;

import id.pbo.resjus.model.MenuItem;

public class MenuRepositoryMemori implements MenuRepository {
    private final ArrayList<MenuItem> daftar = new ArrayList<>();

    @Override
    public List<MenuItem> semuaMenu() {
        return new ArrayList<>(daftar); // salinan, agar daftar asli tidak bisa diubah dari luar
    }

    @Override
    public MenuItem cariKode(String kode) {
        if (kode == null)
            return null;
        for (MenuItem m : daftar) {
            if (m.getKodeMenu().equalsIgnoreCase(kode.trim())) {
                return m;
            }
        }
        return null;
    }

    @Override
    public List<MenuItem> cari(String kataKunci) {
        if (kataKunci == null || kataKunci.isBlank()) {
            return semuaMenu();
        }
        String k = kataKunci.trim().toLowerCase();
        List<MenuItem> hasil = new ArrayList<>();
        for (MenuItem m : daftar) {
            if (m.getKodeMenu().toLowerCase().contains(k)
                    || m.getNama().toLowerCase().contains(k)) {
                hasil.add(m);
            }
        }
        return hasil;
    }

    @Override
    public void simpan(MenuItem menu) {
        if (cariKode(menu.getKodeMenu()) != null) {
            throw new IllegalArgumentException("Kode menu sudah ada");
        }
        daftar.add(menu);
    }

    @Override
    public void perbarui(MenuItem menu) {
        for (int i = 0; i < daftar.size(); i++) {
            if (daftar.get(i).getKodeMenu().equalsIgnoreCase(menu.getKodeMenu())) {
                daftar.set(i, menu);
                return;
            }
        }
        throw new IllegalArgumentException("Menu tidak ditemukan");
    }

    @Override
    public boolean digunakanDalamPesanan(int idMenu) {
        // Repository memori belum mengelola data pesanan.
        return false;
    }

    @Override
    public void hapus(String kode) {
        MenuItem m = cariKode(kode);
        if (m == null) {
            throw new IllegalArgumentException("Menu tidak ditemukan");
        }
        daftar.remove(m);
    }
}