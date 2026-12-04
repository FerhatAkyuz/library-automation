package com.library.ui;

/**
 * Ödünç listesinde seçilebilen görünümler.
 */
enum LoanFilter {

    /** İade edilmemiş tüm ödünçler (süresi geçmiş olanlar dahil). */
    ACTIVE("Ödünçte"),

    /** Son teslim tarihi geçmiş ve henüz iade edilmemiş ödünçler. */
    OVERDUE("Gecikmiş"),

    /** İade edilmiş ödünçler. */
    RETURNED("İade edilenler");

    private final String displayName;

    LoanFilter(String displayName) {
        this.displayName = displayName;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
