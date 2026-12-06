package com.library.ui;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * Komut paletinin arama mantığı: yazılan metne göre öğeleri süzer ve alaka sırasına dizer
 * (başlık o metinle başlıyorsa önce, bir sözcük o metinle başlıyorsa sonra, içinde geçiyorsa en son).
 * Saf mantıktır; JavaFX'e bağlı değildir.
 */
final class CommandPaletteModel {

    /**
     * Palette gösterilen bir öğe.
     *
     * @param id       öğeyi tanıyan kimlik (ör. "nav:catalog", "book:12")
     * @param title    ana metin
     * @param subtitle ikinci satır (boş olabilir)
     */
    record Item(String id, String title, String subtitle) {
    }

    private static final Locale TR = Locale.forLanguageTag("tr");

    private CommandPaletteModel() {
    }

    /**
     * @param items öğeler
     * @param query yazılan metin; boşsa öğeler olduğu gibi (ilk {@code limit} tane) döner
     * @param limit en çok kaç sonuç
     * @return alaka sırasına göre süzülmüş liste
     */
    static List<Item> filter(List<Item> items, String query, int limit) {
        int max = Math.max(0, limit);
        String needle = query == null ? "" : query.toLowerCase(TR).strip();
        if (needle.isEmpty()) {
            return items.stream().limit(max).toList();
        }
        record Scored(Item item, int score, int index) {
        }
        List<Scored> scored = new ArrayList<>();
        for (int i = 0; i < items.size(); i++) {
            Item item = items.get(i);
            int score = score(item.title().toLowerCase(TR), needle);
            if (score < 0 && item.subtitle() != null) {
                int viaSubtitle = score(item.subtitle().toLowerCase(TR), needle);
                score = viaSubtitle < 0 ? -1 : viaSubtitle + 3;
            }
            if (score >= 0) {
                scored.add(new Scored(item, score, i));
            }
        }
        return scored.stream()
                .sorted(Comparator.comparingInt(Scored::score).thenComparingInt(Scored::index))
                .limit(max)
                .map(Scored::item)
                .toList();
    }

    private static int score(String text, String needle) {
        if (text.startsWith(needle)) {
            return 0;
        }
        if (text.contains(" " + needle)) {
            return 1;
        }
        return text.contains(needle) ? 2 : -1;
    }
}
