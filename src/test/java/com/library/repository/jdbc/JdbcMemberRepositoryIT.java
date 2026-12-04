package com.library.repository.jdbc;

import com.library.config.AppProperties;
import com.library.config.ConnectionPool;
import com.library.config.DatabaseConfig;
import com.library.config.DatabaseMigrator;
import com.library.domain.exception.NotFoundException;
import com.library.domain.model.Member;
import com.library.domain.enums.MembershipType;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.*;

@Testcontainers(disabledWithoutDocker = true)
class JdbcMemberRepositoryIT {

    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("test")
            .withUsername("test")
            .withPassword("test");

    private static ConnectionPool pool;
    private static JdbcMemberRepository repository;

    @BeforeAll
    static void setUpClass() {
        DatabaseConfig config = new DatabaseConfig(
                POSTGRES.getJdbcUrl(),
                POSTGRES.getUsername(),
                POSTGRES.getPassword(),
                "MemberRepoTestPool",
                3, 1, 5_000, 0, 0, 0
        );
        pool = new ConnectionPool(config);
        new DatabaseMigrator(pool.getDataSource(),
                new AppProperties(new Properties(), Map.of(), new Properties(), Map.of())).migrate();
        repository = new JdbcMemberRepository(pool);
    }

    @AfterAll
    static void tearDownClass() {
        if (pool != null) {
            pool.close();
        }
    }

    @BeforeEach
    void cleanDatabase() throws SQLException {
        try (Connection conn = pool.getConnection();
             Statement stmt = conn.createStatement()) {
            stmt.execute("TRUNCATE TABLE loans, book_copies, books, book_authors, book_categories, "
                    + "authors, categories, publishers, members, users RESTART IDENTITY CASCADE");
        }
    }

    @Test
    void saveAndFindById_persistsAllFieldsAndMembershipEnum() {
        Member member = new Member("M-001", "Zeynep Kaya", "Zeynep@Example.COM", MembershipType.STUDENT);
        member.setPhone("05551234567");
        member.setRegisteredAt(LocalDate.of(2026, 10, 1));

        Member saved = repository.save(member);

        assertNotNull(saved.getId());
        assertNotNull(saved.getCreatedAt());
        assertEquals("zeynep@example.com", saved.getEmail());
        assertEquals(MembershipType.STUDENT, saved.getMembershipType());

        Optional<Member> found = repository.findById(saved.getId());
        assertTrue(found.isPresent());
        assertEquals("M-001", found.get().getMemberNo());
        assertEquals("Zeynep Kaya", found.get().getFullName());
        assertEquals("05551234567", found.get().getPhone());
        assertEquals(MembershipType.STUDENT, found.get().getMembershipType());
        assertEquals(LocalDate.of(2026, 10, 1), found.get().getRegisteredAt());
        assertTrue(found.get().isActive());
    }

    @Test
    void update_modifiesExistingMemberAndUpdatesTimestamp() {
        Member saved = repository.save(new Member("M-002", "Ali Demir", "ali@example.com", MembershipType.STANDARD));
        saved.setFullName("Ali Veli Demir");
        saved.setMembershipType(MembershipType.TEACHER);
        saved.setActive(false);

        Member updated = repository.save(saved);

        assertEquals("Ali Veli Demir", updated.getFullName());
        assertEquals(MembershipType.TEACHER, updated.getMembershipType());
        assertFalse(updated.isActive());
        assertNotNull(updated.getUpdatedAt());
    }

    @Test
    void findByMemberNoAndEmail_andSearchByName_workAsExpected() {
        repository.save(new Member("M-010", "Ahmet Yılmaz", "ahmet.yilmaz@example.com", MembershipType.STANDARD));
        repository.save(new Member("M-011", "Ayşe Yılmaz", "ayse.yilmaz@example.com", MembershipType.TEACHER));

        assertTrue(repository.existsByMemberNo("M-010"));
        assertTrue(repository.existsByEmail("AHMET.YILMAZ@EXAMPLE.COM"));
        assertEquals("M-010", repository.findByMemberNo("M-010").orElseThrow().getMemberNo());
        assertEquals("M-011", repository.findByEmail("ayse.yilmaz@example.com").orElseThrow().getMemberNo());

        List<Member> matches = repository.searchByName("Yılmaz");
        assertEquals(2, matches.size());
    }

    @Test
    void updateNonExistentMember_throwsNotFoundException() {
        Member ghost = new Member("M-999", "Hayalet Üye", "ghost@example.com", MembershipType.STANDARD);
        ghost.setId(999999L);

        assertThrows(NotFoundException.class, () -> repository.save(ghost));
    }
}