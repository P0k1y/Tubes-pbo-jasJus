package id.pbo.resjus.model;

public class Kasir extends Pengguna {

    private final String idKasir;

    public Kasir(
            int id,
            String nama,
            String username,
            String passwordHash,
            boolean aktif) {
        super(id, nama, username, passwordHash, aktif);
        this.idKasir = String.valueOf(id);
    }

    /** Konstruktor ringkas tanpa akun login (struk dan pengujian). */
    public Kasir(String idKasir, String nama) {
        super(0, nama, idKasir, null, true);
        this.idKasir = idKasir;
    }

    public String getIdKasir() {
        return idKasir;
    }

    @Override
    public String getPeran() {
        return "KASIR";
    }
}