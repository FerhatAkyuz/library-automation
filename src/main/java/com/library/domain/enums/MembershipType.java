package com.library.domain.enums;

/**
 * Kütüphane üyesinin ({@code Member}) üyelik türü.
 *
 * <p>Sabit adları PostgreSQL'deki {@code membership_enum} tipiyle birebir aynıdır.</p>
 *
 * <p><b>Tasarım kararı:</b> Ödünç süresi ve ödünç limiti gibi sayısal kurallar bu enum'un
 * içine yazılmaz. Bu kurallar {@code application.properties} içinde tanımlanır ve Faz 5'te
 * {@code LoanPolicy} sınıfları tarafından uygulanır. Böylece enum yalnızca "üyenin türünü"
 * ifade eder (Tek Sorumluluk), kuralların değişmesi enum'u etkilemez.</p>
 */
public enum MembershipType {

    /** Öğrenci üye. */
    STUDENT("Öğrenci"),

    /** Öğretmen üye. */
    TEACHER("Öğretmen"),

    /** Standart (genel) üye. */
    STANDARD("Standart");

    private final String displayName;

    MembershipType(String displayName) {
        this.displayName = displayName;
    }

    /**
     * @return arayüzde gösterilecek Türkçe ad
     */
    public String getDisplayName() {
        return displayName;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
