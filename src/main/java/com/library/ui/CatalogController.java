package com.library.ui;

import com.library.config.AppContext;
import com.library.domain.enums.CopyStatus;
import com.library.domain.enums.Role;
import com.library.domain.model.Author;
import com.library.domain.model.Book;
import com.library.domain.model.BookCopy;
import com.library.domain.model.Category;
import com.library.domain.model.Publisher;
import com.library.security.AuthenticatedUser;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Katalog sekmesi: kitap listesi, başlığa göre arama, müsait nüsha sayısı. Personel kitap ekleyebilir,
 * düzenleyebilir ve nüsha ekleyebilir; silme yalnızca yöneticiye görünür. (Asıl yetki denetimi
 * servislerdedir; düğmelerin gizlenmesi yalnızca kullanım kolaylığıdır.)
 *
 * <p><b>Not:</b> Her kitap için nüsha sayısı ayrı sorguyla alınır (N+1). Kitap sayısı küçükken
 * sorun değildir; liste büyüyünce tek sorguda toplu sayıma geçilecek.</p>
 */
public final class CatalogController {

    private final AppContext context;
    private final Navigator navigator;
    private boolean staff;

    @FXML
    private TextField searchField;
    @FXML
    private TableView<BookRow> table;
    @FXML
    private TableColumn<BookRow, String> isbnColumn;
    @FXML
    private TableColumn<BookRow, String> titleColumn;
    @FXML
    private TableColumn<BookRow, String> authorsColumn;
    @FXML
    private TableColumn<BookRow, String> categoriesColumn;
    @FXML
    private TableColumn<BookRow, String> publisherColumn;
    @FXML
    private TableColumn<BookRow, String> yearColumn;
    @FXML
    private TableColumn<BookRow, String> copiesColumn;
    @FXML
    private Button newButton;
    @FXML
    private Button editButton;
    @FXML
    private Button addCopyButton;
    @FXML
    private Button deleteButton;
    @FXML
    private ComboBox<String> categoryBox;
    @FXML
    private Label statusLabel;

    private List<BookRow> allRows = List.of();
    private boolean updatingCategories;
    @FXML
    private ProgressIndicator progress;

    public CatalogController(AppContext context, Navigator navigator) {
        this.context = Objects.requireNonNull(context, "context");
        this.navigator = Objects.requireNonNull(navigator, "navigator");
    }

    @FXML
    private void initialize() {
        isbnColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().isbn()));
        titleColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().title()));
        authorsColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().authors()));
        categoriesColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().categories()));
        publisherColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().publisher()));
        yearColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().publishYear()));
        copiesColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().copiesText()));

        AuthenticatedUser user = context.sessionContext().requireCurrent();
        staff = user.isStaff();
        setVisible(newButton, staff);
        setVisible(editButton, staff);
        setVisible(addCopyButton, staff);
        setVisible(deleteButton, user.role() == Role.ADMIN);

        editButton.disableProperty().bind(table.getSelectionModel().selectedItemProperty().isNull());
        addCopyButton.disableProperty().bind(table.getSelectionModel().selectedItemProperty().isNull());
        deleteButton.disableProperty().bind(table.getSelectionModel().selectedItemProperty().isNull());

        table.setRowFactory(view -> {
            TableRow<BookRow> row = new TableRow<>();
            row.setOnMouseClicked(event -> {
                if (staff && event.getClickCount() == 2 && !row.isEmpty()) {
                    openForm(row.getItem().id());
                }
            });
            return row;
        });
        progress.setVisible(false);
        searchField.textProperty().addListener((observable, previous, current) -> applyFilter());
        categoryBox.getItems().setAll(CategoryFilter.ALL);
        categoryBox.setValue(CategoryFilter.ALL);
        categoryBox.valueProperty().addListener((observable, previous, current) -> {
            if (!updatingCategories) {
                applyFilter();
            }
        });
        load();
    }

    @FXML
    private void onSearch() {
        applyFilter();
    }

    @FXML
    private void onClearSearch() {
        searchField.clear();
        categoryBox.setValue(CategoryFilter.ALL);
        applyFilter();
    }

    @FXML
    private void onExport() {
        CsvExport.save(table.getScene().getWindow(), "katalog",
                List.of("ISBN", "Başlık", "Yazarlar", "Kategoriler", "Yayınevi", "Yıl", "Müsait", "Toplam"),
                table.getItems().stream()
                        .map(r -> List.of(r.isbn(), r.title(), r.authors(), r.categories(), r.publisher(),
                                r.publishYear(), String.valueOf(r.available()), String.valueOf(r.total())))
                        .toList());
    }

    @FXML
    private void onNew() {
        openForm(null);
    }

    @FXML
    private void onEdit() {
        BookRow selected = table.getSelectionModel().getSelectedItem();
        if (selected != null) {
            openForm(selected.id());
        }
    }

    @FXML
    private void onAddCopy() {
        BookRow selected = table.getSelectionModel().getSelectedItem();
        if (selected == null) {
            return;
        }
        Dialogs.prompt("Nüsha Ekle", "\"" + selected.title() + "\" için barkod:").ifPresent(barcode -> {
            setBusy(true);
            AsyncTasks.run(() -> context.bookCopyService().addCopy(selected.id(), barcode, null),
                    copy -> load(), this::fail);
        });
    }

    @FXML
    private void onDelete() {
        BookRow selected = table.getSelectionModel().getSelectedItem();
        if (selected == null || !Dialogs.confirm("\"" + selected.title() + "\" silinsin mi?")) {
            return;
        }
        setBusy(true);
        AsyncTasks.run(() -> {
            context.bookService().deleteBook(selected.id());
            return Boolean.TRUE;
        }, done -> load(), this::fail);
    }

    private void load() {
        setBusy(true);
        AsyncTasks.run(() -> loadRows(""), rows -> {
            allRows = rows;
            refreshCategoryOptions();
            applyFilter();
            setBusy(false);
        }, this::fail);
    }

    /** Kategori listesini yüklenen kitaplardan yeniler; seçili kategori varsa korur. */
    private void refreshCategoryOptions() {
        String selected = categoryBox.getValue();
        List<String> options = CategoryFilter.options(allRows);
        updatingCategories = true;
        try {
            categoryBox.getItems().setAll(options);
            categoryBox.setValue(options.contains(selected) ? selected : CategoryFilter.ALL);
        } finally {
            updatingCategories = false;
        }
    }

    private void applyFilter() {
        String category = categoryBox.getValue();
        String text = searchField.getText();
        List<BookRow> shown = allRows.stream()
                .filter(row -> CategoryFilter.matches(row, category) && BookSearch.matches(row, text))
                .toList();
        table.setItems(FXCollections.observableArrayList(shown));
        statusLabel.setText(shown.size() == allRows.size()
                ? shown.size() + " kitap"
                : shown.size() + " / " + allRows.size() + " kitap");
    }

    private List<BookRow> loadRows(String fragment) {
        List<Book> books = fragment.isEmpty()
                ? context.bookService().listAll()
                : context.bookService().searchByTitle(fragment);
        List<BookRow> rows = new ArrayList<>();
        for (Book book : books) {
            List<BookCopy> copies = context.bookCopyService().listByBookId(book.getId());
            long available = copies.stream().filter(copy -> copy.getStatus() == CopyStatus.AVAILABLE).count();
            rows.add(BookRow.from(book, available, copies.size()));
        }
        return rows;
    }

    /** Form için gereken verileri arka planda yükler, sonra formu açar. */
    private void openForm(Long bookId) {
        setBusy(true);
        AsyncTasks.run(() -> new FormData(
                bookId == null ? null : context.bookService().getById(bookId),
                context.publisherService().listAll(),
                context.authorService().listAll(),
                context.categoryService().listAll()), data -> {
            setBusy(false);
            boolean saved = BookFormDialog.show(table.getScene().getWindow(), context, data.book(),
                    data.publishers(), data.authors(), data.categories(), details -> {
                        if (data.book() == null) {
                            context.bookService().createBook(details);
                        } else {
                            context.bookService().updateBook(data.book().getId(), details);
                        }
                    });
            if (saved) {
                load();
            }
        }, this::fail);
    }

    private void fail(Throwable error) {
        setBusy(false);
        Dialogs.error(UiErrors.messageFor(error));
    }

    private void setBusy(boolean busy) {
        progress.setVisible(busy);
    }

    private static void setVisible(Button button, boolean visible) {
        button.setVisible(visible);
        button.setManaged(visible);
    }

    private record FormData(Book book, List<Publisher> publishers, List<Author> authors,
                            List<Category> categories) {
    }
}
