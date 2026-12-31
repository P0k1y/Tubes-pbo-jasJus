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
        this.hargaSatuan = ValidasiKolomDatabase.normalisasiDecimal(
                menu.getHarga(), 12, 2, "Harga satuan");
        this.catatan = normalisasiCatatan(catatan);
    }

    private DetailPesanan(
            int idDetail,
            MenuItem menu,
            int jumlah,
            BigDecimal hargaSatuan,
            String catatan) {
        this.idDetail = idDetail;
        this.menu = Objects.requireNonNull(menu, "Menu tidak boleh null.");
        if (jumlah <= 0) {
            throw new IllegalArgumentException("Jumlah item harus lebih dari 0.");
        }
        if (hargaSatuan == null || hargaSatuan.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Harga satuan harus lebih dari 0.");
        }
        this.jumlah = jumlah;
        this.hargaSatuan = ValidasiKolomDatabase.normalisasiDecimal(
                hargaSatuan, 12, 2, "Harga satuan");
        this.catatan = normalisasiCatatan(catatan);
    }

    /** Factory untuk merekonstruksi detail pesanan tersimpan dari database tanpa validasi stok ulang. */
    public static DetailPesanan dariDatabase(
            int idDetail,
            MenuItem menu,
            int jumlah,
            BigDecimal hargaSatuan,
            String catatan) {
        if (idDetail <= 0) {
            throw new IllegalArgumentException(
                    "ID detail pesanan tersimpan harus lebih dari 0.");
        }
        return new DetailPesanan(idDetail, menu, jumlah, hargaSatuan, catatan);
    }

    /** Membuat salinan independen detail pesanan untuk snapshot transaksi. */
    public DetailPesanan salin() {
        return new DetailPesanan(idDetail, menu, jumlah, hargaSatuan, catatan);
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
        return catatan == null || catatan.isBlank()
                ? null
                : ValidasiKolomDatabase.validasiText(catatan.trim(), "Catatan item");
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
