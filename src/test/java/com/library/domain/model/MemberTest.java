package com.library.domain.model;

import com.library.domain.enums.MembershipType;

import com.library.domain.exception.ValidationException;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MemberTest {

    @Test
    void validMember_setsFieldsAndNormalizesEmail() {
        Member member = new Member("  MEM-101  ", "  Ayşe Yılmaz  ", "  AYSE@Example.COM ", MembershipType.STUDENT);

        assertThat(member.isNew()).isTrue();
        assertThat(member.getMemberNo()).isEqualTo("MEM-101");
        assertThat(member.getFullName()).isEqualTo("Ayşe Yılmaz");
        assertThat(member.getEmail()).isEqualTo("ayse@example.com");
        assertThat(member.getMembershipType()).isEqualTo(MembershipType.STUDENT);
        assertThat(member.isActive()).isTrue();
        assertThat(member.getRegisteredAt()).isNotNull();
    }

    @Test
    void blankRequiredFields_throwValidationException() {
        assertThatThrownBy(() -> new Member("   ", "Ali Kaya", "ali@example.com", MembershipType.STANDARD))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> new Member("MEM-102", "  ", "ali@example.com", MembershipType.STANDARD))
                .isInstanceOf(ValidationException.class);
    }

    @Test
    void invalidEmail_throwsValidationException() {
        Member member = new Member("MEM-103", "Mehmet Demir", null, MembershipType.TEACHER);

        assertThat(member.getEmail()).isNull();
        assertThatThrownBy(() -> member.setEmail("gecersiz-eposta"))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> member.setEmail("kullanici@domain"))
                .isInstanceOf(ValidationException.class);
    }

    @Test
    void registeredAt_cannotBeNull() {
        Member member = new Member("MEM-104", "Zeynep Kara", null, MembershipType.STANDARD);

        assertThatThrownBy(() -> member.setRegisteredAt((LocalDate) null))
                .isInstanceOf(NullPointerException.class);
    }
}