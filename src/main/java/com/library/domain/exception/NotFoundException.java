package com.library.domain.exception;

/**
 * İstenen kayıt bulunamadığında fırlatılır.
 *
 * <p>Örnekler: silinmiş bir kitabın kimliğiyle ödünç verme denemesi, var olmayan üye numarası.
 * Genellikle servis katmanında, repository'nin döndürdüğü boş {@code Optional} için kullanılır:</p>
 * <pre>{@code
 * Book book = bookRepository.findById(id)
 *         .orElseThrow(() -> new NotFoundException("Kitap", id));
 * }</pre>
 *
 * <p>Repository katmanı kayıt yoksa istisna fırlatmaz; {@code Optional.empty()} döndürür. "Yok"
 * durumunun hata olup olmadığına karar vermek, işi bilen servis katmanının sorumluluğudur.</p>
 */
public class NotFoundException extends AppException {

    private static final long serialVersionUID = 1L;

    private final String entityName;
    private final String identifier;

    /**
     * @param entityName bulunamayan varlığın kullanıcıya gösterilen adı (ör. "Kitap", "Üye")
     * @param identifier aranan kimlik veya anahtar (ör. id, üye numarası, ISBN); metne çevrilerek
     *                   saklanır
     */
    public NotFoundException(String entityName, Object identifier) {
        super(entityName + " bulunamadı: " + identifier);
        this.entityName = entityName;
        this.identifier = String.valueOf(identifier);
    }

    /**
     * @return bulunamayan varlığın adı
     */
    public String getEntityName() {
        return entityName;
    }

    /**
     * @return aranan kimlik veya anahtar (metin olarak)
     */
    public String getIdentifier() {
        return identifier;
    }
}
