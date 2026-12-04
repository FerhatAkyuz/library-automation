package com.library;

import com.library.config.AppContext;
import com.library.config.AppProperties;
import com.library.ui.Navigator;
import com.library.ui.UiErrors;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.control.Alert;
import javafx.stage.Stage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * JavaFX uygulamasının giriş noktası.
 *
 * <p>{@link #init()} JavaFX arayüz thread'inde <b>değil</b> çalışır; bağlantı havuzu ve migrasyon gibi
 * yavaş işler burada yapılır, böylece pencere donmaz. Başlatma hatası burada saklanır ve
 * {@link #start(Stage)} içinde kullanıcıya gösterilir.</p>
 */
public class App extends Application {

    private static final Logger LOG = LoggerFactory.getLogger(App.class);

    private AppContext context;
    private RuntimeException startupFailure;

    @Override
    public void init() {
        try {
            context = AppContext.create(AppProperties.load());
        } catch (RuntimeException failure) {
            LOG.error("Uygulama başlatılamadı", failure);
            startupFailure = failure;
        }
    }

    @Override
    public void start(Stage stage) {
        if (startupFailure != null) {
            Alert alert = new Alert(Alert.AlertType.ERROR, UiErrors.startupMessage(startupFailure));
            alert.setTitle("Uygulama başlatılamadı");
            alert.setHeaderText("Kütüphane Otomasyonu açılamadı");
            alert.showAndWait();
            Platform.exit();
            return;
        }
        new Navigator(stage, context).showLogin();
    }

    @Override
    public void stop() {
        if (context != null) {
            context.close();
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}
