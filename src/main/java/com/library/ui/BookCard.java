package com.library.ui;

import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

/**
 * Katalogun kart görünümündeki tek kitap kartı: kategoriye göre renkli kapak, başlık, yazar ve
 * müsaitlik rozeti.
 */
final class BookCard {

    static final double WIDTH = 176;

    private BookCard() {
    }

    static VBox create(BookRow row) {
        String firstCategory = row.categories() == null ? "" : row.categories().split(",")[0];
        String[] colors = CoverPalette.colorsFor(firstCategory);

        Label title = new Label(row.title());
        title.getStyleClass().add("card-cover-title");
        title.setWrapText(true);
        title.setMaxWidth(WIDTH - 28);
        StackPane cover = new StackPane(title);
        cover.setAlignment(Pos.CENTER);
        cover.getStyleClass().add("card-cover");
        cover.setStyle("-fx-background-color: linear-gradient(to bottom right, " + colors[0] + ", " + colors[1] + ");");
        cover.setMinHeight(128);
        cover.setPrefHeight(128);

        Label author = new Label(row.authors().isEmpty() ? "Yazar belirtilmemiş" : row.authors());
        author.getStyleClass().add("card-author");
        author.setWrapText(true);
        author.setMaxWidth(WIDTH - 24);

        Label availability = new Label(row.available() + " / " + row.total() + " müsait");
        availability.getStyleClass().addAll("badge", row.available() > 0 ? "badge-success" : "badge-danger");

        VBox card = new VBox(8, cover, author, availability);
        card.getStyleClass().add("book-card");
        card.setPrefWidth(WIDTH);
        card.setMinWidth(WIDTH);
        card.setMaxWidth(WIDTH);
        return card;
    }
}
