package com.library.ui;

import java.util.prefs.Preferences;

/**
 * Kullanıcının arayüz tercihleri (koyu tema, pencere boyutu). İşletim sisteminin kullanıcı
 * tercihleri deposuna yazılır (Windows'ta kayıt defteri); erişilemezse varsayılanlar kullanılır.
 */
final class UiPreferences {

    static final double MIN_WIDTH = 1000;
    static final double MIN_HEIGHT = 650;
    static final double DEFAULT_WIDTH = 1280;
    static final double DEFAULT_HEIGHT = 780;

    private static final String DARK = "darkTheme";
    private static final String WIDTH = "windowWidth";
    private static final String HEIGHT = "windowHeight";

    private static final Preferences STORE = Preferences.userNodeForPackage(UiPreferences.class);

    private UiPreferences() {
    }

    static boolean isDark() {
        try {
            return STORE.getBoolean(DARK, false);
        } catch (RuntimeException unavailable) {
            return false;
        }
    }

    static void setDark(boolean dark) {
        try {
            STORE.putBoolean(DARK, dark);
        } catch (RuntimeException ignored) {
            // Tercih kaydedilemese de uygulama çalışmaya devam eder.
        }
    }

    static double windowWidth() {
        return read(WIDTH, DEFAULT_WIDTH, MIN_WIDTH);
    }

    static double windowHeight() {
        return read(HEIGHT, DEFAULT_HEIGHT, MIN_HEIGHT);
    }

    static void saveWindowSize(double width, double height) {
        try {
            STORE.putDouble(WIDTH, clamp(width, MIN_WIDTH));
            STORE.putDouble(HEIGHT, clamp(height, MIN_HEIGHT));
        } catch (RuntimeException ignored) {
            // Önemsiz: bir sonraki açılışta varsayılan boyut kullanılır.
        }
    }

    private static double read(String key, double fallback, double min) {
        try {
            return clamp(STORE.getDouble(key, fallback), min);
        } catch (RuntimeException unavailable) {
            return fallback;
        }
    }

    /**
     * @param value ham değer
     * @param min   alt sınır
     * @return {@code min}'den küçük, sayı olmayan veya sonsuz değerler için {@code min}; aksi halde değerin kendisi
     */
    static double clamp(double value, double min) {
        if (Double.isNaN(value) || Double.isInfinite(value) || value < min) {
            return min;
        }
        return value;
    }
}
