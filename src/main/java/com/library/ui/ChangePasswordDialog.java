package com.library.ui;

import com.library.config.AppContext;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;

/**
 * Oturum açmış kullanıcının kendi şifresini değiştirdiği pencere. Hata (ör. mevcut şifre yanlış,
 * yeni şifre politikaya uymuyor) pencere açıkken gösterilir.
 */
final class ChangePasswordDialog {

    private ChangePasswordDialog() {
    }

    /** @return şifre değiştirildiyse {@code true} */
    static boolean show(AppContext context) {
        boolean[] changed = {false};
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Şifremi değiştir");
        dialog.setHeaderText(null);
        ButtonType saveType = new ButtonType("Kaydet", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveType, ButtonType.CANCEL);
        dialog.getDialogPane().getStylesheets().add(
                ChangePasswordDialog.class.getResource("/css/app.css").toExternalForm());

        PasswordInput current = new PasswordInput();
        PasswordInput next = new PasswordInput();
        PasswordInput repeat = new PasswordInput();
        Label error = new Label();
        error.getStyleClass().add("error");
        error.setWrapText(true);
        error.setVisible(false);
        error.setManaged(false);

        Label hint = new Label("En az 8 karakter; en az bir harf ve bir rakam içermeli.");
        hint.getStyleClass().add("muted");
        hint.setWrapText(true);

        VBox box = new VBox(6,
                field("MEVCUT ŞİFRE"), current,
                field("YENİ ŞİFRE"), next,
                field("YENİ ŞİFRE (TEKRAR)"), repeat,
                hint, error);
        box.setPadding(new Insets(16));
        box.setPrefWidth(380);
        dialog.getDialogPane().setContent(box);

        Button saveButton = (Button) dialog.getDialogPane().lookupButton(saveType);
        saveButton.addEventFilter(javafx.event.ActionEvent.ACTION, event -> {
            event.consume();
            if (!next.getText().equals(repeat.getText())) {
                showError(error, "Yeni şifreler birbiriyle aynı değil.");
                return;
            }
            try {
                context.userService().changeOwnPassword(current.getText(), next.getText());
            } catch (RuntimeException e) {
                showError(error, UiErrors.messageFor(e));
                return;
            }
            dialog.setResult(saveType);
            dialog.close();
            changed[0] = true;
        });
        dialog.showAndWait();
        return changed[0];
    }

    private static Label field(String text) {
        Label label = new Label(text);
        label.getStyleClass().add("field-label");
        return label;
    }

    private static void showError(Label label, String message) {
        label.setText(message);
        label.setVisible(true);
        label.setManaged(true);
    }
}
