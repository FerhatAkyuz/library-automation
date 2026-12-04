package com.library.ui;

import com.library.domain.enums.MembershipType;
import com.library.domain.model.Member;
import javafx.event.ActionEvent;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Priority;
import javafx.stage.Window;

import java.util.function.Consumer;

/**
 * Üye ekleme/düzenleme formu. Kayıt form açıkken denenir; hata (ör. aynı üye numarası) formun
 * altında gösterilir ve girilen veriler kaybolmaz.
 */
final class MemberFormDialog {

    /**
     * Formdan alınan ham değerler; doğrulama entity ve servis tarafından yapılır.
     */
    record Input(String memberNo, String fullName, String email, String phone, MembershipType type) {
    }

    private final Member existing;
    private final Consumer<Input> saver;

    private final TextField memberNoField = new TextField();
    private final TextField fullNameField = new TextField();
    private final TextField emailField = new TextField();
    private final TextField phoneField = new TextField();
    private final ComboBox<MembershipType> typeBox = new ComboBox<>();
    private final Label errorLabel = new Label();

    private MemberFormDialog(Member existing, Consumer<Input> saver) {
        this.existing = existing;
        this.saver = saver;
        typeBox.getItems().addAll(MembershipType.values());
        typeBox.setValue(existing == null ? MembershipType.STANDARD : existing.getMembershipType());
        typeBox.setMaxWidth(Double.MAX_VALUE);
        errorLabel.getStyleClass().add("error");
        errorLabel.setWrapText(true);
        errorLabel.setVisible(false);
        errorLabel.setManaged(false);
        if (existing != null) {
            memberNoField.setText(existing.getMemberNo());
            fullNameField.setText(existing.getFullName());
            emailField.setText(existing.getEmail() == null ? "" : existing.getEmail());
            phoneField.setText(existing.getPhone() == null ? "" : existing.getPhone());
        }
    }

    /**
     * @param existing düzenlenecek üye; yeni üye için {@code null}
     * @param saver    form verisiyle kaydı yapar; hata fırlatırsa form açık kalır
     * @return kayıt yapıldıysa {@code true}
     */
    static boolean show(Window owner, Member existing, Consumer<Input> saver) {
        return new MemberFormDialog(existing, saver).display(owner);
    }

    private boolean display(Window owner) {
        Dialog<Boolean> dialog = new Dialog<>();
        dialog.initOwner(owner);
        dialog.setTitle(existing == null ? "Yeni Üye" : "Üyeyi Düzenle");
        ButtonType saveType = new ButtonType("Kaydet", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveType, ButtonType.CANCEL);
        dialog.getDialogPane().setContent(buildContent());
        dialog.setResultConverter(button -> button == saveType);

        Button saveButton = (Button) dialog.getDialogPane().lookupButton(saveType);
        saveButton.addEventFilter(ActionEvent.ACTION, event -> {
            try {
                saver.accept(new Input(
                        memberNoField.getText(),
                        fullNameField.getText(),
                        BookFormParser.blankToNull(emailField.getText()),
                        BookFormParser.blankToNull(phoneField.getText()),
                        typeBox.getValue()));
            } catch (RuntimeException failure) {
                errorLabel.setText(UiErrors.messageFor(failure));
                errorLabel.setVisible(true);
                errorLabel.setManaged(true);
                event.consume();
                if (errorLabel.getScene() != null) {
                    errorLabel.getScene().getWindow().sizeToScene();
                }
            }
        });
        return dialog.showAndWait().orElse(false);
    }

    private GridPane buildContent() {
        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(8);
        grid.setPadding(new Insets(16));
        grid.setPrefWidth(440);

        int row = 0;
        grid.addRow(row++, new Label("Üye no *"), memberNoField);
        grid.addRow(row++, new Label("Ad soyad *"), fullNameField);
        grid.addRow(row++, new Label("E-posta"), emailField);
        grid.addRow(row++, new Label("Telefon"), phoneField);
        grid.addRow(row++, new Label("Üyelik tipi"), typeBox);
        grid.add(errorLabel, 0, row, 2, 1);
        GridPane.setHgrow(memberNoField, Priority.ALWAYS);
        GridPane.setHgrow(typeBox, Priority.ALWAYS);
        return grid;
    }
}
