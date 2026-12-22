package id.pbo.resjus.repository;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

import id.pbo.resjus.model.Pengguna;

/**
 * Repository di memori. Kebijakannya disamakan dengan tabel pengguna di MySQL:
 * username unik dan pencarian tidak membedakan huruf besar atau kecil
 * (kolom username di database memakai collation utf8mb4_0900_ai_ci).
 */
public class PenggunaRepositoryMemori implements PenggunaRepository {

    private final Map<String, Pengguna> data = new HashMap<>();

    /**
     * @throws IllegalArgumentException jika username sudah dipakai (seperti UNIQUE di database)
     */
    public void simpan(Pengguna pengguna) {
        String kunci = kunci(pengguna.getUsername());
        if (data.containsKey(kunci)) {
            throw new IllegalArgumentException(
                    "Username sudah dipakai: " + pengguna.getUsername());
        }
        data.put(kunci, pengguna);
    }

    @Override
    public Pengguna cariByUsername(String username) {
        return username == null ? null : data.get(kunci(username));
    }

    private static String kunci(String username) {
        return username.toLowerCase(Locale.ROOT);
    }
}