package id.pbo.resjus;

import id.pbo.resjus.model.Kasir;
import id.pbo.resjus.service.StrukFormatter;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class StrukFormatterTest {

    private StrukFormatter formatter;

    @BeforeEach
    void setUp() {
        formatter = new StrukFormatter();
    }

    private StrukFormatter.Data buatData() {
        return new StrukFormatter.Data(
                "007",
                LocalDateTime.of(2026, 12, 14, 14, 30),
                new Kasir("K001", "Budi"),
                "DINE_IN",
                "12",
                List.of(
                        new StrukFormatter.Item(
                                "M001",
                                "Nasi Goreng",
                                2,
                                new BigDecimal("25000"),
                                "Pedas"),
                        new StrukFormatter.Item(
                                "D001",
                                "Es Teh",
                                2,
                                new BigDecimal("8000"),
                                null)),
                new BigDecimal("66000"),
                BigDecimal.ZERO,
                new BigDecimal("66000"),
                "TUNAI",
                new BigDecimal("100000"),
                new BigDecimal("34000"));
    }

    @Test
    void formatMemuatInformasiAntrean() {
        String hasil = formatter.format(buatData());

        assertTrue(hasil.contains("007"));
        assertTrue(hasil.contains("DINE_IN"));
        assertTrue(hasil.contains("12"));
    }

    @Test
    void formatMemuatInformasiKasir() {
        String hasil = formatter.format(buatData());

        assertTrue(hasil.contains("Budi"));
    }

    @Test
    void formatMemuatRincianMenu() {
        String hasil = formatter.format(buatData());

        assertTrue(hasil.contains("Nasi Goreng"));
        assertTrue(hasil.contains("Es Teh"));
        assertTrue(hasil.contains("M001"));
        assertTrue(hasil.contains("Pedas"));
    }

    @Test
    void formatMemuatInformasiPembayaran() {
        String hasil = formatter.format(buatData());

        assertTrue(hasil.contains("Subtotal"));
        assertTrue(hasil.contains("Diskon"));
        assertTrue(hasil.contains("TOTAL"));
        assertTrue(hasil.contains("TUNAI"));
        assertTrue(hasil.contains("100.000"));
        assertTrue(hasil.contains("34.000"));
    }

    @Test
    void itemMenghitungSubtotalDenganBenar() {
        StrukFormatter.Item item = new StrukFormatter.Item(
                "M001",
                "Nasi Goreng",
                2,
                new BigDecimal("25000"),
                null);

        assertEquals(
                new BigDecimal("50000"),
                item.subtotal());
    }

    @Test
    void itemMenolakJumlahTidakValid() {
        assertThrows(
                IllegalArgumentException.class,
                () -> new StrukFormatter.Item(
                        "M001",
                        "Nasi Goreng",
                        0,
                        new BigDecimal("25000"),
                        null));
    }

    @Test
    void pembayaranNonTunaiTidakMenampilkanKembalian() {
        StrukFormatter.Data data = new StrukFormatter.Data(
                "008",
                LocalDateTime.of(2026, 12, 14, 15, 0),
                new Kasir("K001", "Budi"),
                "TAKEAWAY",
                null,
                List.of(
                        new StrukFormatter.Item(
                                "D001",
                                "Es Teh",
                                1,
                                new BigDecimal("8000"),
                                null)),
                new BigDecimal("8000"),
                BigDecimal.ZERO,
                new BigDecimal("8000"),
                "NON_TUNAI",
                null,
                null);

        String hasil = formatter.format(data);

        assertTrue(hasil.contains("NON_TUNAI"));
        assertFalse(hasil.contains("Kembalian"));
    }

    @Test
    void dataStrukMenolakDaftarItemKosong() {
        assertThrows(
                IllegalArgumentException.class,
                () -> new StrukFormatter.Data(
                        "001",
                        LocalDateTime.now(),
                        new Kasir("K001", "Budi"),
                        "TAKEAWAY",
                        null,
                        List.of(),
                        BigDecimal.ZERO,
                        BigDecimal.ZERO,
                        BigDecimal.ZERO,
                        "NON_TUNAI",
                        null,
                        null));
    }

    @Test
    void formatMemuatInformasiPembayaranLengkap() {
        LocalDateTime waktuBayar = LocalDateTime.of(2026, 12, 14, 14, 45);

        StrukFormatter.Data data = new StrukFormatter.Data(
                "009",
                LocalDateTime.of(2026, 12, 14, 14, 30),
                new Kasir("K001", "Budi"),
                "TAKEAWAY",
                null,
                List.of(
                        new StrukFormatter.Item(
                                "M001",
                                "Nasi Goreng",
                                1,
                                new BigDecimal("10000"),
                                null)),
                new BigDecimal("10000"),
                BigDecimal.ZERO,
                new BigDecimal("1100"),
                new BigDecimal("500"),
                new BigDecimal("11600"),
                "QRIS",
                null,
                null,
                "REF-001",
                waktuBayar,
                "LUNAS");

        String hasil = formatter.format(data);

        assertTrue(hasil.contains("Pajak"));
        assertTrue(hasil.contains("Service Charge"));
        assertTrue(hasil.contains("11.600"));
        assertTrue(hasil.contains("QRIS"));
        assertTrue(hasil.contains("LUNAS"));
        assertTrue(hasil.contains("REF-001"));
        assertTrue(hasil.contains("Waktu Bayar"));
    }

    @Test
    void dataStrukMenolakPajakNegatif() {
        assertThrows(
                IllegalArgumentException.class,
                () -> new StrukFormatter.Data(
                        "009",
                        LocalDateTime.of(2026, 12, 14, 14, 30),
                        new Kasir("K001", "Budi"),
                        "TAKEAWAY",
                        null,
                        List.of(
                                new StrukFormatter.Item(
                                        "M001",
                                        "Nasi Goreng",
                                        1,
                                        new BigDecimal("10000"),
                                        null)),
                        new BigDecimal("10000"),
                        BigDecimal.ZERO,
                        new BigDecimal("-1000"),
                        BigDecimal.ZERO,
                        new BigDecimal("9000"),
                        "QRIS",
                        null,
                        null,
                        null,
                        null,
                        "LUNAS"));
    }
}
