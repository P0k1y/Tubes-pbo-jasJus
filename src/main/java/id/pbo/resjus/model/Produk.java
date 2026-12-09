package id.pbo.resjus.model;

public class Produk {
    private String kodeProduk;
    private String nama;
    private String kategori;
    private double harga;
    private int stok;

    public Produk (String kodeProduk, String nama, String kategori, double harga, int stok) {
        this.kodeProduk = kodeProduk;
        this.nama = nama;
        this.kategori = kategori;
        this.harga = harga;
        this.stok = stok;
    }

    public String getKodeProduk() {
        return kodeProduk;
    }

    public String getNama() {
        return nama;
    }

    public String getKategori() {
        return kategori;
    }

    public double getHarga() {
        return harga;
    }

    public int getStok() {
        return stok;
    }

    public void ubahData(String nama, String kategori, double harga, int stok) {
        try {
            
        } catch (Exception e) {
            // TODO: handle exception
        }
    }

    public void tambahStok(int jumlah) {
        //
    }
    
    public boolean kurangiStok(int jumlah) {
        return false;
    }

    public boolean stokCukup(int jumlah) {
        return false;
    }
}