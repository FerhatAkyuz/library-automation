package com.library.ui;

import java.text.Collator;
import java.util.Comparator;
import java.util.Locale;

/**
 * Türkçe alfabe sırasına göre karşılaştırma (c &lt; ç, ı &lt; i, s &lt; ş ...). Tablo sütunlarını
 * başlığa tıklayarak sıralarken Ç, Ş, İ gibi harflerin doğru yerde durmasını sağlar.
 */
final class TurkishCollation {

    private static final Collator COLLATOR = createCollator();

    private TurkishCollation() {
    }

    private static Collator createCollator() {
        Collator collator = Collator.getInstance(Locale.forLanguageTag("tr-TR"));
        collator.setStrength(Collator.SECONDARY);
        return collator;
    }

    /** @return büyük/küçük harf farkını yok sayan Türkçe karşılaştırıcı */
    static Comparator<String> comparator() {
        return (a, b) -> {
            synchronized (COLLATOR) {
                return COLLATOR.compare(a == null ? "" : a, b == null ? "" : b);
            }
        };
    }
}
