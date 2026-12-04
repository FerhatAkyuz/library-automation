package com.library.service;

import com.library.domain.enums.Role;
import com.library.domain.model.User;

import java.util.List;

/**
 * Kullanıcı hesabı yönetimi. Aksi belirtilmedikçe işlemler yalnızca ADMIN içindir.
 */
public interface UserService {

    /**
     * @param username    kullanıcı adı
     * @param rawPassword düz şifre ({@code PasswordPolicy} kurallarına uymalı)
     * @param fullName    ad soyad
     * @param role        rol
     * @return kaydedilen kullanıcı
     * @throws com.library.domain.exception.BusinessRuleException kullanıcı adı kullanılıyorsa
     */
    User createUser(String username, String rawPassword, String fullName, Role role);

    /**
     * Oturumdaki kullanıcı kendi şifresini değiştirir (her rol yapabilir).
     *
     * @param currentPassword mevcut şifre
     * @param newPassword     yeni şifre
     */
    void changeOwnPassword(String currentPassword, String newPassword);

    /**
     * Yönetici, bir kullanıcının şifresini sıfırlar.
     */
    void resetPassword(Long userId, String newPassword);

    /**
     * Rolü değiştirir; son aktif yönetici başka role çekilemez.
     */
    User changeRole(Long userId, Role newRole);

    /**
     * Hesabı aktif/pasif yapar; yönetici kendini ve son aktif yöneticiyi pasifleştiremez.
     */
    User setActive(Long userId, boolean active);

    /**
     * @return tüm kullanıcılar
     */
    List<User> listAll();
}
