package com.library.ui;

import com.library.config.AppContext;
import com.library.domain.enums.Role;
import com.library.domain.model.User;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ChoiceDialog;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Kullanıcı yönetimi (yalnızca yönetici). Yetki asıl olarak {@code UserService} içinde denetlenir;
 * bu ekran yalnızca yöneticiye gösterilir. Son aktif yöneticiyi koruma gibi kurallar serviste
 * uygulanır, ihlalde hata mesajı burada gösterilir.
 */
public final class UsersController {

    private final AppContext context;

    @FXML
    private TableView<UserRow> table;
    @FXML
    private TableColumn<UserRow, String> usernameColumn;
    @FXML
    private TableColumn<UserRow, String> fullNameColumn;
    @FXML
    private TableColumn<UserRow, String> roleColumn;
    @FXML
    private TableColumn<UserRow, String> statusColumn;
    @FXML
    private Label messageLabel;
    @FXML
    private Button roleButton;
    @FXML
    private Button resetButton;
    @FXML
    private Button activeButton;

    public UsersController(AppContext context, Navigator navigator) {
        this.context = Objects.requireNonNull(context, "context");
        Objects.requireNonNull(navigator, "navigator");
    }

    @FXML
    private void initialize() {
        usernameColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().username()));
        fullNameColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().fullName()));
        roleColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().roleText()));
        statusColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().statusText()));
        statusColumn.setCellFactory(column -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                getStyleClass().removeAll("badge", "badge-success", "badge-neutral");
                if (empty || item == null) {
                    setText(null);
                    return;
                }
                setText(item);
                getStyleClass().addAll("badge", "Aktif".equals(item) ? "badge-success" : "badge-neutral");
            }
        });

        var selected = table.getSelectionModel().selectedItemProperty();
        roleButton.disableProperty().bind(selected.isNull());
        resetButton.disableProperty().bind(selected.isNull());
        activeButton.disableProperty().bind(selected.isNull());
        showMessage(null);
        load();
    }

    @FXML
    private void onAdd() {
        UserFormDialog.show(input -> {
            context.userService().createUser(input.username(), input.password(), input.fullName(), input.role());
            load();
        });
    }

    @FXML
    private void onChangeRole() {
        UserRow row = table.getSelectionModel().getSelectedItem();
        if (row == null) {
            return;
        }
        ChoiceDialog<Role> dialog = new ChoiceDialog<>(row.role(), Arrays.asList(Role.values()));
        dialog.setTitle("Rol değiştir");
        dialog.setHeaderText(null);
        dialog.setContentText(row.username() + " için yeni rol:");
        Optional<Role> chosen = dialog.showAndWait();
        chosen.ifPresent(role -> runAction(() -> context.userService().changeRole(row.id(), role)));
    }

    @FXML
    private void onResetPassword() {
        UserRow row = table.getSelectionModel().getSelectedItem();
        if (row == null) {
            return;
        }
        Dialogs.prompt("Şifreyi sıfırla", row.username() + " için yeni şifre (en az 8 karakter, harf ve rakam):")
                .ifPresent(password -> runAction(() -> context.userService().resetPassword(row.id(), password)));
    }

    @FXML
    private void onToggleActive() {
        UserRow row = table.getSelectionModel().getSelectedItem();
        if (row == null) {
            return;
        }
        boolean target = !row.active();
        String question = row.username() + (target ? " hesabı aktif yapılsın mı?" : " hesabı pasif yapılsın mı?");
        if (Dialogs.confirm(question)) {
            runAction(() -> context.userService().setActive(row.id(), target));
        }
    }

    private void runAction(Runnable action) {
        showMessage(null);
        AsyncTasks.run(() -> {
            action.run();
            return context.userService().listAll();
        }, this::show, error -> showMessage(UiErrors.messageFor(error)));
    }

    private void load() {
        AsyncTasks.run(() -> context.userService().listAll(), this::show,
                error -> showMessage(UiErrors.messageFor(error)));
    }

    private void show(List<User> users) {
        table.setItems(FXCollections.observableArrayList(users.stream().map(UserRow::new).toList()));
    }

    private void showMessage(String message) {
        boolean visible = message != null;
        messageLabel.setText(visible ? message : "");
        messageLabel.setVisible(visible);
        messageLabel.setManaged(visible);
    }
}
