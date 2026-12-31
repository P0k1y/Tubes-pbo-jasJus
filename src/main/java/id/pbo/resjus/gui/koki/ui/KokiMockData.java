package id.pbo.resjus.gui.koki.ui;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * Data contoh (mock data) dan struktur state lokal khusus untuk UI Koki Tahap 1.
 * Class ini berdiri sendiri dan tidak terhubung ke model domain, repository,
 * atau database.
 */
public final class KokiMockData {

    public static final String STATUS_DIPROSES = "DIPROSES";
    public static final String STATUS_SIAP = "SIAP";

    public static final String TIPE_DINE_IN = "DINE_IN";
    public static final String TIPE_TAKEAWAY = "TAKEAWAY";

    private KokiMockData() {
    }

    public static List<MockPesananKoki> buatDaftarAntreanContoh() {
        List<MockPesananKoki> daftar = new ArrayList<>();

        List<MockItemPesananKoki> item007 = new ArrayList<>();
        item007.add(new MockItemPesananKoki("Nasi Goreng", 2, "Tanpa sambal"));
        item007.add(new MockItemPesananKoki("Es Teh", 2, null));
        daftar.add(new MockPesananKoki(
                "007",
                "14:08",
                TIPE_DINE_IN,
                "12",
                STATUS_DIPROSES,
                null,
                item007));

        List<MockItemPesananKoki> item008 = new ArrayList<>();
        item008.add(new MockItemPesananKoki("Jus Alpukat", 2, "Less sugar"));
        item008.add(new MockItemPesananKoki("Roti Bakar Cokelat Keju", 1, null));
        daftar.add(new MockPesananKoki(
                "008",
                "14:12",
                TIPE_DINE_IN,
                "05",
                STATUS_DIPROSES,
                "Tolong dahulukan minuman.",
                item008));

        List<MockItemPesananKoki> item004 = new ArrayList<>();
        item004.add(new MockItemPesananKoki("Jus Mangga", 1, null));
        item004.add(new MockItemPesananKoki("Mie Goreng Jawa", 1, "Pedas sedang"));
        daftar.add(new MockPesananKoki(
                "004",
                "13:51",
                TIPE_TAKEAWAY,
                null,
                STATUS_SIAP,
                null,
                item004));

        return daftar;
    }

    /**
     * Item menu di dalam pesanan dapur pada mock data UI Koki.
     */
    public static class MockItemPesananKoki {

        private final String namaMenu;
        private final int jumlah;
        private final String catatan;

        public MockItemPesananKoki(String namaMenu, int jumlah, String catatan) {
            if (namaMenu == null || namaMenu.isBlank()) {
                throw new IllegalArgumentException("Nama menu tidak boleh kosong.");
            }
            if (jumlah < 1) {
                throw new IllegalArgumentException("Jumlah menu minimal 1.");
            }
            this.namaMenu = namaMenu.trim();
            this.jumlah = jumlah;
            this.catatan = (catatan == null || catatan.isBlank()) ? null : catatan.trim();
        }

        public String getNamaMenu() {
            return namaMenu;
        }

        public int getJumlah() {
            return jumlah;
        }

        public String getCatatan() {
            return catatan;
        }

        public boolean hasCatatan() {
            return catatan != null && !catatan.isBlank();
        }

        public String getRingkasanTampilan() {
            if (hasCatatan()) {
                return namaMenu + " \u00B7 " + catatan;
            }
            return namaMenu;
        }
    }

    /**
     * Representasi satu pesanan antrean dapur pada mock data UI Koki.
     */
    public static class MockPesananKoki {

        private final String nomorAntrean;
        private final String waktuPesanan;
        private final String tipePesanan;
        private final String nomorMeja;
        private final String catatanPesanan;
        private final List<MockItemPesananKoki> items;
        private String statusPesanan;

        public MockPesananKoki(
                String nomorAntrean,
                String waktuPesanan,
                String tipePesanan,
                String nomorMeja,
                String statusPesanan,
                String catatanPesanan,
                List<MockItemPesananKoki> items) {
            if (nomorAntrean == null || nomorAntrean.isBlank()) {
                throw new IllegalArgumentException("Nomor antrean tidak boleh kosong.");
            }
            if (waktuPesanan == null || waktuPesanan.isBlank()) {
                throw new IllegalArgumentException("Waktu pesanan tidak boleh kosong.");
            }
            if (tipePesanan == null || tipePesanan.isBlank()) {
                throw new IllegalArgumentException("Tipe pesanan tidak boleh kosong.");
            }
            Objects.requireNonNull(items, "Daftar item pesanan tidak boleh null.");
            if (items.isEmpty()) {
                throw new IllegalArgumentException("Pesanan harus memiliki minimal satu item.");
            }

            String tipeTernormalisasi = tipePesanan.trim().toUpperCase(Locale.ROOT);
            if (!TIPE_DINE_IN.equals(tipeTernormalisasi)
                    && !TIPE_TAKEAWAY.equals(tipeTernormalisasi)) {
                throw new IllegalArgumentException(
                        "Tipe pesanan tidak valid: '" + tipePesanan.trim()
                                + "'. Hanya mendukung DINE_IN atau TAKEAWAY.");
            }

            this.nomorAntrean = nomorAntrean.trim();
            this.waktuPesanan = waktuPesanan.trim();
            this.tipePesanan = tipeTernormalisasi;
            this.nomorMeja = TIPE_TAKEAWAY.equals(this.tipePesanan) || nomorMeja == null || nomorMeja.isBlank()
                    ? null
                    : nomorMeja.trim();
            this.catatanPesanan = (catatanPesanan == null || catatanPesanan.isBlank())
                    ? null
                    : catatanPesanan.trim();

            List<MockItemPesananKoki> salinan = new ArrayList<>();
            for (MockItemPesananKoki item : items) {
                if (item != null) {
                    salinan.add(new MockItemPesananKoki(
                            item.getNamaMenu(),
                            item.getJumlah(),
                            item.getCatatan()));
                }
            }
            if (salinan.isEmpty()) {
                throw new IllegalArgumentException("Pesanan harus memiliki minimal satu item valid.");
            }
            this.items = Collections.unmodifiableList(salinan);
            setStatusPesanan(statusPesanan);
        }

        public String getNomorAntrean() {
            return nomorAntrean;
        }

        public String getWaktuPesanan() {
            return waktuPesanan;
        }

        public String getTipePesanan() {
            return tipePesanan;
        }

        public String getNomorMeja() {
            return nomorMeja;
        }

        public String getNomorMejaTampilan() {
            return nomorMeja == null ? "\u2014" : nomorMeja;
        }

        public String getMetadataTipeTampilan() {
            if (TIPE_DINE_IN.equals(tipePesanan) && nomorMeja != null) {
                return tipePesanan + " \u00B7 Meja " + nomorMeja;
            }
            return tipePesanan;
        }

        public String getStatusPesanan() {
            return statusPesanan;
        }

        public void setStatusPesanan(String statusPesanan) {
            if (statusPesanan == null || statusPesanan.isBlank()) {
                throw new IllegalArgumentException("Status pesanan tidak boleh kosong.");
            }
            String normalized = statusPesanan.trim().toUpperCase();
            if (!STATUS_DIPROSES.equals(normalized) && !STATUS_SIAP.equals(normalized)) {
                throw new IllegalArgumentException(
                        "Status antrean dapur hanya mendukung DIPROSES atau SIAP.");
            }
            this.statusPesanan = normalized;
        }

        public boolean isDiproses() {
            return STATUS_DIPROSES.equals(statusPesanan);
        }

        public boolean isSiap() {
            return STATUS_SIAP.equals(statusPesanan);
        }

        public String getCatatanPesanan() {
            return catatanPesanan;
        }

        public boolean hasCatatanPesanan() {
            return catatanPesanan != null && !catatanPesanan.isBlank();
        }

        public List<MockItemPesananKoki> getItems() {
            return items;
        }
    }
}
