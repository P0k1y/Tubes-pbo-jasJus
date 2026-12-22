package id.pbo.resjus.model;

public class Koki extends Pengguna {
    public Koki(int id, String nama, String username, String passwordHash, boolean aktif) {
        super(id, nama, username, passwordHash, aktif);
    }

    @Override
    public String getPeran() { return "KOKI"; }
}