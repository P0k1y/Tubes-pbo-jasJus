package id.pbo.resjus.model;

public class Kasir extends Pengguna {

    private static final String PASSWORD_HASH_TANPA_LOGIN = "!NO_LOGIN!";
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

    /** Konstruktor untuk proyeksi antrean yang tidak memuat kredensial login. */
    public Kasir(int id, String nama, String username, boolean aktif) {
        this(id, nama, username, PASSWORD_HASH_TANPA_LOGIN, aktif);
    }

    /** Konstruktor ringkas tanpa akun login (struk dan pengujian). */
    public Kasir(String idKasir, String nama) {
        super(0, nama, idKasir, PASSWORD_HASH_TANPA_LOGIN, true);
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