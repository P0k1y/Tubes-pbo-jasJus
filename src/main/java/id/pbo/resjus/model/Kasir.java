package id.pbo.resjus.model;

public class Kasir {
    private String idKasir;
    private String nama;

    public Kasir (String idKasir, String nama) {
        this.idKasir = idKasir;
        this.nama = nama;
    }

    public String getIdKasir() {
        return idKasir;
    }

    public String getNama() {
        return nama;
    }
}
