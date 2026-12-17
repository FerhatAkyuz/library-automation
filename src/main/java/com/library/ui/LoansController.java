package com.library.ui;

import com.library.config.AppContext;
import com.library.domain.exception.BusinessRuleException;
import com.library.domain.enums.LoanStatus;
import com.library.domain.model.Book;
import com.library.domain.model.BookCopy;
import com.library.domain.model.Loan;
import com.library.domain.model.Member;
import javafx.beans.binding.Bindings;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Ödünç/İade sekmesi (yalnızca personel): üye numarası ve nüsha barkoduyla ödünç verme, iade alma,
 * süre uzatma ve ödünç listesi (ödünçte, gecikmiş, iade edilenler).
 *
 * <p>İş kuralları (pasif üye, ödünçteki nüsha, uzatma sınırı vb.) servislerdedir; bu sınıf yalnızca
 * girdileri toplar, servisi arka planda çağırır ve sonucu ya da hata mesajını gösterir.</p>
 */
public final class LoansController {

    private static final int DEFAULT_LOAN_DAYS = 14;
    private static final int RENEW_DAYS = 7;
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd.MM.yyyy");

    private final AppContext context;
    private final Navigator navigator;

    @FXML
    private TextField memberNoField;
    @FXML
    private TextField barcodeField;
    @FXML
    private DatePicker dueDatePicker;
    @FXML
    private Button borrowButton;
    @FXML
    private Label messageLabel;
    @FXML
    private ComboBox<LoanFilter> filterBox;
    @FXML
    private TableView<LoanRow> table;
    @FXML
    private TableColumn<LoanRow, String> memberColumn;
    @FXML
    private TableColumn<LoanRow, String> bookColumn;
    @FXML
    private TableColumn<LoanRow, String> barcodeColumn;
    @FXML
    private TableColumn<LoanRow, String> loanDateColumn;
    @FXML
    private TableColumn<LoanRow, String> dueDateColumn;
    @FXML
    private TableColumn<LoanRow, String> returnDateColumn;
    @FXML
    private TableColumn<LoanRow, String> renewColumn;
    @FXML
    private TableColumn<LoanRow, String> statusColumn;
    @FXML
    private TableColumn<LoanRow, String> fineColumn;
    @FXML
    private TextField returnBarcodeField;
    @FXML
    private Button returnButton;
    @FXML
    private Button renewButton;
    @FXML
    private Label statusLabel;
    @FXML
    private ProgressIndicator progress;

    public LoansController(AppContext context, Navigator navigator) {
        this.context = Objects.requireNonNull(context, "context");
        this.navigator = Objects.requireNonNull(navigator, "navigator");
    }

    @FXML
    private void initialize() {
        memberColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().member()));
        memberColumn.setComparator(ColumnComparators.text());
        bookColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().book()));
        bookColumn.setComparator(ColumnComparators.text());
        barcodeColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().barcode()));
        loanDateColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().loanDate()));
        loanDateColumn.setComparator(ColumnComparators.date());
        dueDateColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().dueDate()));
        dueDateColumn.setComparator(ColumnComparators.date());
        returnDateColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().returnDate()));
        returnDateColumn.setComparator(ColumnComparators.date());
        renewColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(String.valueOf(cell.getValue().renewCount())));
        renewColumn.setComparator(ColumnComparators.number());
        statusColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().statusText()));
        statusColumn.setCellFactory(column -> new BadgeCell<>());
        fineColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(FineCalculator.format(
                FineCalculator.fine(cell.getValue().dueDateValue(), LocalDate.now(), cell.getValue().returned(),
                        FineCalculator.DAILY_RATE))));
        fineColumn.setComparator(ColumnComparators.money());

        dueDatePicker.setValue(LocalDate.now().plusDays(DEFAULT_LOAN_DAYS));
        filterBox.getItems().addAll(LoanFilter.values());
        filterBox.setValue(LoanFilter.ACTIVE);
        filterBox.valueProperty().addListener((observable, previous, current) -> load());

        var notReturnable = Bindings.createBooleanBinding(() -> {
            LoanRow selected = table.getSelectionModel().getSelectedItem();
            return selected == null || selected.returned();
        }, table.getSelectionModel().selectedItemProperty());
        returnButton.disableProperty().bind(notReturnable);
        renewButton.disableProperty().bind(notReturnable);

        progress.setVisible(false);
        showMessage(null, false);
        // Üye rolünde sekme gizlenir; yetkisiz bir yükleme denemesi hata penceresi çıkarmasın.
        if (context.sessionContext().requireCurrent().isStaff()) {
            load();
        }
    }

    @FXML
    private void onBorrow() {
        String memberNo = memberNoField.getText() == null ? "" : memberNoField.getText().strip();
        String barcode = barcodeField.getText() == null ? "" : barcodeField.getText().strip();
        LocalDate dueDate = dueDatePicker.getValue();
        if (memberNo.isEmpty() || barcode.isEmpty() || dueDate == null) {
            showMessage("Üye numarası, nüsha barkodu ve son teslim tarihi girilmelidir.", false);
            return;
        }
        setBusy(true);
        showMessage(null, false);
        AsyncTasks.run(() -> borrow(memberNo, barcode, dueDate), message -> {
            barcodeField.clear();
            barcodeField.requestFocus();
            showMessage(message, true);
            load();
        }, this::failInline);
    }

    private String borrow(String memberNo, String barcode, LocalDate dueDate) {
        Member member = context.memberService().findByMemberNo(memberNo)
                .orElseThrow(() -> new BusinessRuleException("Üye bulunamadı: " + memberNo));
        BookCopy copy = context.bookCopyService().findByBarcode(barcode)
                .orElseThrow(() -> new BusinessRuleException("Nüsha bulunamadı: " + barcode));
        context.loanService().borrowCopy(member.getId(), copy.getId(), null, dueDate);
        return "Ödünç verildi: " + member.getFullName() + " / " + copy.getBarcode()
                + " (son teslim " + dueDate.format(DATE_FORMAT) + ")";
    }

    /** Barkodu okutulan nüshanın açık ödünç kaydını bulup iade alır. */
    @FXML
    private void onReturnByBarcode() {
        String barcode = returnBarcodeField.getText() == null ? "" : returnBarcodeField.getText().strip();
        if (barcode.isEmpty()) {
            return;
        }
        setBusy(true);
        showMessage(null, false);
        AsyncTasks.run(() -> {
            BookCopy copy = context.bookCopyService().findByBarcode(barcode)
                    .orElseThrow(() -> new BusinessRuleException("Nüsha bulunamadı: " + barcode));
            var loan = context.loanService().listByStatus(LoanStatus.ACTIVE).stream()
                    .filter(candidate -> candidate.getCopyId().equals(copy.getId()))
                    .findFirst()
                    .orElseThrow(() -> new BusinessRuleException("Bu nüsha şu an ödünçte değil: " + barcode));
            context.loanService().returnLoan(loan.getId(), null);
            return barcode;
        }, done -> {
            returnBarcodeField.clear();
            showMessage("İade alındı: " + done, true);
            load();
        }, this::failInline);
    }

    @FXML
    private void onReturn() {
        LoanRow selected = table.getSelectionModel().getSelectedItem();
        if (selected == null || !Dialogs.confirm("\"" + selected.book() + "\" iade alınsın mı?")) {
            return;
        }
        setBusy(true);
        showMessage(null, false);
        AsyncTasks.run(() -> context.loanService().returnLoan(selected.id(), null), loan -> {
            showMessage("İade alındı: " + selected.book() + " (" + selected.barcode() + ")", true);
            load();
        }, this::failInline);
    }

    @FXML
    private void onRenew() {
        LoanRow selected = table.getSelectionModel().getSelectedItem();
        if (selected == null) {
            return;
        }
        LocalDate newDueDate = selected.dueDateValue().plusDays(RENEW_DAYS);
        if (!Dialogs.confirm("Son teslim tarihi " + newDueDate.format(DATE_FORMAT) + " olarak uzatılsın mı?")) {
            return;
        }
        setBusy(true);
        showMessage(null, false);
        AsyncTasks.run(() -> context.loanService().renewLoan(selected.id(), newDueDate), loan -> {
            showMessage("Süre uzatıldı: yeni son teslim " + newDueDate.format(DATE_FORMAT), true);
            load();
        }, this::failInline);
    }

    @FXML
    private void onExport() {
        CsvExport.save(table.getScene().getWindow(), "oduncler",
                List.of("Üye", "Kitap", "Barkod", "Ödünç Tarihi", "Son Teslim", "İade Tarihi", "Uzatma", "Durum"),
                table.getItems().stream()
                        .map(r -> List.of(r.member(), r.book(), r.barcode(), r.loanDate(), r.dueDate(),
                                r.returnDate(), String.valueOf(r.renewCount()), r.statusText()))
                        .toList());
    }

    @FXML
    private void onRefresh() {
        load();
    }

    private void load() {
        LoanFilter filter = filterBox.getValue() == null ? LoanFilter.ACTIVE : filterBox.getValue();
        setBusy(true);
        AsyncTasks.run(() -> loadRows(filter), rows -> {
            table.setItems(FXCollections.observableArrayList(rows));
            statusLabel.setText(rows.size() + " kayıt");
            setBusy(false);
        }, this::fail);
    }

    private List<LoanRow> loadRows(LoanFilter filter) {
        LocalDate today = LocalDate.now();
        List<Loan> loans = switch (filter) {
            case ACTIVE -> context.loanService().listByStatus(LoanStatus.ACTIVE);
            case OVERDUE -> context.loanService().listOverdue(today);
            case RETURNED -> context.loanService().listByStatus(LoanStatus.RETURNED);
        };
        Map<Long, Member> members = new HashMap<>();
        Map<Long, BookCopy> copies = new HashMap<>();
        Map<Long, Book> books = new HashMap<>();
        List<LoanRow> rows = new ArrayList<>();
        for (Loan loan : loans) {
            Member member = members.computeIfAbsent(loan.getMemberId(), id -> context.memberService().getById(id));
            BookCopy copy = copies.computeIfAbsent(loan.getCopyId(), id -> context.bookCopyService().getById(id));
            Book book = books.computeIfAbsent(copy.getBookId(), id -> context.bookService().getById(id));
            rows.add(LoanRow.from(loan, member.getMemberNo() + " - " + member.getFullName(),
                    copy.getBarcode(), book.getTitle(), today));
        }
        return rows;
    }

    /** İşlem hataları formun altında satır içi gösterilir; arka arkaya işlem yapan personeli kesmez. */
    private void failInline(Throwable error) {
        setBusy(false);
        showMessage(UiErrors.messageFor(error), false);
    }

    private void fail(Throwable error) {
        setBusy(false);
        Dialogs.error(UiErrors.messageFor(error));
    }

    private void showMessage(String message, boolean success) {
        boolean visible = message != null;
        messageLabel.setText(visible ? message : "");
        messageLabel.setVisible(visible);
        messageLabel.setManaged(visible);
        messageLabel.getStyleClass().removeAll("error", "success");
        if (visible) {
            messageLabel.getStyleClass().add(success ? "success" : "error");
        }
    }

    private void setBusy(boolean busy) {
        progress.setVisible(busy);
        borrowButton.setDisable(busy);
    }
}
