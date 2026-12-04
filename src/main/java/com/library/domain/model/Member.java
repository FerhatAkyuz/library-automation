package com.library.domain.model;

import com.library.domain.enums.MembershipType;

import com.library.domain.exception.ValidationException;
import com.library.util.Validation;

import java.time.LocalDate;
import java.util.Locale;
import java.util.Objects;

public final class Member extends BaseEntity {

    public static final int MEMBER_NO_MAX_LENGTH = 20;
    public static final int FULL_NAME_MAX_LENGTH = 100;
    public static final int EMAIL_MAX_LENGTH = 120;
    public static final int PHONE_MAX_LENGTH = 20;

    private String memberNo;
    private String fullName;
    private String email;
    private String phone;
    private MembershipType membershipType = MembershipType.STANDARD;
    private boolean active = true;
    private LocalDate registeredAt = LocalDate.now();

    public Member() {
        super();
    }

    public Member(String memberNo, String fullName, String email, MembershipType membershipType) {
        super();
        setMemberNo(memberNo);
        setFullName(fullName);
        setEmail(email);
        setMembershipType(membershipType);
        this.active = true;
        this.registeredAt = LocalDate.now();
    }

    public String getMemberNo() {
        return memberNo;
    }

    public void setMemberNo(String memberNo) {
        this.memberNo = Validation.requireText(memberNo, "Üye numarası", MEMBER_NO_MAX_LENGTH);
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = Validation.requireText(fullName, "Üye adı soyadı", FULL_NAME_MAX_LENGTH);
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        String normalized = Validation.optionalText(email, "E-posta", EMAIL_MAX_LENGTH);
        if (normalized == null) {
            this.email = null;
            return;
        }
        normalized = normalized.toLowerCase(Locale.ROOT);
        int atIndex = normalized.indexOf('@');
        if (atIndex <= 0 || atIndex == normalized.length() - 1
                || normalized.indexOf(' ', atIndex) >= 0
                || !normalized.substring(atIndex + 1).contains(".")) {
            throw new ValidationException("E-posta", "Geçersiz e-posta adresi: " + email);
        }
        this.email = normalized;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = Validation.optionalText(phone, "Telefon", PHONE_MAX_LENGTH);
    }

    public MembershipType getMembershipType() {
        return membershipType;
    }

    public void setMembershipType(MembershipType membershipType) {
        this.membershipType = Objects.requireNonNull(membershipType, "Üyelik tipi boş olamaz.");
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public LocalDate getRegisteredAt() {
        return registeredAt;
    }

    public void setRegisteredAt(LocalDate registeredAt) {
        this.registeredAt = Objects.requireNonNull(registeredAt, "Kayıt tarihi boş olamaz.");
    }

    @Override
    public String toString() {
        return "Member{id=" + getId() + ", memberNo=" + memberNo + ", fullName=" + fullName
                + ", membershipType=" + membershipType + ", active=" + active + "}";
    }
}