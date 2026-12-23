import java.io.FileInputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Properties;

public class CekKoneksi {
    public static void main(String[] args) throws Exception {
        Properties p = new Properties();
        try (FileInputStream in = new FileInputStream("config.properties")) {
            p.load(in);
        }
        try (Connection c = DriverManager.getConnection(
                p.getProperty("db.url"), p.getProperty("db.user"), p.getProperty("db.password"));
             Statement s = c.createStatement();
             ResultSet rs = s.executeQuery(
                "SELECT COUNT(*) FROM pengguna")) {
            rs.next();
            System.out.println("TERHUBUNG. Jumlah pengguna: " + rs.getInt(1));
        } catch (SQLException e) {
            System.out.println("GAGAL: " + e.getMessage());
        }
    }
}