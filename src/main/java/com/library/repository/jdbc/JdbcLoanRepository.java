package com.library.repository.jdbc;

import com.library.config.ConnectionPool;
import com.library.domain.exception.NotFoundException;
import com.library.domain.model.Loan;
import com.library.domain.enums.LoanStatus;
import com.library.repository.LoanRepository;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public final class JdbcLoanRepository extends AbstractJdbcRepository<Loan> implements LoanRepository {

    private static final String LABEL = "Ödünç kaydı";

    public JdbcLoanRepository(ConnectionPool pool) {
        super(pool, "loans", LABEL, JdbcLoanRepository::mapRow);
    }

    @Override
    public List<Loan> findByMemberId(Long memberId) {
        Objects.requireNonNull(memberId, "memberId");
        return findMany("SELECT * FROM loans WHERE member_id = ? ORDER BY loan_date DESC, id DESC",
                ps -> ps.setLong(1, memberId));
    }

    @Override
    public List<Loan> findByCopyId(Long copyId) {
        Objects.requireNonNull(copyId, "copyId");
        return findMany("SELECT * FROM loans WHERE copy_id = ? ORDER BY loan_date DESC, id DESC",
                ps -> ps.setLong(1, copyId));
    }

    @Override
    public Optional<Loan> findActiveByCopyId(Long copyId) {
        Objects.requireNonNull(copyId, "copyId");
        return findOne("SELECT * FROM loans WHERE copy_id = ? AND status = 'ACTIVE'::loan_status_enum "
                + "ORDER BY id DESC LIMIT 1", ps -> ps.setLong(1, copyId));
    }

    @Override
    public List<Loan> findByStatus(LoanStatus status) {
        Objects.requireNonNull(status, "status");
        return findMany("SELECT * FROM loans WHERE status = ?::loan_status_enum ORDER BY due_date ASC, id ASC",
                ps -> ps.setString(1, status.name()));
    }

    @Override
    public List<Loan> findOverdue(LocalDate asOfDate) {
        Objects.requireNonNull(asOfDate, "asOfDate");
        return findMany("SELECT * FROM loans WHERE return_date IS NULL "
                        + "AND status IN ('ACTIVE'::loan_status_enum, 'OVERDUE'::loan_status_enum) "
                        + "AND due_date < ? ORDER BY due_date ASC, id ASC",
                ps -> ps.setDate(1, Date.valueOf(asOfDate)));
    }

    @Override
    protected Loan insert(Connection connection, Loan loan) throws SQLException {
        String sql = "INSERT INTO loans (member_id, copy_id, processed_by, loan_date, due_date, "
                + "return_date, renew_count, status) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?::loan_status_enum) "
                + "RETURNING id, created_at, updated_at";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            bindLoanColumns(ps, loan);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                mapBaseColumns(loan, rs);
            }
        }
        return loan;
    }

    @Override
    protected Loan update(Connection connection, Loan loan) throws SQLException {
        String sql = "UPDATE loans SET member_id = ?, copy_id = ?, processed_by = ?, loan_date = ?, "
                + "due_date = ?, return_date = ?, renew_count = ?, status = ?::loan_status_enum "
                + "WHERE id = ? RETURNING updated_at";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            bindLoanColumns(ps, loan);
            ps.setLong(9, loan.getId());
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new NotFoundException(LABEL, loan.getId());
                }
                loan.setUpdatedAt(rs.getObject("updated_at", LocalDateTime.class));
            }
        }
        return loan;
    }

    private static void bindLoanColumns(PreparedStatement ps, Loan loan) throws SQLException {
        ps.setLong(1, loan.getMemberId());
        ps.setLong(2, loan.getCopyId());
        ps.setLong(3, loan.getProcessedBy());
        ps.setDate(4, Date.valueOf(loan.getLoanDate()));
        ps.setDate(5, Date.valueOf(loan.getDueDate()));
        if (loan.getReturnDate() == null) {
            ps.setNull(6, Types.DATE);
        } else {
            ps.setDate(6, Date.valueOf(loan.getReturnDate()));
        }
        ps.setInt(7, loan.getRenewCount());
        ps.setString(8, loan.getStatus().name());
    }

    static Loan mapRow(ResultSet rs) throws SQLException {
        Loan loan = new Loan();
        mapBaseColumns(loan, rs);
        loan.setMemberId(rs.getLong("member_id"));
        loan.setCopyId(rs.getLong("copy_id"));
        loan.setProcessedBy(rs.getLong("processed_by"));
        Date loanDate = rs.getDate("loan_date");
        if (loanDate != null) {
            loan.setLoanDate(loanDate.toLocalDate());
        }
        Date dueDate = rs.getDate("due_date");
        if (dueDate != null) {
            loan.setDueDate(dueDate.toLocalDate());
        }
        Date returnDate = rs.getDate("return_date");
        if (returnDate != null) {
            loan.setReturnDate(returnDate.toLocalDate());
        }
        loan.setRenewCount(rs.getInt("renew_count"));
        loan.setStatus(LoanStatus.valueOf(rs.getString("status")));
        return loan;
    }
}