package com.library.repository;

import java.util.function.Supplier;

/**
 * Birden çok repository işlemini tek bir veritabanı transaction'ında çalıştırma sözleşmesi.
 *
 * <p>Servis katmanı yalnızca bu arayüzü bilir; {@code java.sql} veya JDBC ayrıntıları servise
 * sızmaz (Bağımlılığın Tersine Çevrilmesi). Örnek kullanım:</p>
 * <pre>{@code
 * transactionManager.runInTransaction(() -> {
 *     loanRepository.save(loan);
 *     copyRepository.save(copy);   // biri hata verirse ikisi de geri alınır
 * });
 * }</pre>
 *
 * <p><b>Kurallar:</b></p>
 * <ul>
 *   <li>İş başarıyla biterse transaction commit edilir.</li>
 *   <li>İş {@link RuntimeException} veya {@link Error} fırlatırsa transaction geri alınır ve istisna
 *       olduğu gibi yukarı iletilir.</li>
 *   <li><b>İç içe çağrı mevcut transaction'a katılır</b>; ayrı bir transaction başlatılmaz. Dıştaki
 *       başarısız olursa içteki iş de geri alınır.</li>
 *   <li>Transaction içinde veritabanı hatasını yakalayıp yutmayın; PostgreSQL transaction'ı bu
 *       durumda "aborted" kalır. Hata yukarı bırakılmalıdır.</li>
 * </ul>
 */
public interface TransactionManager {

    /**
     * İşi bir transaction içinde çalıştırır ve sonucunu döndürür.
     *
     * @param work çalıştırılacak iş
     * @param <T>  sonuç türü
     * @return işin sonucu
     */
    <T> T inTransaction(Supplier<T> work);

    /**
     * Sonuç döndürmeyen işi bir transaction içinde çalıştırır.
     *
     * @param work çalıştırılacak iş
     */
    default void runInTransaction(Runnable work) {
        inTransaction(() -> {
            work.run();
            return null;
        });
    }
}
