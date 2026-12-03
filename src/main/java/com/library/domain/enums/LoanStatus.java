package com.library.domain.enums;

/**
 * Bir ödünç kaydının ({@code Loan}) durumu.
 *
 * <p>Sabit adları PostgreSQL'deki {@code loan_status_enum} tipiyle birebir aynıdır.</p>
 *
 * <p>Geçişler: {@code ACTIVE -> RETURNED}, {@code ACTIVE -> OVERDUE -> RETURNED} veya
 * {@code ACTIVE/OVERDUE -> LOST}. Geçişlerin kuralları enum'da değil, {@code Loan} ve
 * {@code LoanService} içinde uygulanır.</p>
 */
public enum LoanStatus {

    /** Kitap üyede, teslim tarihi henüz geçmedi. */
    ACTIVE("Aktif"),

    /** Kitap iade edildi; kayıt kapandı. */
    RETURNED("İade edildi"),

    /** Kitap üyede ve teslim tarihi geçti. */
    OVERDUE("Gecikmiş"),

    /** Kitap kayboldu olarak işaretlendi; kayıt kapandı. */
    LOST("Kayıp");

    private final String displayName;

    LoanStatus(String displayName) {
        this.displayName = displayName;
    }

    /**
     * @return arayüzde gösterilecek Türkçe ad
     */
    public String getDisplayName() {
        return displayName;
    }

    /**
     * Kitabın hâlâ üyede olup olmadığını bildirir (iade veya kayıp kapanışı yapılmamış).
     *
     * @return {@link #ACTIVE} veya {@link #OVERDUE} ise {@code true}
     */
    public boolean isOpen() {
        return this == ACTIVE || this == OVERDUE;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
