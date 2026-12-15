
package id.pbo.resjus.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

import id.pbo.resjus.model.LaporanTransaksi;
import id.pbo.resjus.model.MenuTerlaris;
import id.pbo.resjus.repository.LaporanRepository;

public class LaporanService {

    private final LaporanRepository repo;

    public LaporanService(LaporanRepository repo) {
        this.repo = Objects.requireNonNull(
                repo,
                "Repository laporan tidak boleh kosong.");
    }

    public List<LaporanRepository> semuaTransaksi(
            LocalDate tanggalAwal,
            LocalDate tanggalAkhir) {

        validasiTanggal(tanggalAwal, tanggalAkhir);

        return repo.cariTransaksi(tanggalAwal, tanggalAkhir);
    }

    public BigDecimal totalPendapatan(
            LocalDate tanggalAwal,
            LocalDate tanggalAkhir) {

        validasiTanggal(tanggalAwal, tanggalAkhir);

        BigDecimal total = repo.hitungPendapatanLunas(
                tanggalAwal,
                tanggalAkhir);

        if (total == null) {
            return BigDecimal.ZERO;
        }

        return total;
    }

    public List<MenuTerlaris> menuTerlaris(
            LocalDate tanggalAwal,
            LocalDate tanggalAkhir) {

        validasiTanggal(tanggalAwal, tanggalAkhir);

        return repo.cariMenuTerlaris(tanggalAwal, tanggalAkhir);
    }

    private void validasiTanggal(
            LocalDate tanggalAwal,
            LocalDate tanggalAkhir) {

        if (tanggalAwal == null || tanggalAkhir == null) {
            throw new IllegalArgumentException(
                    "Tanggal awal dan tanggal akhir wajib diisi.");
        }

        if (tanggalAwal.isAfter(tanggalAkhir)) {
            throw new IllegalArgumentException(
                    "Tanggal awal tidak boleh melewati tanggal akhir.");
        }
    }
}
