
package id.pbo.resjus.service;

import id.pbo.resjus.model.Kasir;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

public class StrukFormatter {

    private static final DateTimeFormatter FORMAT_TANGGAL = DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm");

    private static final String GARIS = "------------------------------------------";

    /**
     * Mengubah data transaksi menjadi teks struk.
     */
    public String format(Data data) {
        Objects.requireNonNull(
                data,
                "Data struk tidak boleh null");

        StringBuilder hasil = new StringBuilder();

        hasil.append("                 RESJUS\n");
        hasil.append("             BUKTI PEMBAYARAN\n");
        hasil.append(GARIS).append("\n");

        hasil.append("No. Antrean : ")
                .append(data.getNomorAntrean())
                .append("\n");

        hasil.append("Tanggal     : ")
                .append(data.getWaktuPesan().format(FORMAT_TANGGAL))
                .append("\n");

        hasil.append("Kasir       : ")
                .append(data.getKasir().getNama())
                .append("\n");

        hasil.append("Tipe Pesanan: ")
                .append(data.getTipePesanan())
                .append("\n");

        if (data.getNomorMeja() != null
                && !data.getNomorMeja().isBlank()) {

            hasil.append("Nomor Meja  : ")
                    .append(data.getNomorMeja())
                    .append("\n");
        }

        hasil.append(GARIS).append("\n");
        hasil.append("RINCIAN PESANAN\n");
        hasil.append(GARIS).append("\n");

        for (Item item : data.getItems()) {

            hasil.append(item.getNamaMenu())
                    .append(" (")
                    .append(item.getKodeMenu())
                    .append(")\n");

            hasil.append("  ")
                    .append(item.getJumlah())
                    .append(" x ")
                    .append(rupiah(item.getHargaSatuan()))
                    .append(" = ")
                    .append(rupiah(item.subtotal()))
                    .append("\n");

            if (item.getCatatan() != null
                    && !item.getCatatan().isBlank()) {

                hasil.append("  Catatan: ")
                        .append(item.getCatatan())
                        .append("\n");
            }
        }

        hasil.append(GARIS).append("\n");

        hasil.append("Subtotal       : ")
                .append(rupiah(data.getSubtotal()))
                .append("\n");

        hasil.append("Diskon         : ")
                .append(rupiah(data.getDiskon()))
                .append("\n");

        hasil.append("Pajak          : ")
                .append(rupiah(data.getPajak()))
                .append("\n");

        hasil.append("Service Charge : ")
                .append(rupiah(data.getServiceCharge()))
                .append("\n");

        hasil.append("TOTAL          : ")
                .append(rupiah(data.getTotal()))
                .append("\n");

        hasil.append(GARIS).append("\n");

        hasil.append("Metode Bayar   : ")
                .append(data.getMetodePembayaran())
                .append("\n");

        if (data.getStatusPembayaran() != null) {

            hasil.append("Status Bayar   : ")
                    .append(data.getStatusPembayaran())
                    .append("\n");
        }

        if (data.getWaktuBayar() != null) {

            hasil.append("Waktu Bayar    : ")
                    .append(data.getWaktuBayar().format(FORMAT_TANGGAL))
                    .append("\n");
        }

        if (data.getKodeReferensi() != null) {

            hasil.append("Kode Referensi : ")
                    .append(data.getKodeReferensi())
                    .append("\n");
        }

        if (data.getUangDiterima() != null) {

            hasil.append("Uang Diterima  : ")
                    .append(rupiah(data.getUangDiterima()))
                    .append("\n");

            hasil.append("Kembalian      : ")
                    .append(rupiah(data.getKembalian()))
                    .append("\n");
        }

        hasil.append(GARIS).append("\n");
        hasil.append("       Terima kasih telah berkunjung!\n");
        hasil.append("              RESJUS\n");

        return hasil.toString();
    }

    /**
     * Mengubah nominal menjadi format Rupiah.
     */
    private String rupiah(BigDecimal nilai) {

        NumberFormat format = NumberFormat.getCurrencyInstance(
                Locale.forLanguageTag("id-ID"));

        return format.format(nilai);
    }

    /**
     * Menyimpan informasi satu item pesanan.
     */
    public static class Item {

        private final String kodeMenu;
        private final String namaMenu;
        private final int jumlah;
        private final BigDecimal hargaSatuan;
        private final String catatan;

        public Item(
                String kodeMenu,
                String namaMenu,
                int jumlah,
                BigDecimal hargaSatuan,
                String catatan) {

            if (kodeMenu == null || kodeMenu.isBlank()) {
                throw new IllegalArgumentException(
                        "Kode menu tidak boleh kosong");
            }

            if (namaMenu == null || namaMenu.isBlank()) {
                throw new IllegalArgumentException(
                        "Nama menu tidak boleh kosong");
            }

            if (jumlah <= 0) {
                throw new IllegalArgumentException(
                        "Jumlah menu harus lebih besar dari 0");
            }

            if (hargaSatuan == null
                    || hargaSatuan.compareTo(BigDecimal.ZERO) <= 0) {

                throw new IllegalArgumentException(
                        "Harga satuan harus lebih besar dari 0");
            }

            this.kodeMenu = kodeMenu.trim();
            this.namaMenu = namaMenu.trim();
            this.jumlah = jumlah;
            this.hargaSatuan = hargaSatuan;
            this.catatan = catatan;
        }

        public String getKodeMenu() {
            return kodeMenu;
        }

        public String getNamaMenu() {
            return namaMenu;
        }

        public int getJumlah() {
            return jumlah;
        }

        public BigDecimal getHargaSatuan() {
            return hargaSatuan;
        }

        public String getCatatan() {
            return catatan;
        }

        public BigDecimal subtotal() {
            return hargaSatuan.multiply(
                    BigDecimal.valueOf(jumlah));
        }
    }

    /**
     * Menyimpan seluruh data transaksi untuk kebutuhan struk.
     */
    public static class Data {

        private final String nomorAntrean;
        private final LocalDateTime waktuPesan;
        private final Kasir kasir;
        private final String tipePesanan;
        private final String nomorMeja;
        private final List<Item> items;

        private final BigDecimal subtotal;
        private final BigDecimal diskon;
        private final BigDecimal pajak;
        private final BigDecimal serviceCharge;
        private final BigDecimal total;

        private final String metodePembayaran;
        private final BigDecimal uangDiterima;
        private final BigDecimal kembalian;

        private final String kodeReferensi;
        private final LocalDateTime waktuBayar;
        private final String statusPembayaran;

        /**
         * Constructor lama.
         * Dipertahankan agar kode dan pengujian sebelumnya
         * tetap kompatibel.
         */
        public Data(
                String nomorAntrean,
                LocalDateTime waktuPesan,
                Kasir kasir,
                String tipePesanan,
                String nomorMeja,
                List<Item> items,
                BigDecimal subtotal,
                BigDecimal diskon,
                BigDecimal total,
                String metodePembayaran,
                BigDecimal uangDiterima,
                BigDecimal kembalian) {

            this(
                    nomorAntrean,
                    waktuPesan,
                    kasir,
                    tipePesanan,
                    nomorMeja,
                    items,
                    subtotal,
                    diskon,
                    BigDecimal.ZERO,
                    BigDecimal.ZERO,
                    total,
                    metodePembayaran,
                    uangDiterima,
                    kembalian,
                    null,
                    null,
                    null);
        }

        /**
         * Constructor baru dengan informasi pembayaran lengkap.
         */
        public Data(
                String nomorAntrean,
                LocalDateTime waktuPesan,
                Kasir kasir,
                String tipePesanan,
                String nomorMeja,
                List<Item> items,
                BigDecimal subtotal,
                BigDecimal diskon,
                BigDecimal pajak,
                BigDecimal serviceCharge,
                BigDecimal total,
                String metodePembayaran,
                BigDecimal uangDiterima,
                BigDecimal kembalian,
                String kodeReferensi,
                LocalDateTime waktuBayar,
                String statusPembayaran) {

            if (nomorAntrean == null || nomorAntrean.isBlank()) {
                throw new IllegalArgumentException(
                        "Nomor antrean tidak boleh kosong");
            }

            Objects.requireNonNull(
                    waktuPesan,
                    "Waktu pesanan tidak boleh null");

            Objects.requireNonNull(
                    kasir,
                    "Kasir tidak boleh null");

            if (kasir.getNama() == null || kasir.getNama().isBlank()) {
                throw new IllegalArgumentException(
                        "Nama kasir tidak boleh kosong");
            }

            if (tipePesanan == null || tipePesanan.isBlank()) {
                throw new IllegalArgumentException(
                        "Tipe pesanan tidak boleh kosong");
            }

            if (metodePembayaran == null
                    || metodePembayaran.isBlank()) {

                throw new IllegalArgumentException(
                        "Metode pembayaran tidak boleh kosong");
            }

            Objects.requireNonNull(
                    items,
                    "Daftar item tidak boleh null");

            if (items.isEmpty()) {
                throw new IllegalArgumentException(
                        "Struk harus memiliki minimal satu item");
            }

            validasiNominal(subtotal, "Subtotal");
            validasiNominal(diskon, "Diskon");
            validasiNominal(pajak, "Pajak");
            validasiNominal(serviceCharge, "Service charge");
            validasiNominal(total, "Total");

            if (uangDiterima != null) {

                validasiNominal(uangDiterima, "Uang diterima");

                if (kembalian == null) {
                    throw new IllegalArgumentException(
                            "Kembalian harus diisi untuk pembayaran tunai");
                }

                validasiNominal(kembalian, "Kembalian");

            } else if (kembalian != null) {

                throw new IllegalArgumentException(
                        "Uang diterima harus diisi jika kembalian tersedia");
            }

            this.nomorAntrean = nomorAntrean.trim();
            this.waktuPesan = waktuPesan;
            this.kasir = kasir;
            this.tipePesanan = tipePesanan.trim();

            this.nomorMeja = nomorMeja == null
                    ? null
                    : nomorMeja.trim();

            this.items = List.copyOf(items);

            this.subtotal = subtotal;
            this.diskon = diskon;
            this.pajak = pajak;
            this.serviceCharge = serviceCharge;
            this.total = total;

            this.metodePembayaran = metodePembayaran.trim();
            this.uangDiterima = uangDiterima;
            this.kembalian = kembalian;

            this.kodeReferensi = kodeReferensi == null
                    || kodeReferensi.isBlank()
                            ? null
                            : kodeReferensi.trim();

            this.waktuBayar = waktuBayar;

            this.statusPembayaran = statusPembayaran == null
                    || statusPembayaran.isBlank()
                            ? null
                            : statusPembayaran.trim();
        }

        private static void validasiNominal(
                BigDecimal nominal,
                String nama) {

            if (nominal == null
                    || nominal.compareTo(BigDecimal.ZERO) < 0) {

                throw new IllegalArgumentException(
                        nama + " tidak boleh negatif atau kosong");
            }
        }

        public String getNomorAntrean() {
            return nomorAntrean;
        }

        public LocalDateTime getWaktuPesan() {
            return waktuPesan;
        }

        public Kasir getKasir() {
            return kasir;
        }

        public String getTipePesanan() {
            return tipePesanan;
        }

        public String getNomorMeja() {
            return nomorMeja;
        }

        public List<Item> getItems() {
            return items;
        }

        public BigDecimal getSubtotal() {
            return subtotal;
        }

        public BigDecimal getDiskon() {
            return diskon;
        }

        public BigDecimal getPajak() {
            return pajak;
        }

        public BigDecimal getServiceCharge() {
            return serviceCharge;
        }

        public BigDecimal getTotal() {
            return total;
        }

        public String getMetodePembayaran() {
            return metodePembayaran;
        }

        public BigDecimal getUangDiterima() {
            return uangDiterima;
        }

        public BigDecimal getKembalian() {
            return kembalian;
        }

        public String getKodeReferensi() {
            return kodeReferensi;
        }

        public LocalDateTime getWaktuBayar() {
            return waktuBayar;
        }

        public String getStatusPembayaran() {
            return statusPembayaran;
        }
    }
}
