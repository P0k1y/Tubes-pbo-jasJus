package id.pbo.resjus;

import id.pbo.resjus.model.KategoriMenu;
import id.pbo.resjus.model.MenuItem;
import id.pbo.resjus.repository.KategoriRepositoryMemori;
import id.pbo.resjus.repository.MenuRepositoryMemori;
import id.pbo.resjus.service.MenuService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class MenuServiceTest {

        private KategoriRepositoryMemori kategoriRepository;
        private MenuRepositoryMemori menuRepository;
        private MenuService service;

        private KategoriMenu makanan;
        private KategoriMenu minuman;

        @BeforeEach
        void setUp() {
                kategoriRepository = new KategoriRepositoryMemori();
                menuRepository = new MenuRepositoryMemori();

                makanan = kategoriRepository.simpan("Makanan");
                minuman = kategoriRepository.simpan("Minuman");

                service = new MenuService(
                                menuRepository,
                                kategoriRepository);
        }

        @Test
        void tambahMenuBerhasil() {
                MenuItem menu = service.tambahMenu(
                                "M001",
                                "Nasi Goreng",
                                makanan.getIdKategori(),
                                new BigDecimal("25000"),
                                10,
                                true);

                assertNotNull(menu);
                assertEquals(1, menu.getIdMenu());
                assertEquals("M001", menu.getKodeMenu());
                assertEquals("Nasi Goreng", menu.getNama());
        }

        @Test
        void tambahMenuMenolakKodeKosong() {
                assertThrows(
                                IllegalArgumentException.class,
                                () -> service.tambahMenu(
                                                " ",
                                                "Nasi Goreng",
                                                makanan.getIdKategori(),
                                                new BigDecimal("25000"),
                                                10,
                                                true));
        }

        @Test
        void tambahMenuMenolakKodeDuplikat() {
                service.tambahMenu(
                                "M001",
                                "Nasi Goreng",
                                makanan.getIdKategori(),
                                new BigDecimal("25000"),
                                10,
                                true);

                assertThrows(
                                IllegalArgumentException.class,
                                () -> service.tambahMenu(
                                                "m001",
                                                "Mie Goreng",
                                                makanan.getIdKategori(),
                                                new BigDecimal("20000"),
                                                10,
                                                true));
        }

        @Test
        void tambahMenuMenolakKategoriTidakDitemukan() {
                assertThrows(
                                IllegalArgumentException.class,
                                () -> service.tambahMenu(
                                                "M001",
                                                "Nasi Goreng",
                                                999,
                                                new BigDecimal("25000"),
                                                10,
                                                true));
        }

        @Test
        void tambahMenuMenolakHargaTidakValid() {
                assertThrows(
                                IllegalArgumentException.class,
                                () -> service.tambahMenu(
                                                "M001",
                                                "Nasi Goreng",
                                                makanan.getIdKategori(),
                                                BigDecimal.ZERO,
                                                10,
                                                true));
        }

        @Test
        void ubahMenuBerhasil() {
                service.tambahMenu(
                                "M001",
                                "Nasi Goreng",
                                makanan.getIdKategori(),
                                new BigDecimal("25000"),
                                10,
                                true);

                MenuItem hasil = service.ubahMenu(
                                "M001",
                                "Mie Ayam",
                                minuman.getIdKategori(),
                                new BigDecimal("18000"),
                                8,
                                false);

                assertEquals(1, hasil.getIdMenu());
                assertEquals("M001", hasil.getKodeMenu());
                assertEquals("Mie Ayam", hasil.getNama());
                assertEquals(minuman.getIdKategori(),
                                hasil.getKategori().getIdKategori());
                assertEquals(new BigDecimal("18000.00"), hasil.getHarga());
                assertEquals(8, hasil.getStok());
                assertFalse(hasil.isTersedia());
        }

        @Test
        void ubahMenuMenolakMenuTidakDitemukan() {
                assertThrows(
                                IllegalArgumentException.class,
                                () -> service.ubahMenu(
                                                "M999",
                                                "Menu Baru",
                                                makanan.getIdKategori(),
                                                new BigDecimal("15000"),
                                                5,
                                                true));
        }

        @Test
        void ubahMenuMenolakKategoriTidakDitemukan() {
                service.tambahMenu(
                                "M001",
                                "Nasi Goreng",
                                makanan.getIdKategori(),
                                new BigDecimal("25000"),
                                10,
                                true);

                assertThrows(
                                IllegalArgumentException.class,
                                () -> service.ubahMenu(
                                                "M001",
                                                "Nasi Goreng Baru",
                                                999,
                                                new BigDecimal("30000"),
                                                10,
                                                true));
        }

        @Test
        void hapusMenuBerhasil() {
                service.tambahMenu(
                                "M001",
                                "Nasi Goreng",
                                makanan.getIdKategori(),
                                new BigDecimal("25000"),
                                10,
                                true);

                service.hapusMenu("M001");

                assertNull(service.cariKode("M001"));
        }

        @Test
        void hapusMenuMenolakMenuTidakDitemukan() {
                assertThrows(
                                IllegalArgumentException.class,
                                () -> service.hapusMenu("M999"));
        }

        @Test
        void cariMenuBerdasarkanNama() {
                service.tambahMenu(
                                "M001",
                                "Nasi Goreng",
                                makanan.getIdKategori(),
                                new BigDecimal("25000"),
                                10,
                                true);

                assertEquals(1, service.cariMenu("Nasi").size());
        }

        @Test
        void cariMenuBerdasarkanKode() {
                service.tambahMenu(
                                "M001",
                                "Nasi Goreng",
                                makanan.getIdKategori(),
                                new BigDecimal("25000"),
                                10,
                                true);

                assertEquals(1, service.cariMenu("M001").size());
        }

        @Test
        void semuaMenuMengembalikanSeluruhData() {
                service.tambahMenu(
                                "M001",
                                "Nasi Goreng",
                                makanan.getIdKategori(),
                                new BigDecimal("25000"),
                                10,
                                true);

                service.tambahMenu(
                                "D001",
                                "Es Teh",
                                minuman.getIdKategori(),
                                new BigDecimal("8000"),
                                20,
                                true);

                assertEquals(2, service.semuaMenu().size());
        }

        @Test
        void tambahMenuMenormalisasiKode() {
                MenuItem menu = service.tambahMenu(
                                " m001 ",
                                "Nasi Goreng",
                                makanan.getIdKategori(),
                                new BigDecimal("25000"),
                                10,
                                true);

                assertEquals("M001", menu.getKodeMenu());
        }

        @Test
        void tambahMenuMenolakKodeDuplikatSetelahNormalisasi() {
                service.tambahMenu(
                                "M001",
                                "Nasi Goreng",
                                makanan.getIdKategori(),
                                new BigDecimal("25000"),
                                10,
                                true);

                assertThrows(
                                IllegalArgumentException.class,
                                () -> service.tambahMenu(
                                                " m001 ",
                                                "Mie Goreng",
                                                makanan.getIdKategori(),
                                                new BigDecimal("20000"),
                                                10,
                                                true));
        }

        @Test
        void hapusMenuMenolakMenuYangSudahDigunakanDalamPesanan() {

                MenuRepositoryMemori repositoryTerpakai = new MenuRepositoryMemori() {
                        @Override
                        public boolean digunakanDalamPesanan(int idMenu) {
                                return true;
                        }
                };

                MenuService serviceTerpakai = new MenuService(
                                repositoryTerpakai,
                                kategoriRepository);

                serviceTerpakai.tambahMenu(
                                "M001",
                                "Nasi Goreng",
                                makanan.getIdKategori(),
                                new BigDecimal("25000"),
                                10,
                                true);

                assertThrows(
                                IllegalArgumentException.class,
                                () -> serviceTerpakai.hapusMenu("M001"));

                assertNotNull(serviceTerpakai.cariKode("M001"));
        }
}
