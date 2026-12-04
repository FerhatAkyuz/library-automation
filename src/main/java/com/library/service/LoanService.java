package com.library.service;

import com.library.domain.model.Loan;
import com.library.domain.enums.LoanStatus;

import java.time.LocalDate;
import java.util.List;

public interface LoanService {

    /**
     * Nüshayı üyeye ödünç verir. İşlemi yapan personel, oturumdaki kullanıcıdan alınır.
     *
     * @throws com.library.domain.exception.AuthenticationException oturum yoksa
     * @throws com.library.domain.exception.AuthorizationException  kullanıcı personel değilse
     */
    Loan borrowCopy(Long memberId, Long copyId, LocalDate loanDate, LocalDate dueDate);

    Loan returnLoan(Long loanId, LocalDate returnDate);

    Loan renewLoan(Long loanId, LocalDate newDueDate);

    Loan getById(Long loanId);

    List<Loan> listByMemberId(Long memberId);

    List<Loan> listByStatus(LoanStatus status);

    List<Loan> listOverdue(LocalDate asOfDate);
}