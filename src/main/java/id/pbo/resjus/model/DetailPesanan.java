package id.pbo.resjus.model;

import java.math.BigDecimal;
import java.util.Objects;

public class DetailPesanan {
    private int idDetail;
    private final MenuItem menu;
    private int jumlah;
    private final BigDecimal hargaSatuan;
    private String catatan;

    public DetailPesanan(MenuItem menu, int jumlah, String catatan) {
        this.menu = Objects.requireNonNull(menu, "Menu tidak boleh null.");
        if (jumlah <= 0) {
            throw new IllegalArgumentException("Jumlah item harus lebih dari 0.");
        }
        if (!menu.stokCukup(jumlah)) {
            throw new IllegalArgumentException("Stok menu tidak mencukupi.");
        }
        this.jumlah = jumlah;
        this.hargaSatuan = menu.getHarga();
        this.catatan = normalisasiCatatan(catatan);
    }

    public BigDecimal hitungSubtotal() {
        return hargaSatuan.multiply(BigDecimal.valueOf(jumlah));
    }

    /** Alias ringkas untuk {@link #hitungSubtotal()}. */
    public BigDecimal subtotal() {
        return hitungSubtotal();
    }

    public void ubahJumlah(int jumlahBaru) {
        if (jumlahBaru <= 0) {
            throw new IllegalArgumentException("Jumlah item harus lebih dari 0.");
        }
        if (!menu.stokCukup(jumlahBaru)) {
            throw new IllegalArgumentException("Stok menu tidak mencukupi.");
        }
        this.jumlah = jumlahBaru;
    }

    public void setCatatan(String catatan) {
        this.catatan = normalisasiCatatan(catatan);
    }

    public void kurangiStok() {
        menu.kurangiStok(jumlah);
    }

    private static String normalisasiCatatan(String catatan) {
        return catatan == null || catatan.isBlank() ? null : catatan.trim();
    }

    public int getIdDetail() { return idDetail; }
    public void setIdDetail(int idDetail) {
        if (idDetail <= 0) {
            throw new IllegalArgumentException("ID detail pesanan harus lebih dari 0.");
        }
        this.idDetail = idDetail;
    }
    public MenuItem getMenu() { return menu; }
    public int getJumlah() { return jumlah; }
    public BigDecimal getHargaSatuan() { return hargaSatuan; }
    public String getCatatan() { return catatan; }
}
