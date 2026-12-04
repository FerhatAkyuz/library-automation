package com.library.ui;

import com.library.config.AppContext;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URL;
import java.util.Objects;

/**
 * Ekranlar arası geçişi yönetir. Tek {@link Stage} üzerinde sahneyi değiştirir.
 *
 * <p>Controller'lar {@code (AppContext, Navigator)} yapıcısıyla oluşturulur; böylece controller'a
 * gereken her şey dışarıdan verilir ve global/statik duruma ihtiyaç kalmaz.</p>
 */
public final class Navigator {

    private static final String STYLESHEET = "/css/app.css";

    private final Stage stage;
    private final AppContext context;
    private boolean mainShown;
    private Runnable catalogOpener = () -> { };

    public Navigator(Stage stage, AppContext context) {
        this.stage = Objects.requireNonNull(stage, "stage");
        this.context = Objects.requireNonNull(context, "context");
    }

    /** Giriş ekranını gösterir. */
    public void showLogin() {
        saveWindowSizeIfMain();
        show("/fxml/login.fxml", "Kütüphane Otomasyonu - Giriş", 1120, 600, false);
    }

    /** Ana pencereyi gösterir (oturum açıldıktan sonra). */
    public void showMain() {
        show("/fxml/main.fxml", "Kütüphane Otomasyonu", UiPreferences.windowWidth(),
                UiPreferences.windowHeight(), true);
        mainShown = true;
        stage.setOnCloseRequest(event -> saveWindowSizeIfMain());
    }

    /** Ana pencere, "Kataloğu keşfet" gibi kısayolların katalog ekranını açabilmesi için kendini kaydeder. */
    void setCatalogOpener(Runnable opener) {
        this.catalogOpener = Objects.requireNonNull(opener, "opener");
    }

    /** Katalog ekranını açar (ana pencere açıksa). */
    void openCatalog() {
        catalogOpener.run();
    }

    /** Koyu/açık tema tercihini verilen kök düğüme uygular. */
    public void applyTheme(Parent root) {
        if (UiPreferences.isDark()) {
            if (!root.getStyleClass().contains("dark")) {
                root.getStyleClass().add("dark");
            }
        } else {
            root.getStyleClass().remove("dark");
        }
    }

    private void saveWindowSizeIfMain() {
        if (mainShown && !stage.isMaximized() && !stage.isIconified()) {
            UiPreferences.saveWindowSize(stage.getWidth(), stage.getHeight());
        }
        mainShown = false;
    }

    /**
     * Bir ekranı sahneye koymadan yükler; ana pencere içeriği değiştirirken kullanır.
     * Her çağrıda yeni bir örnek oluşur, böylece ekran her açılışta güncel veriyi okur.
     *
     * @param fxmlPath sınıf yolu altındaki FXML dosyası
     * @return yüklenen kök düğüm
     */
    public Parent loadView(String fxmlPath) {
        return load(fxmlPath);
    }

    private Parent load(String fxmlPath) {
        URL location = Objects.requireNonNull(getClass().getResource(fxmlPath), "Ekran dosyası bulunamadı: " + fxmlPath);
        FXMLLoader loader = new FXMLLoader(location);
        loader.setControllerFactory(this::createController);
        try {
            return loader.load();
        } catch (IOException e) {
            throw new UncheckedIOException("Ekran yüklenemedi: " + fxmlPath, e);
        }
    }

    private void show(String fxmlPath, String title, double width, double height, boolean resizable) {
        Parent root = load(fxmlPath);
        applyTheme(root);
        Scene scene = new Scene(root, width, height);
        scene.getStylesheets().add(Objects.requireNonNull(getClass().getResource(STYLESHEET)).toExternalForm());
        stage.setScene(scene);
        stage.setTitle(title);
        stage.setResizable(resizable);
        if (resizable) {
            stage.setMinWidth(1000);
            stage.setMinHeight(650);
        }
        stage.centerOnScreen();
        stage.show();
    }

    private Object createController(Class<?> type) {
        try {
            return type.getConstructor(AppContext.class, Navigator.class).newInstance(context, this);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(
                    type.getSimpleName() + " için (AppContext, Navigator) yapıcısı oluşturulamadı.", e);
        }
    }
}
