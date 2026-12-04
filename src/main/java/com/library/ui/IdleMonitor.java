package com.library.ui;

import javafx.animation.PauseTransition;
import javafx.event.EventType;
import javafx.scene.Scene;
import javafx.scene.input.InputEvent;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseEvent;
import javafx.scene.input.ScrollEvent;
import javafx.util.Duration;

import java.util.Objects;

/**
 * Belirli süre fare/klavye etkinliği olmazsa verilen işlemi çalıştırır (otomatik oturum kapatma).
 * Her kullanıcı etkinliği sayacı baştan başlatır.
 */
final class IdleMonitor {

    private final PauseTransition timer;
    private final Scene scene;
    private final javafx.event.EventHandler<InputEvent> reset;

    IdleMonitor(Scene scene, Duration timeout, Runnable onIdle) {
        this.scene = Objects.requireNonNull(scene, "scene");
        Objects.requireNonNull(onIdle, "onIdle");
        this.timer = new PauseTransition(timeout);
        this.timer.setOnFinished(event -> onIdle.run());
        this.reset = event -> timer.playFromStart();
        for (EventType<? extends InputEvent> type : java.util.List.of(
                MouseEvent.MOUSE_MOVED, MouseEvent.MOUSE_PRESSED, KeyEvent.KEY_PRESSED, ScrollEvent.SCROLL)) {
            addFilter(type);
        }
        timer.playFromStart();
    }

    @SuppressWarnings("unchecked")
    private void addFilter(EventType<? extends InputEvent> type) {
        scene.addEventFilter((EventType<InputEvent>) type, reset);
    }

    /** Sayacı durdurur ve olay dinleyicilerini kaldırır. */
    @SuppressWarnings("unchecked")
    void stop() {
        timer.stop();
        for (EventType<? extends InputEvent> type : java.util.List.of(
                MouseEvent.MOUSE_MOVED, MouseEvent.MOUSE_PRESSED, KeyEvent.KEY_PRESSED, ScrollEvent.SCROLL)) {
            scene.removeEventFilter((EventType<InputEvent>) type, reset);
        }
    }
}
