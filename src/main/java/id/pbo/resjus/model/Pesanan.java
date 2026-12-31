package id.pbo.resjus.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

public class Pesanan {
    private int idPesanan;
    private final Kasir kasir;
    private final TipePesanan tipe;
    private final String nomorMeja;
    private final LocalDateTime waktuPesan;
    private final List<DetailPesanan> detail;
    private String catatan;
    private StatusPesanan status;
    private Integer nomorAntrean;
    private LocalDate tanggalAntrean;
    private Pembayaran pembayaran;

    /** Konstruktor untuk pesanan keranjang sementara (belum disimpan ke database). */
    public Pesanan(
            Kasir kasir,
            TipePesanan tipe,
            String nomorMeja,
            LocalDateTime waktuPesan,
            List<DetailPesanan> detail) {
        this(0, kasir, tipe, nomorMeja, waktuPesan, detail, null);
    }

    public Pesanan(
            int idPesanan,
            Kasir kasir,
            TipePesanan tipe,
            String nomorMeja,
            LocalDateTime waktuPesan,
            List<DetailPesanan> detail) {
        this(idPesanan, kasir, tipe, nomorMeja, waktuPesan, detail, null);
    }

    public Pesanan(
            int idPesanan,
            Kasir kasir,
            TipePesanan tipe,
            String nomorMeja,
            LocalDateTime waktuPesan,
            List<DetailPesanan> detail,
            String catatan) {
        if (idPesanan < 0) {
            throw new IllegalArgumentException("ID pesanan tidak boleh negatif.");
        }
        this.kasir = Objects.requireNonNull(kasir, "Kasir tidak boleh null.");
        this.tipe = Objects.requireNonNull(tipe, "Tipe pesanan tidak boleh null.");
        // Nomor meja bersifat opsional untuk DINE_IN dan selalu null untuk TAKEAWAY.
        String mejaBersih = tipe == TipePesanan.DINE_IN
                && nomorMeja != null && !nomorMeja.isBlank()
                        ? nomorMeja.trim()
                        : null;
        this.nomorMeja = mejaBersih == null
                ? null
                : ValidasiKolomDatabase.validasiVarchar(mejaBersih, 255, "Nomor meja");
        this.waktuPesan = ValidasiKolomDatabase.normalisasiDatetime6(
                Objects.requireNonNull(waktuPesan, "Waktu pesan tidak boleh null."));
        if (detail == null || detail.isEmpty()) {
            throw new IllegalArgumentException("Pesanan minimal memiliki satu item.");
        }
        this.idPesanan = idPesanan;
        this.detail = new ArrayList<>(detail);
        this.catatan = normalisasiCatatan(catatan);
        this.status = StatusPesanan.DRAFT;
    }

    /** Factory untuk merekonstruksi pesanan yang sudah tersimpan di database. */
    public static Pesanan dariDatabase(
            int idPesanan,
            Kasir kasir,
            TipePesanan tipe,
            String nomorMeja,
            LocalDateTime waktuPesan,
            List<DetailPesanan> detail,
            String catatan,
            StatusPesanan status,
            Integer nomorAntrean,
            LocalDate tanggalAntrean) {
        if (idPesanan <= 0) {
            throw new IllegalArgumentException("ID pesanan tersimpan harus lebih dari 0.");
        }
        if (nomorAntrean == null || nomorAntrean <= 0) {
            throw new IllegalArgumentException("Nomor antrean tersimpan harus lebih dari 0.");
        }
        if (tanggalAntrean == null) {
            throw new IllegalArgumentException("Tanggal antrean tidak boleh null.");
        }
        if (status == null) {
            throw new IllegalArgumentException("Status pesanan tidak boleh null.");
        }
        Pesanan pesanan = new Pesanan(
                idPesanan, kasir, tipe, nomorMeja, waktuPesan, detail, catatan);
        pesanan.status = status;
        pesanan.nomorAntrean = nomorAntrean;
        pesanan.tanggalAntrean = tanggalAntrean;
        return pesanan;
    }

    public void tambahItem(MenuItem menu, int jumlah, String catatanItem) {
        pastikanDraft("menambah item");
        Objects.requireNonNull(menu, "Menu tidak boleh null.");
        for (DetailPesanan item : detail) {
            if (item.getMenu().getIdMenu() == menu.getIdMenu()) {
                item.ubahJumlah(item.getJumlah() + jumlah);
                if (catatanItem != null && !catatanItem.isBlank()) {
                    item.setCatatan(catatanItem);
                }
                return;
            }
        }
        detail.add(new DetailPesanan(menu, jumlah, catatanItem));
    }

    public void hapusItem(int idMenu) {
        pastikanDraft("menghapus item");
        boolean dihapus = detail.removeIf(item -> item.getMenu().getIdMenu() == idMenu);
        if (!dihapus) {
            throw new IllegalArgumentException("Item dengan ID menu " + idMenu + " tidak ditemukan.");
        }
    }

    public BigDecimal hitungSubtotal() {
        return detail.stream()
                .map(DetailPesanan::hitungSubtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public void mulaiDiproses(int nomorAntrean) {
        mulaiDiproses(nomorAntrean, waktuPesan.toLocalDate());
    }

    public void mulaiDiproses(int nomorAntrean, LocalDate tanggalAntrean) {
        pastikanDraft("memulai pemrosesan");
        if (nomorAntrean <= 0) {
            throw new IllegalArgumentException("Nomor antrean tidak valid.");
        }
        Objects.requireNonNull(tanggalAntrean, "Tanggal antrean tidak boleh null.");
        for (DetailPesanan item : detail) {
            item.kurangiStok();
        }
        this.nomorAntrean = nomorAntrean;
        this.tanggalAntrean = tanggalAntrean;
        this.status = StatusPesanan.DIPROSES;
    }

    public void tandaiSiap() {
        if (status != StatusPesanan.DIPROSES) {
            throw new IllegalStateException("Pesanan harus berstatus DIPROSES.");
        }
        status = StatusPesanan.SIAP;
    }

    public void tandaiSelesai() {
        if (status != StatusPesanan.SIAP) {
            throw new IllegalStateException("Pesanan harus berstatus SIAP.");
        }
        status = StatusPesanan.SELESAI;
    }

    public void batalkan() {
        pastikanDraft("membatalkan pesanan");
        status = StatusPesanan.DIBATALKAN;
    }

    private void pastikanDraft(String aksi) {
        if (status != StatusPesanan.DRAFT) {
            throw new IllegalStateException(
                    "Pesanan harus berstatus DRAFT untuk " + aksi + ".");
        }
    }

    public int getIdPesanan() { return idPesanan; }
    public void setIdPesanan(int idPesanan) {
        if (idPesanan <= 0) {
            throw new IllegalArgumentException("ID pesanan harus lebih dari 0.");
        }
        this.idPesanan = idPesanan;
    }
    public Kasir getKasir() { return kasir; }
    public TipePesanan getTipe() { return tipe; }
    public String getNomorMeja() { return nomorMeja; }
    public LocalDateTime getWaktuPesan() { return waktuPesan; }
    public List<DetailPesanan> getDetail() { return Collections.unmodifiableList(detail); }
    public String getCatatan() { return catatan; }
    public void setCatatan(String catatan) {
        this.catatan = normalisasiCatatan(catatan);
    }
    public StatusPesanan getStatus() { return status; }
    public Integer getNomorAntrean() { return nomorAntrean; }
    public LocalDate getTanggalAntrean() { return tanggalAntrean; }
    public Pembayaran getPembayaran() { return pembayaran; }
    public void setPembayaran(Pembayaran pembayaran) {
        this.pembayaran = Objects.requireNonNull(pembayaran, "Pembayaran tidak boleh null.");
    }

    private static String normalisasiCatatan(String catatan) {
        return catatan == null || catatan.isBlank()
                ? null
                : ValidasiKolomDatabase.validasiText(catatan.trim(), "Catatan pesanan");
    }
}
