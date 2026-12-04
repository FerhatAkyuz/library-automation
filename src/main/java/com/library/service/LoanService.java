package com.library.service;

import com.library.domain.model.Loan;
import com.library.domain.enums.LoanStatus;

import java.time.LocalDate;
import java.util.List;

public interface LoanService {

    Loan borrowCopy(Long memberId, Long copyId, Long processedBy, LocalDate loanDate, LocalDate dueDate);

    Loan returnLoan(Long loanId, LocalDate returnDate);

    Loan renewLoan(Long loanId, LocalDate newDueDate);

    Loan getById(Long loanId);

    List<Loan> listByMemberId(Long memberId);

    List<Loan> listByStatus(LoanStatus status);

    List<Loan> listOverdue(LocalDate asOfDate);
}