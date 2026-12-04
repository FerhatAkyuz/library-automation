package com.library.ui;

import javafx.animation.PauseTransition;
import javafx.animation.SequentialTransition;
import javafx.animation.FadeTransition;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.util.Duration;

/**
 * Ekranın altında kısa süre görünüp kaybolan bildirim. Pencereyi kilitlemez; küçük başarı
 * mesajları için modal iletişim kutusundan daha rahattır. Ana pencere dışında (kök düğüm
 * {@link StackPane} değilse) normal bilgi penceresine döner.
 */
final class Toast {

    private Toast() {
    }

    static void show(Scene scene, String message) {
        if (scene == null || !(scene.getRoot() instanceof StackPane root)) {
            Dialogs.info(message);
            return;
        }
        Label label = new Label(message);
        label.getStyleClass().add("toast");
        label.setMouseTransparent(true);
        StackPane.setAlignment(label, Pos.BOTTOM_CENTER);
        StackPane.setMargin(label, new Insets(0, 0, 36, 0));
        label.setOpacity(0);
        root.getChildren().add(label);

        FadeTransition in = new FadeTransition(Duration.millis(180), label);
        in.setToValue(1);
        PauseTransition stay = new PauseTransition(Duration.seconds(2.6));
        FadeTransition out = new FadeTransition(Duration.millis(400), label);
        out.setToValue(0);
        SequentialTransition sequence = new SequentialTransition(in, stay, out);
        sequence.setOnFinished(event -> root.getChildren().remove(label));
        sequence.play();
    }
}
