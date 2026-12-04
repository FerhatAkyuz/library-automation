package com.library.ui;

import com.library.config.AppContext;
import com.library.domain.model.Author;
import com.library.domain.model.Book;
import com.library.domain.model.BookCopy;
import com.library.domain.model.Category;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.geometry.Insets;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;
import javafx.stage.Window;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Kitap ayrıntıları: bilgiler, kategoriler ve tüm nüshaların barkod/raf/durum listesi.
 * Veriler arka planda okunur; pencere hazır olunca açılır.
 */
final class BookDetailDialog {

    private record Data(Book book, List<BookCopy> copies) {
    }

    private BookDetailDialog() {
    }

    static void show(Window owner, AppContext context, Long bookId) {
        AsyncTasks.run(() -> new Data(context.bookService().getById(bookId),
                        context.bookCopyService().listByBookId(bookId)),
                data -> open(owner, data), error -> Dialogs.error(UiErrors.messageFor(error)));
    }

    private static void open(Window owner, Data data) {
        Book book = data.book();
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.initOwner(owner);
        dialog.setTitle("Kitap ayrıntıları");
        dialog.setHeaderText(null);
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
        dialog.getDialogPane().getStylesheets().add(BookDetailDialog.class.getResource("/css/app.css").toExternalForm());

        Label title = new Label(book.getTitle());
        title.getStyleClass().add("detail-title");
        title.setWrapText(true);
        String authors = book.getAuthors().stream().map(Author::getFullName).collect(Collectors.joining(", "));
        Label author = new Label(authors.isEmpty() ? "Yazar belirtilmemiş" : authors);
        author.getStyleClass().add("muted");

        FlowPane chips = new FlowPane(6, 6);
        for (Category category : book.getCategories()) {
            Label chip = new Label(category.getName());
            chip.getStyleClass().addAll("badge", "badge-info");
            chips.getChildren().add(chip);
        }

        GridPane meta = new GridPane();
        meta.setHgap(24);
        meta.setVgap(6);
        addMeta(meta, 0, "ISBN", book.getIsbn());
        addMeta(meta, 1, "Yayınevi", book.getPublisher() == null ? null : book.getPublisher().getName());
        addMeta(meta, 2, "Yayın yılı", book.getPublishYear() == null ? null : String.valueOf(book.getPublishYear()));
        addMeta(meta, 3, "Dil", book.getLanguage());
        addMeta(meta, 4, "Sayfa", book.getPageCount() == null ? null : String.valueOf(book.getPageCount()));

        VBox content = new VBox(12, title, author, chips, meta);
        if (book.getDescription() != null && !book.getDescription().isBlank()) {
            Label description = new Label(book.getDescription());
            description.setWrapText(true);
            content.getChildren().add(description);
        }

        long available = data.copies().stream().filter(c -> c.getStatus().name().equals("AVAILABLE")).count();
        Label copiesTitle = new Label("Nüshalar (" + available + " / " + data.copies().size() + " müsait)");
        copiesTitle.getStyleClass().add("section-title");
        content.getChildren().addAll(copiesTitle, copiesTable(data.copies()));

        content.setPadding(new Insets(18));
        content.setPrefWidth(560);
        dialog.getDialogPane().setContent(content);
        dialog.show();
    }

    private static TableView<BookCopy> copiesTable(List<BookCopy> copies) {
        TableView<BookCopy> table = new TableView<>();
        TableColumn<BookCopy, String> barcode = new TableColumn<>("BARKOD");
        barcode.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().getBarcode()));
        TableColumn<BookCopy, String> shelf = new TableColumn<>("RAF");
        shelf.setCellValueFactory(cell -> new ReadOnlyStringWrapper(
                cell.getValue().getShelfLocation() == null ? "" : cell.getValue().getShelfLocation()));
        TableColumn<BookCopy, String> status = new TableColumn<>("DURUM");
        status.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().getStatus().getDisplayName()));
        status.setCellFactory(column -> new BadgeCell<>());
        table.getColumns().add(barcode);
        table.getColumns().add(shelf);
        table.getColumns().add(status);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        table.getItems().setAll(copies);
        table.setPrefHeight(Math.min(260, 46.0 * (copies.size() + 1) + 4));
        table.setPlaceholder(new Label("Bu kitabın nüshası yok."));
        return table;
    }

    private static void addMeta(GridPane grid, int row, String caption, String value) {
        Label key = new Label(caption.toUpperCase(java.util.Locale.forLanguageTag("tr")));
        key.getStyleClass().add("field-label");
        Label text = new Label(value == null || value.isBlank() ? "—" : value);
        grid.add(key, 0, row);
        grid.add(text, 1, row);
    }
}
