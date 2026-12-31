package id.pbo.resjus.model;

import java.math.BigDecimal;

public class MenuItem {
    private final int idMenu;
    private final String kodeMenu;
    private String nama;
    private KategoriMenu kategori;
    private BigDecimal harga;
    private int stok;
    private boolean tersedia;

    public MenuItem(
            int idMenu,
            String kodeMenu,
            String nama,
            KategoriMenu kategori,
            BigDecimal harga,
            int stok,
            boolean tersedia) {
        if (idMenu <= 0) {
            throw new IllegalArgumentException("ID menu harus lebih besar dari 0");
        }

        if (kodeMenu == null || kodeMenu.isBlank()) {
            throw new IllegalArgumentException("Kode menu tidak boleh kosong");
        }

        validasi(nama, kategori, harga, stok);

        this.idMenu = idMenu;
        this.kodeMenu = ValidasiKolomDatabase.validasiVarchar(
                kodeMenu.trim(), 255, "Kode menu");
        this.nama = ValidasiKolomDatabase.validasiVarchar(
                nama.trim(), 255, "Nama menu");
        this.kategori = kategori;
        this.harga = ValidasiKolomDatabase.normalisasiDecimal(
                harga, 12, 2, "Harga menu");
        this.stok = stok;
        this.tersedia = tersedia;
    }

    private void validasi(
            String nama,
            KategoriMenu kategori,
            BigDecimal harga,
            int stok) {
        if (nama == null || nama.isBlank()) {
            throw new IllegalArgumentException("Nama menu tidak boleh kosong");
        }

        if (kategori == null) {
            throw new IllegalArgumentException("Kategori harus dipilih");
        }

        if (harga == null || harga.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Harga harus lebih besar dari 0");
        }
        ValidasiKolomDatabase.normalisasiDecimal(harga, 12, 2, "Harga menu");

        if (stok < 0) {
            throw new IllegalArgumentException("Stok tidak boleh negatif");
        }
    }

    public void ubahData(
            String nama,
            KategoriMenu kategori,
            BigDecimal harga,
            int stok) {
        validasi(nama, kategori, harga, stok);

        this.nama = ValidasiKolomDatabase.validasiVarchar(
                nama.trim(), 255, "Nama menu");
        this.kategori = kategori;
        this.harga = ValidasiKolomDatabase.normalisasiDecimal(
                harga, 12, 2, "Harga menu");
        this.stok = stok;
    }

    public void tambahStok(int jumlah) {
        if (jumlah <= 0) {
            throw new IllegalArgumentException(
                    "Jumlah harus lebih besar dari 0");
        }

        try {
            stok = Math.addExact(stok, jumlah);
        } catch (ArithmeticException ex) {
            throw new IllegalArgumentException(
                    "Jumlah stok melebihi batas maksimum");
        }
    }

    public void kurangiStok(int jumlah) {
        if (!stokCukup(jumlah)) {
            throw new IllegalArgumentException("Stok tidak mencukupi");
        }

        stok -= jumlah;
    }

    public boolean stokCukup(int jumlah) {
        return jumlah > 0 && jumlah <= stok;
    }

    public int getIdMenu() {
        return idMenu;
    }

    public String getKodeMenu() {
        return kodeMenu;
    }

    public String getNama() {
        return nama;
    }

    public KategoriMenu getKategori() {
        return kategori;
    }

    public BigDecimal getHarga() {
        return harga;
    }

    public int getStok() {
        return stok;
    }

    public boolean isTersedia() {
        return tersedia;
    }

    public void setTersedia(boolean tersedia) {
        this.tersedia = tersedia;
    }
}
