package id.pbo.resjus.model;

public class MenuTerlaris {

    private final String namaMenu;
    private final int jumlahTerjual;

    public MenuTerlaris(String namaMenu, int jumlahTerjual) {

        if (namaMenu == null || namaMenu.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "Nama menu wajib diisi.");
        }

        if (jumlahTerjual < 0) {
            throw new IllegalArgumentException(
                    "Jumlah terjual tidak boleh negatif.");
        }

        this.namaMenu = namaMenu;
        this.jumlahTerjual = jumlahTerjual;
    }

    public String getNamaMenu() {
        return namaMenu;
    }

    public int getJumlahTerjual() {
        return jumlahTerjual;
    }
}
