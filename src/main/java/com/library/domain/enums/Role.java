package com.library.domain.enums;

/**
 * Sisteme giriş yapan kullanıcının ({@code User}) yetki rolü.
 *
 * <p>Sabit adları, PostgreSQL'deki {@code role_enum} tipinin değerleriyle birebir aynıdır;
 * veritabanına {@link #name()}, veritabanından {@link #valueOf(String)} ile dönüştürülür.</p>
 *
 * <p>Rol bazlı izin kuralları (hangi rol hangi ekranı görür) bu enum'a yazılmaz; yetkilendirme
 * ileride ayrı bir sınıfta toplanır. Böylece yeni bir izin eklemek bu enum'u değiştirmeyi
 * gerektirmez (Açık/Kapalı prensibi).</p>
 */
public enum Role {

    /** Sistem yöneticisi: personel, rol ve ayar yönetimi dahil tüm yetkiler. */
    ADMIN("Yönetici"),

    /** Kütüphaneci: kitap, üye, ödünç, iade ve ceza işlemleri. */
    LIBRARIAN("Kütüphaneci"),

    /** Üye: katalog arama ve kendi hareketlerini görüntüleme. */
    MEMBER("Üye");

    private final String displayName;

    Role(String displayName) {
        this.displayName = displayName;
    }

    /**
     * @return arayüzde gösterilecek Türkçe ad
     */
    public String getDisplayName() {
        return displayName;
    }

    /**
     * Rolün kütüphane personeline ait olup olmadığını bildirir.
     *
     * @return {@link #ADMIN} veya {@link #LIBRARIAN} ise {@code true}
     */
    public boolean isStaff() {
        return this == ADMIN || this == LIBRARIAN;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
