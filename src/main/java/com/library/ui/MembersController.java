package com.library.ui;

import com.library.config.AppContext;
import com.library.domain.model.Member;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;

import java.util.List;
import java.util.Objects;

/**
 * Üyeler sekmesi (yalnızca personel görür): listeleme, ada göre arama, ekleme, düzenleme ve
 * aktif/pasif yapma. Üye silme yoktur; ödünç geçmişini korumak için üyeler pasifleştirilir.
 */
public final class MembersController {

    private final AppContext context;
    private final Navigator navigator;

    @FXML
    private TextField searchField;
    @FXML
    private TableView<MemberRow> table;
    @FXML
    private TableColumn<MemberRow, String> memberNoColumn;
    @FXML
    private TableColumn<MemberRow, String> nameColumn;
    @FXML
    private TableColumn<MemberRow, String> emailColumn;
    @FXML
    private TableColumn<MemberRow, String> phoneColumn;
    @FXML
    private TableColumn<MemberRow, String> typeColumn;
    @FXML
    private TableColumn<MemberRow, String> statusColumn;
    @FXML
    private TableColumn<MemberRow, String> dateColumn;
    @FXML
    private Button historyButton;
    @FXML
    private Button editButton;
    @FXML
    private Button toggleButton;
    @FXML
    private Label statusLabel;
    @FXML
    private ProgressIndicator progress;

    public MembersController(AppContext context, Navigator navigator) {
        this.context = Objects.requireNonNull(context, "context");
        this.navigator = Objects.requireNonNull(navigator, "navigator");
    }

    @FXML
    private void initialize() {
        memberNoColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().memberNo()));
        nameColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().fullName()));
        emailColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().email()));
        phoneColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().phone()));
        typeColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().membershipType()));
        nameColumn.setComparator(TurkishCollation.comparator());
        statusColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().statusText()));
        statusColumn.setCellFactory(column -> new BadgeCell<>());
        dateColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().registeredAt()));
        dateColumn.setComparator(ColumnComparators.date());

        historyButton.disableProperty().bind(table.getSelectionModel().selectedItemProperty().isNull());
        editButton.disableProperty().bind(table.getSelectionModel().selectedItemProperty().isNull());
        toggleButton.disableProperty().bind(table.getSelectionModel().selectedItemProperty().isNull());
        table.getSelectionModel().selectedItemProperty().addListener((observable, previous, selected) ->
                toggleButton.setText(selected != null && !selected.active() ? "Aktifleştir" : "Pasifleştir"));

        table.setRowFactory(view -> {
            TableRow<MemberRow> row = new TableRow<>();
            row.setOnMouseClicked(event -> {
                if (event.getClickCount() == 2 && !row.isEmpty()) {
                    openForm(row.getItem().id());
                }
            });
            return row;
        });
        progress.setVisible(false);
        // Üye rolünde sekme gizlenir; yetkisiz bir yükleme denemesi hata penceresi çıkarmasın.
        if (context.sessionContext().requireCurrent().isStaff()) {
            load();
        }
    }

    @FXML
    private void onSearch() {
        load();
    }

    @FXML
    private void onClearSearch() {
        searchField.clear();
        load();
    }

    @FXML
    private void onExport() {
        CsvExport.save(table.getScene().getWindow(), "uyeler",
                List.of("Üye No", "Ad Soyad", "E-posta", "Telefon", "Üyelik", "Durum", "Kayıt Tarihi"),
                table.getItems().stream()
                        .map(r -> List.of(r.memberNo(), r.fullName(), r.email(), r.phone(), r.membershipType(),
                                r.active() ? "Aktif" : "Pasif", r.registeredAt()))
                        .toList());
    }

    @FXML
    private void onHistory() {
        MemberRow selected = table.getSelectionModel().getSelectedItem();
        if (selected != null) {
            MemberHistoryDialog.show(table.getScene().getWindow(), context, selected.id());
        }
    }

    @FXML
    private void onNew() {
        openForm(null);
    }

    @FXML
    private void onEdit() {
        MemberRow selected = table.getSelectionModel().getSelectedItem();
        if (selected != null) {
            openForm(selected.id());
        }
    }

    @FXML
    private void onToggleActive() {
        MemberRow selected = table.getSelectionModel().getSelectedItem();
        if (selected == null) {
            return;
        }
        boolean activate = !selected.active();
        String question = activate
                ? "\"" + selected.fullName() + "\" yeniden aktifleştirilsin mi?"
                : "\"" + selected.fullName() + "\" pasifleştirilsin mi? Pasif üye ödünç alamaz.";
        if (!Dialogs.confirm(question)) {
            return;
        }
        setBusy(true);
        AsyncTasks.run(() -> context.memberService().setActive(selected.id(), activate),
                member -> load(), this::fail);
    }

    private void load() {
        String text = searchField.getText();
        String fragment = text == null ? "" : text.strip();
        setBusy(true);
        AsyncTasks.run(() -> {
            List<Member> members = fragment.isEmpty()
                    ? context.memberService().listAll()
                    : context.memberService().searchByName(fragment);
            return members.stream().map(MemberRow::from).toList();
        }, rows -> {
            table.setItems(FXCollections.observableArrayList(rows));
            statusLabel.setText(rows.size() + " üye");
            setBusy(false);
        }, this::fail);
    }

    private void openForm(Long memberId) {
        if (memberId == null) {
            showForm(null);
            return;
        }
        setBusy(true);
        AsyncTasks.run(() -> context.memberService().getById(memberId), member -> {
            setBusy(false);
            showForm(member);
        }, this::fail);
    }

    private void showForm(Member existing) {
        boolean saved = MemberFormDialog.show(table.getScene().getWindow(), existing, input -> {
            if (existing == null) {
                context.memberService().registerMember(input.memberNo(), input.fullName(),
                        input.email(), input.phone(), input.type());
            } else {
                existing.setMemberNo(input.memberNo());
                existing.setFullName(input.fullName());
                existing.setEmail(input.email());
                existing.setPhone(input.phone());
                existing.setMembershipType(input.type());
                context.memberService().updateMember(existing);
            }
        });
        if (saved) {
            load();
        }
    }

    private void fail(Throwable error) {
        setBusy(false);
        Dialogs.error(UiErrors.messageFor(error));
    }

    private void setBusy(boolean busy) {
        progress.setVisible(busy);
    }
}
