package id.pbo.resjus.repository;

import java.util.List;

import id.pbo.resjus.model.Pesanan;
import id.pbo.resjus.model.StatusPesanan;

public interface PesananRepository {

    /** Mengembalikan daftar pesanan berstatus DIPROSES dan SIAP urut antrean. */
    List<Pesanan> cariAntreanAktif();

    /** Memperbarui status pesanan di penyimpanan (DIPROSES -> SIAP -> SELESAI). */
    void perbaruiStatus(int idPesanan, StatusPesanan statusBaru, Integer idKoki);
}
