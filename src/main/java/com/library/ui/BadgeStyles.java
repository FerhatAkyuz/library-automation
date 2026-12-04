package com.library.ui;

/**
 * Durum metnini rozet stil sınıfına eşler. JavaFX'e bağlı değildir; bu yüzden doğrudan test edilebilir.
 */
final class BadgeStyles {

    private BadgeStyles() {
    }

    /**
     * @param text tablodaki durum metni
     * @return CSS sınıfı (örn. {@code badge-success})
     */
    static String styleFor(String text) {
        if (text == null) {
            return "badge-neutral";
        }
        if (text.startsWith("Gecikmiş")) {
            return "badge-danger";
        }
        return switch (text) {
            case "Aktif" -> "badge-success";
            case "Ödünçte", "Hasarlı" -> "badge-warning";
            case "Müsait" -> "badge-success";
            case "Rezerve" -> "badge-info";
            case "Kayıp" -> "badge-danger";
            case "İade edildi" -> "badge-info";
            default -> "badge-neutral";
        };
    }
}
