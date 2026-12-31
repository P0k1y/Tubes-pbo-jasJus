package id.pbo.resjus.model;

import org.mindrot.jbcrypt.BCrypt;

public abstract class Pengguna {

    private final int idPengguna;
    private String nama;
    private final String username;
    private final String passwordHash;
    private boolean aktif;

    protected Pengguna(
            int idPengguna,
            String nama,
            String username,
            String passwordHash,
            boolean aktif) {
        if (nama == null) {
            throw new IllegalArgumentException("Nama pengguna tidak boleh null.");
        }
        if (username == null || username.isBlank()) {
            throw new IllegalArgumentException("Username tidak boleh kosong");
        }
        ValidasiKolomDatabase.validasiVarchar(nama, 255, "Nama pengguna");
        ValidasiKolomDatabase.validasiVarchar(username, 255, "Username");
        if (passwordHash == null) {
            throw new IllegalArgumentException("Password hash tidak boleh null.");
        }
        ValidasiKolomDatabase.validasiVarchar(passwordHash, 60, "Password hash");
        this.idPengguna = idPengguna;
        this.nama = nama;
        this.username = username;
        this.passwordHash = passwordHash;
        this.aktif = aktif;
    }

    /** True jika akun aktif serta username dan password (bcrypt) cocok. */
    public boolean cekLogin(String user, String pass) {
        if (!aktif || user == null || pass == null || passwordHash == null) {
            return false;
        }
        if (!username.equals(user)) {
            return false;
        }
        try {
            return BCrypt.checkpw(pass, passwordHash);
        } catch (IllegalArgumentException e) {
            return false; // format hash tidak valid
        }
    }

    /** Membuat hash bcrypt untuk disimpan di kolom password_hash. */
    public static String hash(String teks) {
        return BCrypt.hashpw(teks, BCrypt.gensalt());
    }

    public abstract String getPeran();

    public int getIdPengguna() { return idPengguna; }
    public String getNama() { return nama; }
    public void setNama(String nama) {
        if (nama == null) {
            throw new IllegalArgumentException("Nama pengguna tidak boleh null.");
        }
        this.nama = ValidasiKolomDatabase.validasiVarchar(nama, 255, "Nama pengguna");
    }
    public String getUsername() { return username; }
    public boolean isAktif() { return aktif; }
    public void setAktif(boolean aktif) { this.aktif = aktif; }
}