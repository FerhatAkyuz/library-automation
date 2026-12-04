package com.library.ui;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * Tarih listesinden son N ayın aylık sayımlarını ve "en çok" listelerini üreten saf yardımcı sınıf.
 * JavaFX'e bağlı olmadığı için doğrudan birim testle sınanır.
 */
final class MonthlyLoanCounts {

    /** Bir ayın sayımı. */
    record Entry(YearMonth month, int count) {
    }

    /** Bir anahtarın (ör. üye adı) tekrar sayısı. */
    record Ranked(String key, int count) {
    }

    private MonthlyLoanCounts() {
    }

    /**
     * @param dates  sayılacak tarihler
     * @param months kaç ay geriye gidileceği (en az 1)
     * @param today  bugün
     * @return eskiden yeniye sıralı, boş aylar dahil liste
     */
    static List<Entry> lastMonths(Collection<LocalDate> dates, int months, LocalDate today) {
        int size = Math.max(1, months);
        YearMonth current = YearMonth.from(today);
        Map<YearMonth, Integer> counts = new LinkedHashMap<>();
        for (int i = size - 1; i >= 0; i--) {
            counts.put(current.minusMonths(i), 0);
        }
        for (LocalDate date : dates) {
            if (date != null) {
                counts.computeIfPresent(YearMonth.from(date), (month, value) -> value + 1);
            }
        }
        List<Entry> result = new ArrayList<>();
        counts.forEach((month, count) -> result.add(new Entry(month, count)));
        return result;
    }

    /** @return en çok tekrar eden ilk {@code limit} anahtar (eşitlikte alfabetik) */
    static <T> List<Ranked> top(Collection<T> items, Function<T, String> keyFunction, int limit) {
        Map<String, Integer> counts = new LinkedHashMap<>();
        for (T item : items) {
            String key = keyFunction.apply(item);
            if (key != null && !key.isBlank()) {
                counts.merge(key, 1, Integer::sum);
            }
        }
        return counts.entrySet().stream()
                .map(entry -> new Ranked(entry.getKey(), entry.getValue()))
                .sorted((a, b) -> b.count() != a.count()
                        ? Integer.compare(b.count(), a.count())
                        : a.key().compareTo(b.key()))
                .limit(Math.max(0, limit))
                .toList();
    }
}
