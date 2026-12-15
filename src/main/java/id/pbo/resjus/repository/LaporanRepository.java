package id.pbo.resjus.repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import id.pbo.resjus.model.LaporanTransaksi;
import id.pbo.resjus.model.MenuTerlaris;

public interface LaporanRepository {

    List<LaporanRepository> cariTransaksi(
            LocalDate tanggalAwal,
            LocalDate tanggalAkhir);

    BigDecimal hitungPendapatanLunas(
            LocalDate tanggalAwal,
            LocalDate tanggalAkhir);

    List<MenuTerlaris> cariMenuTerlaris(
            LocalDate tanggalAwal,
            LocalDate tanggalAkhir);
}
