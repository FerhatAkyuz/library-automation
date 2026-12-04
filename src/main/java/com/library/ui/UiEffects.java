package com.library.ui;

import javafx.animation.FadeTransition;
import javafx.scene.Node;
import javafx.util.Duration;

/**
 * Küçük, tekrar kullanılabilir arayüz animasyonları.
 */
final class UiEffects {

    private UiEffects() {
    }

    /**
     * Düğümü saydamlıktan tam görünüre geçirir.
     *
     * @param node     animasyon uygulanacak düğüm
     * @param millis   süre (milisaniye)
     */
    static void fadeIn(Node node, double millis) {
        node.setOpacity(0);
        FadeTransition fade = new FadeTransition(Duration.millis(millis), node);
        fade.setToValue(1);
        fade.play();
    }
}
