package id.pbo.resjus.gui.kasir.ui;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * Data contoh (mock data) dan struktur state lokal khusus untuk UI Prototype
 * Modul Kasir.
 * Class ini berdiri sendiri dan tidak terhubung ke model domain, repository,
 * atau database.
 */
public final class KasirMockData {

    private static final NumberFormat FORMAT_RUPIAH = buatFormatRupiah();

    private KasirMockData() {
    }

    private static NumberFormat buatFormatRupiah() {
        NumberFormat nf = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("id-ID"));
        nf.setMinimumFractionDigits(0);
        nf.setMaximumFractionDigits(0);
        return nf;
    }

    public static String formatRupiah(BigDecimal nominal) {
        BigDecimal nilaiAman = nominal == null ? BigDecimal.ZERO : nominal;
        return FORMAT_RUPIAH.format(nilaiAman);
    }

    public static List<MockMenuItem> buatDaftarMenuContoh() {
        List<MockMenuItem> daftar = new ArrayList<>();
        daftar.add(new MockMenuItem("J001", "Jus Alpukat", "Jus", new BigDecimal("15000"), 18, true));
        daftar.add(new MockMenuItem("J002", "Jus Mangga", "Jus", new BigDecimal("14000"), 14, true));
        daftar.add(new MockMenuItem("J003", "Jus Jeruk", "Jus", new BigDecimal("12000"), 22, true));
        daftar.add(new MockMenuItem("J004", "Jus Jambu Merah", "Jus", new BigDecimal("13000"), 10, true));
        daftar.add(new MockMenuItem("J005", "Jus Sirsak", "Jus", new BigDecimal("14000"), 0, true));
        daftar.add(new MockMenuItem("D001", "Es Teh Manis", "Minuman", new BigDecimal("6000"), 30, true));
        daftar.add(new MockMenuItem("D002", "Teh Tarik Dingin", "Minuman", new BigDecimal("11000"), 12, false));
        daftar.add(new MockMenuItem("M001", "Nasi Goreng Spesial", "Makanan", new BigDecimal("25000"), 12, true));
        daftar.add(new MockMenuItem("M002", "Mie Goreng Jawa", "Makanan", new BigDecimal("22000"), 9, true));
        daftar.add(new MockMenuItem("S001", "Roti Bakar Cokelat Keju", "Camilan", new BigDecimal("16000"), 15, true));
        daftar.add(new MockMenuItem("S002", "Pisang Goreng Crispy", "Camilan", new BigDecimal("12000"), 0, true));
        return Collections.unmodifiableList(daftar);
    }

    /**
     * Item menu contoh untuk tampilan daftar menu prototype.
     */
    public static class MockMenuItem {

        private final String kode;
        private final String nama;
        private final String kategori;
        private final BigDecimal harga;
        private final int stok;
        private final boolean tersedia;

        public MockMenuItem(
                String kode,
                String nama,
                String kategori,
                BigDecimal harga,
                int stok,
                boolean tersedia) {
            this.kode = Objects.requireNonNull(kode, "Kode menu tidak boleh null.");
            this.nama = Objects.requireNonNull(nama, "Nama menu tidak boleh null.");
            this.kategori = Objects.requireNonNull(kategori, "Kategori menu tidak boleh null.");
            if (harga == null) {
                this.harga = BigDecimal.ZERO;
            } else if (harga.compareTo(BigDecimal.ZERO) < 0) {
                throw new IllegalArgumentException("Harga menu tidak boleh negatif.");
            } else {
                this.harga = harga;
            }
            this.stok = Math.max(0, stok);
            this.tersedia = tersedia;
        }

        public String getKode() {
            return kode;
        }

        public String getNama() {
            return nama;
        }

        public String getKategori() {
            return kategori;
        }

        public BigDecimal getHarga() {
            return harga;
        }

        public int getStok() {
            return stok;
        }

        public boolean isTersedia() {
            return tersedia;
        }

        public boolean isDapatDitambahkan() {
            return tersedia && stok > 0;
        }

        public String getStatusLabel() {
            if (!tersedia) {
                return "TIDAK TERSEDIA";
            }
            if (stok <= 0) {
                return "HABIS";
            }
            return "TERSEDIA";
        }
    }

    /**
     * Item keranjang sementara di state UI prototype.
     */
    public static class MockCartItem {

        private final MockMenuItem menu;
        private int jumlah;

        public MockCartItem(MockMenuItem menu, int jumlah) {
            this.menu = Objects.requireNonNull(menu, "Menu tidak boleh null.");
            if (jumlah < 1) {
                throw new IllegalArgumentException("Jumlah item minimal 1.");
            }
            this.jumlah = jumlah;
        }

        public MockMenuItem getMenu() {
            return menu;
        }

        public int getJumlah() {
            return jumlah;
        }

        public void setJumlah(int jumlah) {
            if (jumlah < 1) {
                throw new IllegalArgumentException("Jumlah item minimal 1.");
            }
            this.jumlah = jumlah;
        }

        public BigDecimal getSubtotal() {
            return menu.getHarga().multiply(BigDecimal.valueOf(jumlah));
        }
    }

    /**
     * Snapshot data simulasi untuk dialog pembayaran dan preview struk.
     */
    public static class MockReceiptSnapshot {

        private final String nomorTransaksiContoh;
        private final String tipePesanan;
        private final String nomorMeja;
        private final List<MockCartItem> items;
        private final BigDecimal subtotal;
        private final int diskonPersen;
        private final BigDecimal nominalDiskon;
        private final BigDecimal pajak;
        private final BigDecimal serviceCharge;
        private final BigDecimal total;
        private final String metodePembayaran;
        private final BigDecimal uangDiterima;
        private final BigDecimal kembalian;
        private final boolean pembayaranSelesai;

        public MockReceiptSnapshot(
                String nomorTransaksiContoh,
                String tipePesanan,
                String nomorMeja,
                List<MockCartItem> items,
                BigDecimal subtotal,
                int diskonPersen,
                BigDecimal nominalDiskon,
                BigDecimal pajak,
                BigDecimal serviceCharge,
                BigDecimal total,
                String metodePembayaran,
                BigDecimal uangDiterima,
                BigDecimal kembalian,
                boolean pembayaranSelesai) {
            this.nomorTransaksiContoh = nomorTransaksiContoh;
            this.tipePesanan = tipePesanan;
            this.nomorMeja = nomorMeja;
            List<MockCartItem> salinanItems = new ArrayList<>();

            if (items != null) {
                for (MockCartItem item : items) {
                    if (item != null) {
                        salinanItems.add(new MockCartItem(item.getMenu(), item.getJumlah()));
                    }
                }
            }

            this.items = Collections.unmodifiableList(salinanItems);
            this.subtotal = subtotal == null ? BigDecimal.ZERO : subtotal;
            this.diskonPersen = diskonPersen;
            this.nominalDiskon = nominalDiskon == null ? BigDecimal.ZERO : nominalDiskon;
            this.pajak = pajak == null ? BigDecimal.ZERO : pajak;
            this.serviceCharge = serviceCharge == null ? BigDecimal.ZERO : serviceCharge;
            this.total = total == null ? BigDecimal.ZERO : total;
            this.metodePembayaran = metodePembayaran;
            this.uangDiterima = uangDiterima;
            this.kembalian = kembalian;
            this.pembayaranSelesai = pembayaranSelesai;
        }

        public String getNomorTransaksiContoh() {
            return nomorTransaksiContoh;
        }

        public String getTipePesanan() {
            return tipePesanan;
        }

        public String getNomorMeja() {
            return nomorMeja;
        }

        public List<MockCartItem> getItems() {
            List<MockCartItem> salinanItems = new ArrayList<>();

            for (MockCartItem item : items) {
                salinanItems.add(new MockCartItem(item.getMenu(), item.getJumlah()));
            }

            return Collections.unmodifiableList(salinanItems);
        }

        public BigDecimal getSubtotal() {
            return subtotal;
        }

        public int getDiskonPersen() {
            return diskonPersen;
        }

        public BigDecimal getNominalDiskon() {
            return nominalDiskon;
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

        public boolean isPembayaranSelesai() {
            return pembayaranSelesai;
        }
    }
}
