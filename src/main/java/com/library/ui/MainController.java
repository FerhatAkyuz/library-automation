package com.library.ui;

import com.library.config.AppContext;
import com.library.security.AuthenticatedUser;
import javafx.fxml.FXML;
import javafx.scene.control.Label;

import java.util.Objects;

/**
 * Ana pencere. Şimdilik oturum bilgisini ve çıkış düğmesini gösterir; katalog ve diğer ekranlar
 * sonraki adımlarda bu pencereye eklenecek.
 */
public final class MainController {

    private final AppContext context;
    private final Navigator navigator;

    @FXML
    private Label welcomeLabel;

    public MainController(AppContext context, Navigator navigator) {
        this.context = Objects.requireNonNull(context, "context");
        this.navigator = Objects.requireNonNull(navigator, "navigator");
    }

    @FXML
    private void initialize() {
        AuthenticatedUser user = context.sessionContext().requireCurrent();
        welcomeLabel.setText("Hoş geldiniz, " + user.fullName() + " (" + user.role().getDisplayName() + ")");
    }

    @FXML
    private void onLogout() {
        context.authService().logout();
        navigator.showLogin();
    }
}
