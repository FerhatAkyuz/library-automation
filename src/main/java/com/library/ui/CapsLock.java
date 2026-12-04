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
     * @return Caps Lock açıksa {@code true}; durum okunamıyorsa {@code false}
     */
    static boolean isOn() {
        try {
            return Toolkit.getDefaultToolkit().getLockingKeyState(KeyEvent.VK_CAPS_LOCK);
        } catch (RuntimeException | LinkageError | java.awt.AWTError unsupported) {
            return false;
        }
    }
}
