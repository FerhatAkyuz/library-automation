package com.library.domain.enums;

/**
 * Bir gecikme cezasının ({@code Fine}) ödeme durumu.
 *
 * <p>Sabit adları PostgreSQL'deki {@code fine_status_enum} tipiyle birebir aynıdır.</p>
 *
 * <p>Ödenmemiş ceza ({@link #UNPAID}), üyenin yeni ödünç almasını engelleyen borç sayılır;
 * eşik tutarı {@code fine.block-threshold} ayarından okunur.</p>
 */
public enum FineStatus {

    /** Henüz ödenmedi; üyenin borcu olarak sayılır. */
    UNPAID("Ödenmedi"),

    /** Tamamı ödendi. */
    PAID("Ödendi"),

    /** Yetkili personel tarafından silindi (affedildi); borç sayılmaz. */
    WAIVED("Affedildi");

    private final String displayName;

    FineStatus(String displayName) {
        this.displayName = displayName;
    }

    /**
     * @return arayüzde gösterilecek Türkçe ad
     */
    public String getDisplayName() {
        return displayName;
    }

    /**
     * Cezanın kapanmış olup olmadığını bildirir.
     *
     * @return {@link #PAID} veya {@link #WAIVED} ise {@code true}
     */
    public boolean isSettled() {
        return this == PAID || this == WAIVED;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
