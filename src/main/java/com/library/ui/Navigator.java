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

    public Navigator(Stage stage, AppContext context) {
        this.stage = Objects.requireNonNull(stage, "stage");
        this.context = Objects.requireNonNull(context, "context");
    }

    /** Giriş ekranını gösterir. */
    public void showLogin() {
        show("/fxml/login.fxml", "Kütüphane Otomasyonu - Giriş", 440, 400, false);
    }

    /** Ana pencereyi gösterir (oturum açıldıktan sonra). */
    public void showMain() {
        show("/fxml/main.fxml", "Kütüphane Otomasyonu", 1100, 700, true);
    }

    private void show(String fxmlPath, String title, double width, double height, boolean resizable) {
        URL location = Objects.requireNonNull(getClass().getResource(fxmlPath), "Ekran dosyası bulunamadı: " + fxmlPath);
        FXMLLoader loader = new FXMLLoader(location);
        loader.setControllerFactory(this::createController);
        Parent root;
        try {
            root = loader.load();
        } catch (IOException e) {
            throw new UncheckedIOException("Ekran yüklenemedi: " + fxmlPath, e);
        }
        Scene scene = new Scene(root, width, height);
        scene.getStylesheets().add(Objects.requireNonNull(getClass().getResource(STYLESHEET)).toExternalForm());
        stage.setScene(scene);
        stage.setTitle(title);
        stage.setResizable(resizable);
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
