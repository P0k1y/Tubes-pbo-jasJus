package id.pbo.resjus.repository;

import id.pbo.resjus.model.Pengguna;

public interface PenggunaRepository {

    /** Mengembalikan pengguna dengan username tersebut, atau null jika tidak ada. */
    Pengguna cariByUsername(String username);
}