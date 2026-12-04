package com.library.ui;

import com.library.domain.enums.Role;
import javafx.event.ActionEvent;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;

import java.util.function.Consumer;

/**
 * Yeni kullanıcı formu. Kayıt form açıkken denenir; hata formun altında gösterilir.
 */
final class UserFormDialog {

    /** Formdan alınan ham değerler; doğrulama serviste yapılır. */
    record Input(String username, String password, String fullName, Role role) {
    }

    private UserFormDialog() {
    }

    static void show(Consumer<Input> saver) {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Yeni kullanıcı");
        dialog.setHeaderText(null);
        ButtonType saveType = new ButtonType("Kaydet", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveType, ButtonType.CANCEL);
        dialog.getDialogPane().getStylesheets().add(
                UserFormDialog.class.getResource("/css/app.css").toExternalForm());

        TextField username = new TextField();
        TextField fullName = new TextField();
        PasswordField password = new PasswordField();
        ComboBox<Role> role = new ComboBox<>();
        role.getItems().addAll(Role.values());
        role.setValue(Role.MEMBER);
        role.setMaxWidth(Double.MAX_VALUE);

        Label error = new Label();
        error.getStyleClass().add("error");
        error.setWrapText(true);
        error.setVisible(false);
        error.setManaged(false);

        VBox box = new VBox(6,
                caption("KULLANICI ADI"), username,
                caption("AD SOYAD"), fullName,
                caption("ŞİFRE"), password,
                caption("ROL"), role,
                error);
        box.setPadding(new Insets(16));
        box.setPrefWidth(380);
        dialog.getDialogPane().setContent(box);

        Button save = (Button) dialog.getDialogPane().lookupButton(saveType);
        save.addEventFilter(ActionEvent.ACTION, event -> {
            event.consume();
            try {
                saver.accept(new Input(username.getText(), password.getText(), fullName.getText(), role.getValue()));
            } catch (RuntimeException e) {
                error.setText(UiErrors.messageFor(e));
                error.setVisible(true);
                error.setManaged(true);
                return;
            }
            dialog.setResult(saveType);
            dialog.close();
        });
        dialog.showAndWait();
    }

    private static Label caption(String text) {
        Label label = new Label(text);
        label.getStyleClass().add("field-label");
        return label;
    }
}
