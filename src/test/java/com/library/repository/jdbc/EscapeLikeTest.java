package com.library.repository.jdbc;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Docker gerektirmeyen birim testi: arama metnindeki LIKE joker karakterlerinin kaçırılması.
 */
class EscapeLikeTest {

    @Test
    void plainText_isUnchanged() {
        assertThat(AbstractJdbcRepository.escapeLike("Orhan Pamuk")).isEqualTo("Orhan Pamuk");
    }

    @Test
    void percentAndUnderscore_areEscaped() {
        assertThat(AbstractJdbcRepository.escapeLike("100%")).isEqualTo("100\\%");
        assertThat(AbstractJdbcRepository.escapeLike("a_b")).isEqualTo("a\\_b");
    }

    @Test
    void backslash_isEscapedFirst_soEscapesAreNotDoubled() {
        assertThat(AbstractJdbcRepository.escapeLike("a\\b")).isEqualTo("a\\\\b");
        assertThat(AbstractJdbcRepository.escapeLike("\\%")).isEqualTo("\\\\\\%");
    }

    @Test
    void emptyText_staysEmpty() {
        assertThat(AbstractJdbcRepository.escapeLike("")).isEmpty();
    }
}
