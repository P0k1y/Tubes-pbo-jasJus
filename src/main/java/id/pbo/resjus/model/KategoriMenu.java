
package id.pbo.resjus.model;

public class KategoriMenu {

    private final int idKategori;
    private String namaKategori;

    public KategoriMenu(int id, String nama) {
        if (id <= 0) {
            throw new IllegalArgumentException("ID kategori tidak valid");
        }

        this.idKategori = id;
        setNamaKategori(nama);
    }

    public int getIdKategori() {
        return idKategori;
    }

    public String getNamaKategori() {
        return namaKategori;
    }

    public void setNamaKategori(String namaKategori) {
        if (namaKategori == null || namaKategori.isBlank()) {
            throw new IllegalArgumentException("Nama kategori tidak boleh kosong");
        }

        this.namaKategori = ValidasiKolomDatabase.validasiVarchar(
                namaKategori.trim(), 255, "Nama kategori");
    }

    @Override
    public String toString() {
        return namaKategori;
    }
}
