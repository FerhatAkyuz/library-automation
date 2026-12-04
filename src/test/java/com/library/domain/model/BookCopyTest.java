package com.library.domain.model;

import com.library.domain.enums.CopyStatus;
import com.library.domain.exception.BusinessRuleException;
import com.library.domain.exception.ValidationException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class BookCopyTest {

    private static BookCopy copy() {
        return new BookCopy(1L, "BC-001");
    }

    @Test
    void newCopy_isAvailable() {
        assertThat(copy().getStatus()).isEqualTo(CopyStatus.AVAILABLE);
    }

    @Test
    void validation_requiresBookAndBarcode_andTrimsBarcode() {
        assertThatThrownBy(() -> new BookCopy(null, "X")).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> new BookCopy(1L, "  ")).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> new BookCopy(1L, "x".repeat(31))).isInstanceOf(ValidationException.class);
        assertThat(new BookCopy(1L, "  BC-9 ").getBarcode()).isEqualTo("BC-9");
    }

    @Test
    void shelfLocation_blankBecomesNull() {
        BookCopy copy = copy();
        copy.setShelfLocation("   ");
        assertThat(copy.getShelfLocation()).isNull();
    }

    @Test
    void loanAndReturn_cycle() {
        BookCopy copy = copy();
        copy.markLoaned();
        assertThat(copy.getStatus()).isEqualTo(CopyStatus.LOANED);
        copy.markReturned();
        assertThat(copy.getStatus()).isEqualTo(CopyStatus.AVAILABLE);
    }

    @Test
    void loaningAnAlreadyLoanedCopy_isRejected() {
        BookCopy copy = copy();
        copy.markLoaned();
        assertThatThrownBy(copy::markLoaned).isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void doubleReturn_isRejected() {
        BookCopy copy = copy();
        assertThatThrownBy(copy::markReturned).isInstanceOf(BusinessRuleException.class);
        copy.markLoaned();
        copy.markReturned();
        assertThatThrownBy(copy::markReturned).isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void lostAndDamagedCopies_cannotBeLoaned() {
        BookCopy lost = copy();
        lost.markLost();
        assertThatThrownBy(lost::markLoaned).isInstanceOf(BusinessRuleException.class);
        BookCopy damaged = copy();
        damaged.markDamaged();
        assertThatThrownBy(damaged::markLoaned).isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void reservedFlow_loanedToReservedToLoaned() {
        BookCopy copy = copy();
        copy.markLoaned();
        copy.markReserved();
        assertThat(copy.getStatus()).isEqualTo(CopyStatus.RESERVED);
        copy.markLoaned();
        assertThat(copy.getStatus()).isEqualTo(CopyStatus.LOANED);
    }

    @Test
    void reserving_requiresLoanedCopy() {
        assertThatThrownBy(() -> copy().markReserved()).isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void damaging_aLoanedCopy_isRejected_butRecoveryWorks() {
        BookCopy copy = copy();
        copy.markLoaned();
        assertThatThrownBy(copy::markDamaged).isInstanceOf(BusinessRuleException.class);
        copy.markReturned();
        copy.markDamaged();
        copy.markRecovered();
        assertThat(copy.getStatus()).isEqualTo(CopyStatus.AVAILABLE);
        assertThatThrownBy(copy::markRecovered).isInstanceOf(BusinessRuleException.class);
    }
}
