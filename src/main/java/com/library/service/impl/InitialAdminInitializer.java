package com.library.service.impl;

import com.library.domain.enums.Role;
import com.library.domain.model.User;
import com.library.repository.UserRepository;
import com.library.security.PasswordHasher;
import com.library.security.PasswordPolicy;

import java.util.Objects;

/**
 * Sistem ilk kez açıldığında (hiç kullanıcı yokken) ilk yöneticiyi oluşturur.
 *
 * <p><b>Neden migration değil?</b> Şifreyi SQL dosyasına gömmek, şifrenin Git geçmişine girmesi ve
 * herkes tarafından bilinmesi demektir. Burada şifre dışarıdan (ortam değişkeni
 * {@code LIBRARY_ADMIN_PASSWORD}) verilir, hash'lenir ve yalnızca hash saklanır.</p>
 *
 * <p>Oturum gerektirmez (henüz kimse yoktur); bu yüzden {@code UserService} yerine ayrı bir sınıftır
 * ve yalnızca uygulama açılışında çağrılmalıdır.</p>
 */
public final class InitialAdminInitializer {

    public static final String DEFAULT_USERNAME = "admin";

    private final UserRepository userRepository;
    private final PasswordHasher passwordHasher;

    public InitialAdminInitializer(UserRepository userRepository, PasswordHasher passwordHasher) {
        this.userRepository = Objects.requireNonNull(userRepository, "userRepository");
        this.passwordHasher = Objects.requireNonNull(passwordHasher, "passwordHasher");
    }

    /**
     * @param rawPassword ilk yöneticinin şifresi; kullanıcı zaten varsa yok sayılır
     * @return yönetici oluşturulduysa {@code true}; sistemde zaten kullanıcı varsa {@code false}
     * @throws com.library.domain.exception.ValidationException kullanıcı yok ve şifre politikaya uymuyorsa
     *         (şifre verilmemesi de buna girer)
     */
    public boolean ensureInitialAdmin(String rawPassword) {
        if (userRepository.count() > 0) {
            return false;
        }
        PasswordPolicy.validate(rawPassword);
        userRepository.save(new User(DEFAULT_USERNAME, passwordHasher.hash(rawPassword),
                "Sistem Yöneticisi", Role.ADMIN));
        return true;
    }
}
