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
}
