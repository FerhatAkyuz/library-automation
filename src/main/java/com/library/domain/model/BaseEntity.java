package com.library.domain.model;

import java.time.LocalDateTime;

/**
 * Tüm domain varlıklarının (entity) ortak atasıdır.
 *
 * <p>Her varlığın sahip olduğu üç ortak alanı taşır: veritabanı kimliği ({@code id}),
 * oluşturulma zamanı ({@code createdAt}) ve son güncellenme zamanı ({@code updatedAt}).
 * Bu alanlar bir kez burada tanımlandığı için alt sınıflarda tekrar yazılmaz (DRY).</p>
 *
 * <p><b>Kimlik (identity) kuralları:</b></p>
 * <ul>
 *   <li>Henüz veritabanına kaydedilmemiş bir varlığın {@code id} değeri {@code null}'dır
 *       ({@link #isNew()}).</li>
 *   <li>{@code id} bir kez atandıktan sonra farklı bir değere değiştirilemez.</li>
 *   <li>İki varlık yalnızca aynı sınıftan olup {@code id} değerleri eşitse eşit sayılır.
 *       Kaydedilmemiş (id'si {@code null}) iki nesne yalnızca kendisiyle eşittir.</li>
 * </ul>
 *
 * <p>Bu sınıf JavaFX, JDBC gibi hiçbir altyapı teknolojisine bağımlı değildir; domain katmanı
 * saf Java olarak kalır.</p>
 */
public abstract class BaseEntity {

    private Long id;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    /**
     * Henüz kaydedilmemiş yeni bir varlık oluşturur. {@code id} ve zaman damgaları
     * kayıt sırasında veritabanı tarafından üretilir.
     */
    protected BaseEntity() {
        // Alanlar kayıt sırasında doldurulur.
    }

    /**
     * Veritabanından okunmuş (kalıcı) bir varlığı yeniden oluşturur.
     *
     * @param id        veritabanı kimliği
     * @param createdAt oluşturulma zamanı
     * @param updatedAt son güncellenme zamanı
     */
    protected BaseEntity(Long id, LocalDateTime createdAt, LocalDateTime updatedAt) {
        this.id = id;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    /**
     * @return veritabanı kimliği; varlık henüz kaydedilmediyse {@code null}
     */
    public Long getId() {
        return id;
    }

    /**
     * Veritabanı kimliğini atar. Genellikle repository katmanı, kayıt sonrası üretilen
     * kimliği nesneye yazmak için kullanır.
     *
     * @param id atanacak kimlik
     * @throws IllegalStateException varlığın zaten farklı bir kimliği varsa
     */
    public void setId(Long id) {
        if (this.id != null && !this.id.equals(id)) {
            throw new IllegalStateException(
                    "Kalıcı bir varlığın kimliği değiştirilemez: " + this.id + " -> " + id);
        }
        this.id = id;
    }

    /**
     * @return oluşturulma zamanı; varlık henüz kaydedilmediyse {@code null}
     */
    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    /**
     * @param createdAt oluşturulma zamanı
     */
    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    /**
     * @return son güncellenme zamanı; varlık henüz kaydedilmediyse {@code null}
     */
    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    /**
     * @param updatedAt son güncellenme zamanı
     */
    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    /**
     * Varlığın henüz veritabanına kaydedilip kaydedilmediğini bildirir.
     * Repository katmanı bu bilgiyle INSERT / UPDATE kararını verir.
     *
     * @return {@code id} atanmamışsa {@code true}
     */
    public boolean isNew() {
        return id == null;
    }

    /**
     * Eşitlik kimliğe dayanır: aynı sınıf ve boş olmayan, eşit {@code id}.
     */
    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (other == null || getClass() != other.getClass()) {
            return false;
        }
        BaseEntity that = (BaseEntity) other;
        return id != null && id.equals(that.id);
    }

    /**
     * {@code id} sonradan atanabildiği için hash değeri sınıfa göre sabittir; böylece nesne
     * kaydedilirken HashSet/HashMap içindeki konumu bozulmaz.
     */
    @Override
    public int hashCode() {
        return getClass().hashCode();
    }

    @Override
    public String toString() {
        return getClass().getSimpleName() + "{id=" + id + '}';
    }
}
