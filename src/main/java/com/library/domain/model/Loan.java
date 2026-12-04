package com.library.domain.model;

import com.library.domain.enums.LoanStatus;

import com.library.domain.exception.BusinessRuleException;
import com.library.domain.exception.ValidationException;

import java.time.LocalDate;
import java.util.Objects;

public final class Loan extends BaseEntity {

    public static final int MAX_RENEW_COUNT = 2;

    private Long memberId;
    private Long copyId;
    private Long processedBy;
    private LocalDate loanDate = LocalDate.now();
    private LocalDate dueDate;
    private LocalDate returnDate;
    private int renewCount;
    private LoanStatus status = LoanStatus.ACTIVE;

    public Loan() {
        super();
    }

    public Loan(Long memberId, Long copyId, Long processedBy, LocalDate loanDate, LocalDate dueDate) {
        super();
        setMemberId(memberId);
        setCopyId(copyId);
        setProcessedBy(processedBy);
        setLoanDate(loanDate);
        setDueDate(dueDate);
        this.renewCount = 0;
        this.status = LoanStatus.ACTIVE;
    }

    public Long getMemberId() {
        return memberId;
    }

    public void setMemberId(Long memberId) {
        if (memberId == null || memberId <= 0) {
            throw new ValidationException("Üye kimliği", "Geçerli bir üye kimliği girilmelidir.");
        }
        this.memberId = memberId;
    }

    public Long getCopyId() {
        return copyId;
    }

    public void setCopyId(Long copyId) {
        if (copyId == null || copyId <= 0) {
            throw new ValidationException("Nüsha kimliği", "Geçerli bir nüsha kimliği girilmelidir.");
        }
        this.copyId = copyId;
    }

    public Long getProcessedBy() {
        return processedBy;
    }

    public void setProcessedBy(Long processedBy) {
        if (processedBy == null || processedBy <= 0) {
            throw new ValidationException("İşlemi yapan kullanıcı", "Geçerli bir kullanıcı kimliği girilmelidir.");
        }
        this.processedBy = processedBy;
    }

    public LocalDate getLoanDate() {
        return loanDate;
    }

    public void setLoanDate(LocalDate loanDate) {
        Objects.requireNonNull(loanDate, "Ödünç verme tarihi boş olamaz.");
        if (this.dueDate != null && this.dueDate.isBefore(loanDate)) {
            throw new ValidationException("Son teslim tarihi", "Son teslim tarihi ödünç tarihinden önce olamaz.");
        }
        this.loanDate = loanDate;
    }

    public LocalDate getDueDate() {
        return dueDate;
    }

    public void setDueDate(LocalDate dueDate) {
        Objects.requireNonNull(dueDate, "Son teslim tarihi boş olamaz.");
        if (this.loanDate != null && dueDate.isBefore(this.loanDate)) {
            throw new ValidationException("Son teslim tarihi", "Son teslim tarihi ödünç tarihinden önce olamaz.");
        }
        this.dueDate = dueDate;
    }

    public LocalDate getReturnDate() {
        return returnDate;
    }

    public void setReturnDate(LocalDate returnDate) {
        if (returnDate != null && this.loanDate != null && returnDate.isBefore(this.loanDate)) {
            throw new ValidationException("İade tarihi", "İade tarihi ödünç tarihinden önce olamaz.");
        }
        this.returnDate = returnDate;
    }

    public int getRenewCount() {
        return renewCount;
    }

    public void setRenewCount(int renewCount) {
        if (renewCount < 0 || renewCount > MAX_RENEW_COUNT) {
            throw new ValidationException("Uzatma sayısı",
                    "Uzatma sayısı 0 ile " + MAX_RENEW_COUNT + " arasında olmalıdır: " + renewCount);
        }
        this.renewCount = renewCount;
    }

    public LoanStatus getStatus() {
        return status;
    }

    public void setStatus(LoanStatus status) {
        this.status = Objects.requireNonNull(status, "Ödünç durumu boş olamaz.");
    }

    public void markReturned(LocalDate returnDate) {
        Objects.requireNonNull(returnDate, "İade tarihi boş olamaz.");
        if (this.status == LoanStatus.RETURNED || this.returnDate != null) {
            throw new BusinessRuleException("Bu ödünç kaydı zaten iade edilmiş.");
        }
        if (this.loanDate != null && returnDate.isBefore(this.loanDate)) {
            throw new ValidationException("İade tarihi", "İade tarihi ödünç tarihinden önce olamaz.");
        }
        this.returnDate = returnDate;
        this.status = LoanStatus.RETURNED;
    }

    @Override
    public String toString() {
        return "Loan{id=" + getId() + ", memberId=" + memberId + ", copyId=" + copyId
                + ", status=" + status + ", dueDate=" + dueDate + "}";
    }
}