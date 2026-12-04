package com.library.ui;

import com.library.config.AppContext;
import com.library.security.AuthenticatedUser;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.TextField;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.util.Objects;

/**
 * Giriş ekranı. Şifre doğrulaması (BCrypt) ve veritabanı sorgusu yavaş olabileceğinden arka plan
 * thread'inde çalışır; arayüz thread'i bloklanmaz.
 */
public final class LoginController {

    private final AppContext context;
    private final Navigator navigator;

    @FXML
    private TextField usernameField;
    @FXML
    private PasswordInput passwordField;
    @FXML
    private Button loginButton;
    @FXML
    private Label errorLabel;
    @FXML
    private ProgressIndicator progress;
    @FXML
    private StackPane artPane;
    @FXML
    private VBox formPane;

    public LoginController(AppContext context, Navigator navigator) {
        this.context = Objects.requireNonNull(context, "context");
        this.navigator = Objects.requireNonNull(navigator, "navigator");
    }

    @FXML
    private void initialize() {
        showError(null);
        progress.setVisible(false);
        passwordField.setOnAction(event -> onLogin());
        artPane.getChildren().add(0, LoginIllustration.create());
        UiEffects.fadeIn(formPane, 450);
        UiEffects.fadeIn(artPane, 700);
    }

    @FXML
    private void onLogin() {
        String username = usernameField.getText();
        String password = passwordField.getText();
        setBusy(true);
        showError(null);

        Task<AuthenticatedUser> task = new Task<>() {
            @Override
            protected AuthenticatedUser call() {
                return context.authService().login(username, password);
            }
        };
        task.setOnSucceeded(event -> navigator.showMain());
        task.setOnFailed(event -> {
            passwordField.clear();
            setBusy(false);
            showError(UiErrors.messageFor(task.getException()));
            passwordField.focusField();
        });

        Thread worker = new Thread(task, "login-worker");
        worker.setDaemon(true);
        worker.start();
    }

    private void setBusy(boolean busy) {
        loginButton.setDisable(busy);
        usernameField.setDisable(busy);
        passwordField.setDisable(busy);
        progress.setVisible(busy);
    }

    private void showError(String message) {
        boolean visible = message != null;
        errorLabel.setText(visible ? message : "");
        errorLabel.setVisible(visible);
        errorLabel.setManaged(visible);
    }
}
