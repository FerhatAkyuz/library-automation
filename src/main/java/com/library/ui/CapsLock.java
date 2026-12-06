package com.library.ui;

import java.awt.Toolkit;
import java.awt.event.KeyEvent;

/**
 * Caps Lock durumunu okur. JavaFX bu bilgiyi vermediği için AWT'nin tuş kilidi sorgusu kullanılır.
 * Bazı platformlarda desteklenmez; bu durumda uyarı gösterilmez (güvenli varsayım: "kapalı").
 */
final class CapsLock {

    private CapsLock() {
    }

    /**
     * Önce JavaFX'in kendi tuş kilidi sorgusu ({@code Platform.isKeyLocked}, JavaFX 20+) denenir;
     * bu sorgu pencerenin gerçek giriş durumunu okur. Desteklenmiyorsa AWT'ye başvurulur.
     *
     * @return Caps Lock açıksa {@code true}; durum okunamıyorsa {@code false}
     */
    static boolean isOn() {
        Boolean viaFx = viaJavaFx();
        if (viaFx != null) {
            return viaFx;
        }
        try {
            return Toolkit.getDefaultToolkit().getLockingKeyState(KeyEvent.VK_CAPS_LOCK);
        } catch (RuntimeException | LinkageError | java.awt.AWTError unsupported) {
            return false;
        }
    }

    /** @return JavaFX'in yanıtı; API yoksa veya durum bilinmiyorsa {@code null} */
    private static Boolean viaJavaFx() {
        try {
            Object result = javafx.application.Platform.class
                    .getMethod("isKeyLocked", javafx.scene.input.KeyCode.class)
                    .invoke(null, javafx.scene.input.KeyCode.CAPS);
            if (result instanceof java.util.Optional<?> optional && optional.isPresent()
                    && optional.get() instanceof Boolean locked) {
                return locked;
            }
            return null;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError unsupported) {
            return null;
        }
    }
}
