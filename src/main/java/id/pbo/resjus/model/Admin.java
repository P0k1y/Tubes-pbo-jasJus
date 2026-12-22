package id.pbo.resjus.model;

public class Admin extends Pengguna {
    public Admin(int id, String nama, String username, String passwordHash, boolean aktif) {
        super(id, nama, username, passwordHash, aktif);
    }

    @Override
    public String getPeran() { return "ADMIN"; }
}