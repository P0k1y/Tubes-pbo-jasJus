package id.pbo.resjus.repository;

import java.sql.Connection;
import java.sql.SQLException;

import id.pbo.resjus.config.DbConnection;

/** Menghubungkan repository pengguna ke DbConnection tim (satu-satunya sumber koneksi). */
public class KoneksiDatabase implements SumberKoneksi {

    @Override
    public Connection buka() throws SQLException {
        try {
            return DbConnection.getConnection();
        } catch (SQLException e) {
            throw e;
        } catch (Exception e) {
            throw new SQLException("Gagal membuka koneksi database: " + e.getMessage(), e);
        }
    }
}