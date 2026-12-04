package com.library.security;

import com.library.domain.enums.Role;
import com.library.domain.exception.AuthenticationException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SessionContextTest {

    private final SessionContext session = new SessionContext();
    private final AuthenticatedUser admin = new AuthenticatedUser(1L, "admin", "Yönetici", Role.ADMIN);

    @Test
    void newSession_hasNoUser() {
        assertThat(session.current()).isEmpty();
        assertThatThrownBy(session::requireCurrent).isInstanceOf(AuthenticationException.class);
    }

    @Test
    void start_thenClear_updatesCurrentUser() {
        session.start(admin);
        assertThat(session.requireCurrent()).isEqualTo(admin);

        session.clear();
        assertThat(session.current()).isEmpty();
    }

    @Test
    void authenticatedUser_isStaffFollowsRole() {
        assertThat(admin.isStaff()).isTrue();
        assertThat(new AuthenticatedUser(2L, "uye", "Üye", Role.MEMBER).isStaff()).isFalse();
    }
}
