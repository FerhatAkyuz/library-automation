package com.library.domain.enums;

/**
 * Bir kitap nüshasının ({@code BookCopy}) fiziksel / dolaşım durumu.
 *
 * <p>Sabit adları PostgreSQL'deki {@code copy_status_enum} tipiyle birebir aynıdır.</p>
 *
 * <p>Tipik yaşam döngüsü: {@code AVAILABLE -> LOANED -> AVAILABLE}. Rezervasyon varsa iade
 * sonrası nüsha {@code RESERVED} olur. Kaybolan veya hasar gören nüshalar ödünç verilemez.</p>
 */
public enum CopyStatus {

    /** Rafta, ödünç verilmeye hazır. */
    AVAILABLE("Müsait"),

    /** Bir üyede ödünç olarak bulunuyor. */
    LOANED("Ödünçte"),

    /** İade edildi ve sıradaki üye için ayrıldı. */
    RESERVED("Rezerve"),

    /** Kayıp. */
    LOST("Kayıp"),

    /** Hasarlı; kullanıma uygun değil. */
    DAMAGED("Hasarlı");

    private final String displayName;

    CopyStatus(String displayName) {
        this.displayName = displayName;
    }

    /**
     * @return arayüzde gösterilecek Türkçe ad
     */
    public String getDisplayName() {
        return displayName;
    }

    /**
     * Nüshanın genel ödünç verme işlemi için uygun olup olmadığını bildirir.
     * Rezerve nüsha yalnızca rezervasyon sahibine verilebildiği için burada uygun sayılmaz.
     *
     * @return yalnızca {@link #AVAILABLE} için {@code true}
     */
    public boolean isLoanable() {
        return this == AVAILABLE;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
