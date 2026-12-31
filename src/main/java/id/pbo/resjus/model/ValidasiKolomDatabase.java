package id.pbo.resjus.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

final class ValidasiKolomDatabase {
    private static final int BATAS_TEXT_BYTE = 65_535;

    private ValidasiKolomDatabase() {
    }

    static String validasiVarchar(String nilai, int batasKarakter, String namaKolom) {
        if (nilai.codePointCount(0, nilai.length()) > batasKarakter) {
            throw new IllegalArgumentException(
                    namaKolom + " melebihi batas " + batasKarakter + " karakter.");
        }
        return nilai;
    }

    static String validasiText(String nilai, String namaKolom) {
        if (nilai.getBytes(StandardCharsets.UTF_8).length > BATAS_TEXT_BYTE) {
            throw new IllegalArgumentException(
                    namaKolom + " melebihi kapasitas kolom TEXT.");
        }
        return nilai;
    }

    static BigDecimal normalisasiDecimal(
            BigDecimal nilai,
            int presisi,
            int skala,
            String namaKolom) {
        if (nilai == null) {
            throw new IllegalArgumentException(namaKolom + " tidak boleh kosong.");
        }

        BigDecimal nilaiTernormalisasi;
        try {
            nilaiTernormalisasi = nilai.setScale(skala, RoundingMode.UNNECESSARY);
        } catch (ArithmeticException ex) {
            throw new IllegalArgumentException(
                    namaKolom + " tidak boleh memiliki lebih dari " + skala
                            + " angka desimal.", ex);
        }

        int digitSebelumDesimal =
                nilaiTernormalisasi.precision() - nilaiTernormalisasi.scale();
        if (digitSebelumDesimal > presisi - skala
                || nilaiTernormalisasi.precision() > presisi) {
            throw new IllegalArgumentException(
                    namaKolom + " melebihi kapasitas kolom DECIMAL("
                            + presisi + ", " + skala + ").");
        }
        return nilaiTernormalisasi;
    }

    static LocalDateTime normalisasiDatetime6(LocalDateTime nilai) {
        return nilai == null ? null : nilai.truncatedTo(ChronoUnit.MICROS);
    }
}
