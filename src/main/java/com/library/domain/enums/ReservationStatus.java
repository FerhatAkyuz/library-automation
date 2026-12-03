package com.library.domain.enums;

/**
 * Bir rezervasyonun ({@code Reservation}) durumu.
 *
 * <p>Sabit adları PostgreSQL'deki {@code reservation_status_enum} tipiyle birebir aynıdır.</p>
 *
 * <p>Tipik akış: {@code WAITING -> READY -> FULFILLED}. Üye vazgeçerse {@code CANCELLED},
 * hazır olan kitap süresi içinde alınmazsa {@code EXPIRED} olur.</p>
 */
public enum ReservationStatus {

    /** Sırada bekliyor; kitap henüz boşa çıkmadı. */
    WAITING("Bekliyor"),

    /** Kitap üye için ayrıldı; üyenin gelip alması bekleniyor. */
    READY("Hazır"),

    /** Üye kitabı ödünç aldı; rezervasyon tamamlandı. */
    FULFILLED("Tamamlandı"),

    /** Üye veya personel tarafından iptal edildi. */
    CANCELLED("İptal edildi"),

    /** Hazır kitap süresi içinde alınmadığı için sona erdi. */
    EXPIRED("Süresi doldu");

    private final String displayName;

    ReservationStatus(String displayName) {
        this.displayName = displayName;
    }

    /**
     * @return arayüzde gösterilecek Türkçe ad
     */
    public String getDisplayName() {
        return displayName;
    }

    /**
     * Rezervasyonun hâlâ kuyrukta geçerli olup olmadığını bildirir.
     *
     * @return {@link #WAITING} veya {@link #READY} ise {@code true}
     */
    public boolean isActive() {
        return this == WAITING || this == READY;
    }

    /**
     * Rezervasyonun sonuçlanmış olup olmadığını bildirir; sonuçlanmış kayıt artık değişmez.
     *
     * @return {@link #isActive()} değilse {@code true}
     */
    public boolean isFinal() {
        return !isActive();
    }

    @Override
    public String toString() {
        return displayName;
    }
}
