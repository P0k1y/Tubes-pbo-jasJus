package id.pbo.resjus.repository;

import java.util.HashMap;
import java.util.Map;

import id.pbo.resjus.model.Pengguna;

public class PenggunaRepositoryMemori implements PenggunaRepository {

    private final Map<String, Pengguna> data = new HashMap<>();

    public void simpan(Pengguna pengguna) {
        data.put(pengguna.getUsername(), pengguna);
    }

    @Override
    public Pengguna cariByUsername(String username) {
        return data.get(username);
    }
}