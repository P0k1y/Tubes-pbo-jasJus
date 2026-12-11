package id.pbo.resjus.model;

public class KategoriMenu {
    private int idKategori;
    private String namaKategori;

    public KategoriMenu (int id, String nama) {

        // Validasi nama kategori makanan atau minuman
        if (nama == null || nama.isBlank()) {
            throw new IllegalArgumentException("Nama kategori tidak boleh kosong");
        }

        this.idKategori = id;
        this.namaKategori = nama;
    }

    public int getIdKategori() {
        return idKategori;
    }

    public String getNamaKategori() {
        return namaKategori;
    }

    public void setNamaKategori(String namaKategori) {
        //
    }

    @Override
    public String toString() {
        // TODO Auto-generated method stub
        return super.toString();
    }
}
