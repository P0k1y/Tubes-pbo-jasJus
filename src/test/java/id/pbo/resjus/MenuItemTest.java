package id.pbo.resjus;

import id.pbo.resjus.model.KategoriMenu;
import id.pbo.resjus.model.MenuItem;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class MenuItemTest {

    private final KategoriMenu kat = new KategoriMenu(1, "Makanan");

    private MenuItem buatMenu(int stok) {
        return new MenuItem(1, "M001", "Nasi Goreng", kat,
                new BigDecimal("25000"), stok, true);
    }

    @Test
    void stokCukup_falseJikaJumlahMelebihiStok() {
        assertFalse(buatMenu(3).stokCukup(5));
    }

    @Test
    void kurangiStok_melemparExceptionJikaStokKurang() {
        MenuItem m = buatMenu(3);
        assertThrows(IllegalArgumentException.class, () -> m.kurangiStok(5));
    }
}