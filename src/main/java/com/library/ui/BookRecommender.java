package com.library.ui;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;

/**
 * Kategori anahtar sözcüklerine göre rastgele kitap seçer. Saf mantıktır; test edilebilir.
 */
final class BookRecommender {

    /** Önerilebilecek bir kitap. */
    record Candidate(String title, String authors, List<String> categories) {
    }

    private static final Locale TR = Locale.forLanguageTag("tr");

    private BookRecommender() {
    }

    /**
     * @param candidates tüm kitaplar
     * @param keywords   kategori adında geçmesi gereken sözcüklerden herhangi biri; boşsa hepsi uyar
     * @param count      en çok kaç kitap
     * @param random     rastgelelik kaynağı (testte sabit tohumlu)
     * @return uyan kitaplardan rastgele seçilmiş liste
     */
    static List<Candidate> pick(List<Candidate> candidates, List<String> keywords, int count, Random random) {
        List<Candidate> matching = new ArrayList<>();
        for (Candidate candidate : candidates) {
            if (matches(candidate, keywords)) {
                matching.add(candidate);
            }
        }
        java.util.Collections.shuffle(matching, random);
        return List.copyOf(matching.subList(0, Math.max(0, Math.min(count, matching.size()))));
    }

    private static boolean matches(Candidate candidate, List<String> keywords) {
        if (keywords.isEmpty()) {
            return true;
        }
        for (String category : candidate.categories()) {
            String lower = category.toLowerCase(TR);
            for (String keyword : keywords) {
                if (lower.contains(keyword.toLowerCase(TR))) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Başlık veya yazarda metni içeren kitapları bulur; başlığı metinle başlayanlar öne gelir.
     *
     * @param candidates tüm kitaplar
     * @param term       aranan metin (büyük/küçük harf ve Türkçe i/İ ayrımı gözetilmez)
     * @param limit      en çok kaç sonuç
     * @return eşleşen kitaplar; metin boşsa boş liste
     */
    static List<Candidate> search(List<Candidate> candidates, String term, int limit) {
        String needle = term == null ? "" : term.toLowerCase(TR).strip();
        if (needle.isEmpty()) {
            return List.of();
        }
        return candidates.stream()
                .filter(c -> c.title().toLowerCase(TR).contains(needle)
                        || c.authors().toLowerCase(TR).contains(needle))
                .sorted(java.util.Comparator
                        .comparing((Candidate c) -> !c.title().toLowerCase(TR).startsWith(needle))
                        .thenComparing(Candidate::title))
                .limit(Math.max(0, limit))
                .toList();
    }
}
