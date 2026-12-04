package com.library.repository.jdbc;

import com.library.config.ConnectionPool;
import com.library.domain.exception.NotFoundException;
import com.library.domain.model.Member;
import com.library.domain.enums.MembershipType;
import com.library.repository.MemberRepository;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

public final class JdbcMemberRepository extends AbstractJdbcRepository<Member> implements MemberRepository {

    private static final String LABEL = "Üye";

    public JdbcMemberRepository(ConnectionPool pool) {
        super(pool, "members", LABEL, JdbcMemberRepository::mapRow);
    }

    @Override
    public Optional<Member> findByMemberNo(String memberNo) {
        Objects.requireNonNull(memberNo, "memberNo");
        return findOne("SELECT * FROM members WHERE member_no = ?", ps -> ps.setString(1, memberNo.strip()));
    }

    @Override
    public Optional<Member> findByEmail(String email) {
        Objects.requireNonNull(email, "email");
        return findOne("SELECT * FROM members WHERE LOWER(email) = ?",
                ps -> ps.setString(1, email.strip().toLowerCase(Locale.ROOT)));
    }

    @Override
    public boolean existsByMemberNo(String memberNo) {
        Objects.requireNonNull(memberNo, "memberNo");
        return exists("SELECT EXISTS (SELECT 1 FROM members WHERE member_no = ?)",
                ps -> ps.setString(1, memberNo.strip()));
    }

    @Override
    public boolean existsByEmail(String email) {
        Objects.requireNonNull(email, "email");
        return exists("SELECT EXISTS (SELECT 1 FROM members WHERE LOWER(email) = ?)",
                ps -> ps.setString(1, email.strip().toLowerCase(Locale.ROOT)));
    }

    @Override
    public List<Member> searchByName(String fragment) {
        Objects.requireNonNull(fragment, "fragment");
        String pattern = "%" + escapeLike(fragment) + "%";
        return findMany("SELECT * FROM members WHERE full_name ILIKE ? ESCAPE '\\' ORDER BY full_name, id",
                ps -> ps.setString(1, pattern));
    }

    @Override
    protected Member insert(Connection connection, Member member) throws SQLException {
        String sql = "INSERT INTO members (member_no, full_name, email, phone, membership_type, active, registered_at) "
                + "VALUES (?, ?, ?, ?, ?::membership_enum, ?, ?) "
                + "RETURNING id, created_at, updated_at";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            bindMemberColumns(ps, member);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                mapBaseColumns(member, rs);
            }
        }
        return member;
    }

    @Override
    protected Member update(Connection connection, Member member) throws SQLException {
        String sql = "UPDATE members SET member_no = ?, full_name = ?, email = ?, phone = ?, "
                + "membership_type = ?::membership_enum, active = ?, registered_at = ? "
                + "WHERE id = ? RETURNING updated_at";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            bindMemberColumns(ps, member);
            ps.setLong(8, member.getId());
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new NotFoundException(LABEL, member.getId());
                }
                member.setUpdatedAt(rs.getObject("updated_at", LocalDateTime.class));
            }
        }
        return member;
    }

    private static void bindMemberColumns(PreparedStatement ps, Member member) throws SQLException {
        ps.setString(1, member.getMemberNo());
        ps.setString(2, member.getFullName());
        if (member.getEmail() == null) {
            ps.setNull(3, Types.VARCHAR);
        } else {
            ps.setString(3, member.getEmail());
        }
        if (member.getPhone() == null) {
            ps.setNull(4, Types.VARCHAR);
        } else {
            ps.setString(4, member.getPhone());
        }
        ps.setString(5, member.getMembershipType().name());
        ps.setBoolean(6, member.isActive());
        ps.setDate(7, Date.valueOf(member.getRegisteredAt()));
    }

    static Member mapRow(ResultSet rs) throws SQLException {
        Member member = new Member();
        mapBaseColumns(member, rs);
        member.setMemberNo(rs.getString("member_no"));
        member.setFullName(rs.getString("full_name"));
        member.setEmail(rs.getString("email"));
        member.setPhone(rs.getString("phone"));
        member.setMembershipType(MembershipType.valueOf(rs.getString("membership_type")));
        member.setActive(rs.getBoolean("active"));
        Date regDate = rs.getDate("registered_at");
        if (regDate != null) {
            member.setRegisteredAt(regDate.toLocalDate());
        }
        return member;
    }
}