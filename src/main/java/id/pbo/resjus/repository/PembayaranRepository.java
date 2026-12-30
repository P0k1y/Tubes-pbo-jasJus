package id.pbo.resjus.repository;

import java.time.LocalDate;

import id.pbo.resjus.model.Pembayaran;
import id.pbo.resjus.model.Pesanan;

public interface PembayaranRepository {

    /**
     * Menyimpan pesanan, detail pesanan, pembayaran, dan pengurangan stok
     * secara atomik dalam satu transaksi setelah pembayaran terkonfirmasi LUNAS.
     * Implementasi tidak boleh mengubah state objek memori sebelum commit berhasil.
     */
    HasilSimpan simpan(Pesanan pesanan, Pembayaran pembayaran);

    record HasilSimpan(
            int idPesanan,
            int idPembayaran,
            int nomorAntrean,
            LocalDate tanggalAntrean) {
    }
}
