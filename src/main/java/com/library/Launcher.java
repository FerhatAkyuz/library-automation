package com.library;

/**
 * Fat-JAR için giriş noktası. JavaFX, {@code Application} alt sınıfından doğrudan başlatılırsa ve
 * modül yolunda değilse "JavaFX runtime components are missing" hatası verir; bu ince sınıf
 * {@code Application}'ı extend etmediği için sorunu aşar.
 */
public final class Launcher {

    private Launcher() {
    }

    public static void main(String[] args) {
        App.main(args);
    }
}
