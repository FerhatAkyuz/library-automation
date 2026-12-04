package com.library.domain.model;

import com.library.domain.enums.Role;
import com.library.domain.exception.ValidationException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class UserTest {

    private static final String HASH = "$2a$12$abcdefghijklmnopqrstuvabcdefghijklmnopqrstuvabcdefghi";

    @Test
    void constructor_normalizesUsernameAndDefaultsToActive() {
        User user = new User("  Admin.User ", HASH, " Ali Veli ", Role.ADMIN);

        assertThat(user.getUsername()).isEqualTo("admin.user");
        assertThat(user.getFullName()).isEqualTo("Ali Veli");
        assertThat(user.getRole()).isEqualTo(Role.ADMIN);
        assertThat(user.isActive()).isTrue();
        assertThat(user.isNew()).isTrue();
    }

    @Test
    void setUsername_tooShort_throwsValidationException() {
        assertThatThrownBy(() -> new User("ab", HASH, "Ali", Role.MEMBER))
                .isInstanceOf(ValidationException.class);
    }

    @Test
    void setUsername_invalidCharacters_throwsValidationException() {
        assertThatThrownBy(() -> new User("ali veli", HASH, "Ali", Role.MEMBER))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> new User("ali@x", HASH, "Ali", Role.MEMBER))
                .isInstanceOf(ValidationException.class);
    }

    @Test
    void setPasswordHash_blank_throwsValidationException() {
        assertThatThrownBy(() -> new User("ali", " ", "Ali", Role.MEMBER))
                .isInstanceOf(ValidationException.class);
    }

    @Test
    void setRole_null_throwsNullPointerException() {
        User user = new User("ali", HASH, "Ali", Role.MEMBER);
        assertThatThrownBy(() -> user.setRole(null)).isInstanceOf(NullPointerException.class);
    }

    @Test
    void toString_neverContainsPasswordHash() {
        User user = new User("ali", HASH, "Ali", Role.LIBRARIAN);
        assertThat(user.toString()).doesNotContain(HASH).contains("ali");
    }
}
