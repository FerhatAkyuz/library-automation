package com.library.security;

import com.library.domain.enums.Role;
import com.library.domain.exception.AuthenticationException;
import com.library.domain.exception.AuthorizationException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AuthorizerTest {

    private final SessionContext session = new SessionContext();
    private final Authorizer authorizer = new Authorizer(session);

    private void loginAs(Role role) {
        session.start(new AuthenticatedUser(1L, "u", "Kullanıcı", role));
    }

    @Test
    void noSession_throwsAuthenticationException() {
        assertThatThrownBy(authorizer::requireStaff).isInstanceOf(AuthenticationException.class);
        assertThatThrownBy(authorizer::requireAdmin).isInstanceOf(AuthenticationException.class);
    }

    @Test
    void admin_passesAllChecks() {
        loginAs(Role.ADMIN);
        assertThat(authorizer.requireAdmin().role()).isEqualTo(Role.ADMIN);
        assertThat(authorizer.requireStaff().role()).isEqualTo(Role.ADMIN);
    }

    @Test
    void librarian_isStaffButNotAdmin() {
        loginAs(Role.LIBRARIAN);
        assertThat(authorizer.requireStaff().role()).isEqualTo(Role.LIBRARIAN);
        assertThatThrownBy(authorizer::requireAdmin).isInstanceOf(AuthorizationException.class);
    }

    @Test
    void member_isRejectedFromStaffAndAdminActions() {
        loginAs(Role.MEMBER);
        assertThatThrownBy(authorizer::requireStaff).isInstanceOf(AuthorizationException.class);
        assertThatThrownBy(authorizer::requireAdmin).isInstanceOf(AuthorizationException.class);
    }

    @Test
    void requireRole_withoutRoles_throwsIllegalArgument() {
        loginAs(Role.ADMIN);
        assertThatThrownBy(authorizer::requireRole).isInstanceOf(IllegalArgumentException.class);
    }
}
