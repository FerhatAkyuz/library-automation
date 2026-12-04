package com.library.repository;

import com.library.domain.model.Loan;
import com.library.domain.model.LoanStatus;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface LoanRepository extends Repository<Loan, Long> {

    List<Loan> findByMemberId(Long memberId);

    List<Loan> findByCopyId(Long copyId);

    Optional<Loan> findActiveByCopyId(Long copyId);

    List<Loan> findByStatus(LoanStatus status);

    List<Loan> findOverdue(LocalDate asOfDate);
}