package com.library.ui;

import javafx.scene.control.TableCell;

import java.util.List;

/**
 * Tablo hücresinde durum metnini renkli bir rozet olarak gösterir (ör. Aktif, Gecikmiş).
 * Metin → renk eşlemesi {@link #styleFor(String)} içinde toplanmıştır; arayüz olmadan test edilebilir.
 *
 * @param <S> satır tipi
 */
final class BadgeCell<S> extends TableCell<S, String> {

    private static final List<String> ALL_STYLES =
            List.of("badge", "badge-success", "badge-danger", "badge-warning", "badge-info", "badge-neutral");

    @Override
    protected void updateItem(String item, boolean empty) {
        super.updateItem(item, empty);
        getStyleClass().removeAll(ALL_STYLES);
        if (empty || item == null) {
            setText(null);
            return;
        }
        setText(item);
        getStyleClass().addAll("badge", BadgeStyles.styleFor(item));
    }
}
