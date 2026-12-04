package com.library.repository;

import com.library.domain.enums.Role;
import com.library.domain.model.User;

import java.util.Optional;

/**
 * {@link User} varlığı için repository sözleşmesi.
 */
public interface UserRepository extends Repository<User, Long> {

    /**
     * @param username kullanıcı adı (büyük/küçük harf duyarsız aranır)
     * @return bulunan kullanıcı veya boş {@link Optional}
     */
    Optional<User> findByUsername(String username);

    /**
     * @param username kullanıcı adı (büyük/küçük harf duyarsız)
     * @return bu adla kullanıcı varsa {@code true}
     */
    boolean existsByUsername(String username);

    /**
     * @param role sayılacak rol
     * @return o roldeki <b>aktif</b> kullanıcı sayısı (son yöneticiyi korumak için kullanılır)
     */
    long countActiveByRole(Role role);
}
