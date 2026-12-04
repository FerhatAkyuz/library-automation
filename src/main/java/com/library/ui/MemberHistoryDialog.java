package com.library.ui;

import com.library.config.AppContext;
import com.library.domain.model.Book;
import com.library.domain.model.BookCopy;
import com.library.domain.model.Loan;
import com.library.domain.model.Member;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.geometry.Insets;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.VBox;
import javafx.stage.Window;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * Bir üyenin tüm ödünç geçmişi (aktif, geciken ve iade edilenler) ile toplam gecikme cezası.
 */
final class MemberHistoryDialog {

    private record Data(Member member, List<LoanRow> rows) {
    }

    private MemberHistoryDialog() {
    }

    static void show(Window owner, AppContext context, Long memberId) {
        AsyncTasks.run(() -> load(context, memberId), data -> open(owner, data),
                error -> Dialogs.error(UiErrors.messageFor(error)));
    }

    private static Data load(AppContext context, Long memberId) {
        LocalDate today = LocalDate.now();
        Member member = context.memberService().getById(memberId);
        Map<Long, BookCopy> copies = new HashMap<>();
        Map<Long, Book> books = new HashMap<>();
        List<LoanRow> rows = new ArrayList<>();
        List<Loan> loans = context.loanService().listByMemberId(memberId).stream()
                .sorted(Comparator.comparing(Loan::getLoanDate).reversed())
                .toList();
        for (Loan loan : loans) {
            BookCopy copy = copies.computeIfAbsent(loan.getCopyId(), id -> context.bookCopyService().getById(id));
            Book book = books.computeIfAbsent(copy.getBookId(), id -> context.bookService().getById(id));
            rows.add(LoanRow.from(loan, member.getMemberNo() + " - " + member.getFullName(),
                    copy.getBarcode(), book.getTitle(), today));
        }
        return new Data(member, rows);
    }

    private static void open(Window owner, Data data) {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.initOwner(owner);
        dialog.setTitle("Ödünç geçmişi");
        dialog.setHeaderText(null);
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
        dialog.getDialogPane().getStylesheets().add(MemberHistoryDialog.class.getResource("/css/app.css").toExternalForm());

        Label name = new Label(data.member().getFullName());
        name.getStyleClass().add("detail-title");
        long active = data.rows().stream().filter(row -> !row.returned()).count();
        java.math.BigDecimal totalFine = data.rows().stream()
                .map(row -> FineCalculator.fine(row.dueDateValue(), LocalDate.now(), row.returned(),
                        FineCalculator.DAILY_RATE))
                .reduce(java.math.BigDecimal.ZERO, java.math.BigDecimal::add);
        String fineText = totalFine.signum() == 0 ? "gecikme cezası yok" : "gecikme cezası " + FineCalculator.format(totalFine);
        Label summary = new Label(data.member().getMemberNo() + " · " + data.rows().size() + " ödünç · " + active
                + " aktif · " + fineText);
        summary.getStyleClass().add("muted");

        TableView<LoanRow> table = new TableView<>();
        table.getColumns().add(column("KİTAP", LoanRow::book));
        table.getColumns().add(column("BARKOD", LoanRow::barcode));
        table.getColumns().add(column("ÖDÜNÇ", LoanRow::loanDate));
        table.getColumns().add(column("SON TESLİM", LoanRow::dueDate));
        table.getColumns().add(column("İADE", LoanRow::returnDate));
        TableColumn<LoanRow, String> status = column("DURUM", LoanRow::statusText);
        status.setCellFactory(c -> new BadgeCell<>());
        table.getColumns().add(status);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        table.getItems().setAll(data.rows());
        table.setPlaceholder(new Label("Bu üyenin ödünç kaydı yok."));
        table.setPrefHeight(360);

        VBox content = new VBox(10, name, summary, table);
        content.setPadding(new Insets(18));
        content.setPrefWidth(760);
        dialog.getDialogPane().setContent(content);
        dialog.show();
    }

    private static TableColumn<LoanRow, String> column(String title, Function<LoanRow, String> getter) {
        TableColumn<LoanRow, String> column = new TableColumn<>(title);
        column.setCellValueFactory(cell -> new ReadOnlyStringWrapper(getter.apply(cell.getValue())));
        return column;
    }
}
