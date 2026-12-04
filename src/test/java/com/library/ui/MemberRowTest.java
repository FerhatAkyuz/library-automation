package com.library.ui;

import com.library.domain.enums.MembershipType;
import com.library.domain.model.Member;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class MemberRowTest {

    @Test
    void from_fullMember_formatsFieldsForDisplay() {
        Member member = new Member("M-001", "Zeynep Kaya", "zeynep@example.com", MembershipType.STUDENT);
        member.setId(3L);
        member.setPhone("05551234567");
        member.setRegisteredAt(LocalDate.of(2026, 12, 4));

        MemberRow row = MemberRow.from(member);

        assertThat(row.id()).isEqualTo(3L);
        assertThat(row.membershipType()).isEqualTo("Öğrenci");
        assertThat(row.registeredAt()).isEqualTo("04.12.2026");
        assertThat(row.statusText()).isEqualTo("Aktif");
        assertThat(row.phone()).isEqualTo("05551234567");
    }

    @Test
    void from_memberWithoutContactAndInactive_usesEmptyTextAndPassiveStatus() {
        Member member = new Member("M-002", "Ali Veli", null, MembershipType.STANDARD);
        member.setId(4L);
        member.setActive(false);

        MemberRow row = MemberRow.from(member);

        assertThat(row.email()).isEmpty();
        assertThat(row.phone()).isEmpty();
        assertThat(row.statusText()).isEqualTo("Pasif");
    }
}
