package com.library.ui;

import javafx.geometry.Insets;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TextInputDialog;
import javafx.scene.layout.VBox;

import java.util.Optional;

/**
 * Küçük, tekrar eden iletişim kutuları (hata, onay, tek satırlık giriş).
 */
public final class Dialogs {

    private Dialogs() {
    }

    public static void error(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR, message, ButtonType.OK);
        alert.setTitle("Hata");
        alert.setHeaderText(null);
        alert.showAndWait();
    }

    public static void info(String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION, message, ButtonType.OK);
        alert.setTitle("Bilgi");
        alert.setHeaderText(null);
        alert.showAndWait();
    }

    /**
     * @return kullanıcı onayladıysa {@code true}
     */
    public static boolean confirm(String message) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION, message, ButtonType.YES, ButtonType.NO);
        alert.setTitle("Onay");
        alert.setHeaderText(null);
        return alert.showAndWait().filter(button -> button == ButtonType.YES).isPresent();
    }

    /**
     * @return girilen metin (kırpılmış); iptal edildiyse veya boşsa boş
     */
    public static Optional<String> prompt(String title, String label) {
        TextInputDialog dialog = new TextInputDialog();
        dialog.setTitle(title);
        dialog.setHeaderText(null);
        dialog.setContentText(label);
        return dialog.showAndWait().map(String::strip).filter(text -> !text.isEmpty());
    }

    /**
     * Şifre girişi isteyen pencere (yazılan gizlenir, "Göster" ile açılabilir).
     *
     * @return girilen şifre; iptal edildiyse veya boşsa boş
     */
    public static Optional<String> promptPassword(String title, String label) {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle(title);
        dialog.setHeaderText(null);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        dialog.getDialogPane().getStylesheets().add(Dialogs.class.getResource("/css/app.css").toExternalForm());
        PasswordInput input = new PasswordInput();
        Label caption = new Label(label);
        caption.setWrapText(true);
        VBox box = new VBox(8, caption, input);
        box.setPadding(new Insets(16));
        box.setPrefWidth(380);
        dialog.getDialogPane().setContent(box);
        return dialog.showAndWait()
                .filter(button -> button == ButtonType.OK)
                .map(button -> input.getText())
                .filter(text -> !text.isEmpty());
    }
}
