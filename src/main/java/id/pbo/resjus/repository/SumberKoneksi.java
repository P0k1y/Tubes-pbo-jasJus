package id.pbo.resjus.repository;

import java.sql.Connection;
import java.sql.SQLException;

/** Penyedia koneksi database; diisi dari luar agar repository tidak terikat ke kelas konfigurasi tertentu. */
@FunctionalInterface
public interface SumberKoneksi {
    Connection buka() throws SQLException;
}