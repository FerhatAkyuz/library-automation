package com.library.ui;

import com.library.domain.model.Member;

import java.time.format.DateTimeFormatter;

/**
 * Üye tablosunda bir satır: üyenin tabloda gösterilecek düz (metin) özeti.
 *
 * @param id             üye kimliği
 * @param memberNo       üye numarası
 * @param fullName       ad soyad
 * @param email          e-posta; yoksa boş metin
 * @param phone          telefon; yoksa boş metin
 * @param membershipType üyelik tipinin Türkçe adı
 * @param active         üye aktif mi
 * @param registeredAt   kayıt tarihi (gg.aa.yyyy)
 */
public record MemberRow(Long id, String memberNo, String fullName, String email, String phone,
                        String membershipType, boolean active, String registeredAt) {

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd.MM.yyyy");

    /**
     * @param member üye
     * @return tablo satırı
     */
    public static MemberRow from(Member member) {
        return new MemberRow(
                member.getId(),
                member.getMemberNo(),
                member.getFullName(),
                member.getEmail() == null ? "" : member.getEmail(),
                member.getPhone() == null ? "" : member.getPhone(),
                member.getMembershipType().getDisplayName(),
                member.isActive(),
                member.getRegisteredAt().format(DATE_FORMAT));
    }

    /**
     * @return "Aktif" veya "Pasif"
     */
    public String statusText() {
        return active ? "Aktif" : "Pasif";
    }
}
