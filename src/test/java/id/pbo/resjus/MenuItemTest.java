
package id.pbo.resjus;

import id.pbo.resjus.model.KategoriMenu;
import id.pbo.resjus.model.MenuItem;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class MenuItemTest {

        private final KategoriMenu kat = new KategoriMenu(1, "Makanan");

        private MenuItem buatMenu(int stok) {
                return new MenuItem(
                                1,
                                "M001",
                                "Nasi Goreng",
                                kat,
                                new BigDecimal("25000"),
                                stok,
                                true);
        }

        @Test
        void stokCukup_falseJikaJumlahMelebihiStok() {
                assertFalse(buatMenu(3).stokCukup(5));
        }

        @Test
        void kurangiStok_melemparExceptionJikaStokKurang() {
                MenuItem menu = buatMenu(3);

                assertThrows(
                                IllegalArgumentException.class,
                                () -> menu.kurangiStok(5));
        }

        @Test
        void constructorMenyimpanStatusTersedia() {
                MenuItem tersedia = buatMenu(5);

                MenuItem tidakTersedia = new MenuItem(
                                2, "M002", "Es Teh", kat,
                                new BigDecimal("5000"), 5, false);

                assertTrue(tersedia.isTersedia());
                assertFalse(tidakTersedia.isTersedia());
        }

        @Test
        void constructorMembersihkanSpasiKodeDanNama() {
                MenuItem menu = new MenuItem(
                                1, " M001 ", " Nasi Goreng ", kat,
                                new BigDecimal("25000"), 5, true);

                assertEquals("M001", menu.getKodeMenu());
                assertEquals("Nasi Goreng", menu.getNama());
        }

        @Test
        void constructorMenolakIdTidakValid() {
                assertThrows(
                                IllegalArgumentException.class,
                                () -> new MenuItem(
                                                0, "M001", "Nasi Goreng", kat,
                                                new BigDecimal("25000"), 5, true));
        }

        @Test
        void constructorMenolakKodeKosong() {
                assertThrows(
                                IllegalArgumentException.class,
                                () -> new MenuItem(
                                                1, " ", "Nasi Goreng", kat,
                                                new BigDecimal("25000"), 5, true));
        }

        @Test
        void constructorMenolakNamaKosong() {
                assertThrows(
                                IllegalArgumentException.class,
                                () -> new MenuItem(
                                                1, "M001", " ", kat,
                                                new BigDecimal("25000"), 5, true));
        }

        @Test
        void constructorMenolakKategoriNull() {
                assertThrows(
                                IllegalArgumentException.class,
                                () -> new MenuItem(
                                                1, "M001", "Nasi Goreng", null,
                                                new BigDecimal("25000"), 5, true));
        }

        @Test
        void constructorMenolakHargaTidakValid() {
                assertThrows(
                                IllegalArgumentException.class,
                                () -> new MenuItem(
                                                1, "M001", "Nasi Goreng", kat,
                                                null, 5, true));

                assertThrows(
                                IllegalArgumentException.class,
                                () -> new MenuItem(
                                                1, "M001", "Nasi Goreng", kat,
                                                BigDecimal.ZERO, 5, true));

                assertThrows(
                                IllegalArgumentException.class,
                                () -> new MenuItem(
                                                1, "M001", "Nasi Goreng", kat,
                                                new BigDecimal("-1000"), 5, true));
        }

        @Test
        void constructorMenolakStokNegatif() {
                assertThrows(
                                IllegalArgumentException.class,
                                () -> buatMenu(-1));
        }

        @Test
        void constructorMembatasiPanjangKodeNamaDanHargaSesuaiSql() {
                assertThrows(
                                IllegalArgumentException.class,
                                () -> new MenuItem(
                                                1, "K".repeat(256), "Nama", kat,
                                                new BigDecimal("1.00"), 1, true));
                assertThrows(
                                IllegalArgumentException.class,
                                () -> new MenuItem(
                                                1, "M001", "N".repeat(256), kat,
                                                new BigDecimal("1.00"), 1, true));
                assertThrows(
                                IllegalArgumentException.class,
                                () -> new MenuItem(
                                                1, "M001", "Nama", kat,
                                                new BigDecimal("10000000000.00"), 1, true));
                assertThrows(
                                IllegalArgumentException.class,
                                () -> new MenuItem(
                                                1, "M001", "Nama", kat,
                                                new BigDecimal("1.001"), 1, true));
        }

        @Test
        void hargaDenganNolDesimalTambahanDinormalisasiTanpaPembulatan() {
                MenuItem menu = new MenuItem(
                                1, "M001", "Nama", kat,
                                new BigDecimal("1.2300"), 1, true);

                assertEquals(new BigDecimal("1.23"), menu.getHarga());
        }

        @Test
        void kategoriMembatasiPanjangNamaKolomVarchar() {
                assertThrows(
                                IllegalArgumentException.class,
                                () -> new KategoriMenu(1, "K".repeat(256)));
        }

        @Test
        void tambahStokMenambahJumlahStok() {
                MenuItem menu = buatMenu(5);

                menu.tambahStok(3);

                assertEquals(8, menu.getStok());
        }

        @Test
        void tambahStokMenolakJumlahTidakValid() {
                MenuItem menu = buatMenu(5);

                assertThrows(
                                IllegalArgumentException.class,
                                () -> menu.tambahStok(0));

                assertThrows(
                                IllegalArgumentException.class,
                                () -> menu.tambahStok(-2));
        }

        @Test
        void kurangiStokMengurangiJumlahStok() {
                MenuItem menu = buatMenu(5);

                menu.kurangiStok(2);

                assertEquals(3, menu.getStok());
        }

        @Test
        void ubahDataMemperbaruiInformasiMenu() {
                MenuItem menu = buatMenu(5);
                KategoriMenu kategoriBaru = new KategoriMenu(2, "Makanan Berat");

                menu.ubahData(
                                " Mie Ayam ",
                                kategoriBaru,
                                new BigDecimal("18000"),
                                10);

                assertEquals("Mie Ayam", menu.getNama());
                assertEquals(kategoriBaru, menu.getKategori());
                assertEquals(new BigDecimal("18000.00"), menu.getHarga());
                assertEquals(10, menu.getStok());
        }

        @Test
        void ubahDataTidakMengubahDataJikaValidasiGagal() {
                MenuItem menu = buatMenu(5);

                assertThrows(
                                IllegalArgumentException.class,
                                () -> menu.ubahData(
                                                "Bakso",
                                                null,
                                                new BigDecimal("20000"),
                                                10));

                assertEquals("Nasi Goreng", menu.getNama());
                assertEquals(5, menu.getStok());
                assertEquals(new BigDecimal("25000.00"), menu.getHarga());
        }

        @Test
        void setTersediaDapatMengubahStatusMenu() {
                MenuItem menu = buatMenu(5);

                menu.setTersedia(false);

                assertFalse(menu.isTersedia());
        }

        @Test
        void tambahStokMenolakOverflow() {
                MenuItem menu = new MenuItem(
                                1,
                                "M001",
                                "Nasi Goreng",
                                kat,
                                new BigDecimal("25000"),
                                Integer.MAX_VALUE,
                                true);

                assertThrows(
                                IllegalArgumentException.class,
                                () -> menu.tambahStok(1));
        }
}
