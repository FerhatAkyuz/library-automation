package com.library.ui;

/**
 * Kitap kartlarının kapak renklerini kategoriye göre seçer. Aynı kategori her zaman aynı renk çiftini
 * alır; böylece katalog bakışta gruplanır. Saf mantıktır (JavaFX'e bağlı değil).
 */
final class CoverPalette {

    private static final String[][] PAIRS = {
        {"#4f46e5", "#7c3aed"}, {"#0ea5e9", "#2563eb"}, {"#10b981", "#047857"}, {"#f59e0b", "#d97706"},
        {"#ef4444", "#be123c"}, {"#8b5cf6", "#6d28d9"}, {"#14b8a6", "#0f766e"}, {"#ec4899", "#be185d"},
    };

    private CoverPalette() {
    }

    /**
     * @param key kategori adı (boş veya {@code null} olabilir)
     * @return iki renkli gradyan çifti ({@code {baş, son}})
     */
    static String[] colorsFor(String key) {
        String normalized = key == null ? "" : key.strip();
        return PAIRS[Math.floorMod(normalized.hashCode(), PAIRS.length)].clone();
    }
}
