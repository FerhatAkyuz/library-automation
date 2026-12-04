package com.library.ui;

import com.library.config.AppContext;
import com.library.domain.model.Author;
import com.library.domain.model.Book;
import com.library.domain.model.Category;
import com.library.domain.model.Publisher;
import com.library.dto.BookDetails;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.SelectionMode;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.stage.Window;
import javafx.util.StringConverter;

import java.util.List;
import java.util.function.Consumer;

/**
 * Kitap ekleme/düzenleme formu.
 *
 * <p>"Kaydet"e basılınca kayıt <b>form açıkken</b> denenir; iş kuralı hatası (ör. aynı ISBN) formun
 * altında gösterilir ve girilen veriler kaybolmaz. Tek bir kitap kaydı milisaniyeler sürdüğü için
 * bu çağrı arayüz thread'inde yapılır.</p>
 */
final class BookFormDialog {

    private final AppContext context;
    private final Book existing;
    private final Consumer<BookDetails> saver;

    private final TextField isbnField = new TextField();
    private final TextField titleField = new TextField();
    private final ComboBox<Publisher> publisherBox = new ComboBox<>();
    private final TextField yearField = new TextField();
    private final TextField languageField = new TextField();
    private final TextField pagesField = new TextField();
    private final TextArea descriptionArea = new TextArea();
    private final ObservableList<Author> authorItems;
    private final ObservableList<Category> categoryItems;
    private final ListView<Author> authorList = new ListView<>();
    private final ListView<Category> categoryList = new ListView<>();
    private final Label errorLabel = new Label();

    private BookFormDialog(AppContext context, Book existing, List<Publisher> publishers,
                           List<Author> authors, List<Category> categories, Consumer<BookDetails> saver) {
        this.context = context;
        this.existing = existing;
        this.saver = saver;
        this.authorItems = FXCollections.observableArrayList(authors);
        this.categoryItems = FXCollections.observableArrayList(categories);

        ObservableList<Publisher> publisherItems = FXCollections.observableArrayList();
        publisherItems.add(null);
        publisherItems.addAll(publishers);
        publisherBox.setItems(publisherItems);
        publisherBox.setConverter(new StringConverter<>() {
            @Override
            public String toString(Publisher publisher) {
                return publisher == null ? "(Yok)" : publisher.getName();
            }

            @Override
            public Publisher fromString(String text) {
                return null;
            }
        });
        publisherBox.setMaxWidth(Double.MAX_VALUE);

        authorList.setItems(authorItems);
        authorList.getSelectionModel().setSelectionMode(SelectionMode.MULTIPLE);
        authorList.setPrefHeight(110);
        categoryList.setItems(categoryItems);
        categoryList.getSelectionModel().setSelectionMode(SelectionMode.MULTIPLE);
        categoryList.setPrefHeight(110);
        descriptionArea.setPrefRowCount(3);
        descriptionArea.setWrapText(true);
        errorLabel.getStyleClass().add("error");
        errorLabel.setWrapText(true);
        errorLabel.setVisible(false);
        errorLabel.setManaged(false);

        if (existing != null) {
            fillFrom(existing);
        }
    }

    /**
     * Formu gösterir ve kapanana kadar bekler.
     *
     * @param existing düzenlenecek kitap; yeni kitap için {@code null}
     * @param saver    form verisiyle kaydı yapar; {@code AppException} fırlatırsa form açık kalır
     * @return kayıt yapıldıysa {@code true}
     */
    static boolean show(Window owner, AppContext context, Book existing, List<Publisher> publishers,
                        List<Author> authors, List<Category> categories, Consumer<BookDetails> saver) {
        BookFormDialog form = new BookFormDialog(context, existing, publishers, authors, categories, saver);
        return form.display(owner);
    }

    private boolean display(Window owner) {
        Dialog<Boolean> dialog = new Dialog<>();
        dialog.initOwner(owner);
        dialog.setTitle(existing == null ? "Yeni Kitap" : "Kitabı Düzenle");
        ButtonType saveType = new ButtonType("Kaydet", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveType, ButtonType.CANCEL);
        dialog.getDialogPane().setContent(buildContent());
        dialog.setResultConverter(button -> button == saveType);

        Button saveButton = (Button) dialog.getDialogPane().lookupButton(saveType);
        saveButton.addEventFilter(ActionEvent.ACTION, event -> {
            try {
                saver.accept(buildDetails());
            } catch (RuntimeException failure) {
                showError(UiErrors.messageFor(failure));
                event.consume();
            }
        });
        return dialog.showAndWait().orElse(false);
    }

    private GridPane buildContent() {
        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(8);
        grid.setPadding(new Insets(16));
        grid.setPrefWidth(560);

        int row = 0;
        grid.addRow(row++, new Label("ISBN"), isbnField);
        grid.addRow(row++, new Label("Başlık *"), titleField);
        grid.addRow(row++, new Label("Yayınevi"), publisherBox, newButton("Yeni", this::addPublisher));
        grid.addRow(row++, new Label("Yayın yılı"), yearField);
        grid.addRow(row++, new Label("Dil"), languageField);
        grid.addRow(row++, new Label("Sayfa sayısı"), pagesField);
        grid.addRow(row++, new Label("Açıklama"), descriptionArea);
        grid.addRow(row++, new Label("Yazarlar"), authorList, newButton("Yeni", this::addAuthor));
        grid.addRow(row++, new Label("Kategoriler"), categoryList, newButton("Yeni", this::addCategory));
        grid.add(errorLabel, 0, row, 3, 1);
        GridPane.setHgrow(isbnField, javafx.scene.layout.Priority.ALWAYS);
        return grid;
    }

    private static Button newButton(String text, Runnable action) {
        Button button = new Button(text);
        button.setOnAction(event -> action.run());
        return button;
    }

    private void fillFrom(Book book) {
        isbnField.setText(book.getIsbn() == null ? "" : book.getIsbn());
        titleField.setText(book.getTitle());
        yearField.setText(book.getPublishYear() == null ? "" : String.valueOf(book.getPublishYear()));
        languageField.setText(book.getLanguage() == null ? "" : book.getLanguage());
        pagesField.setText(book.getPageCount() == null ? "" : String.valueOf(book.getPageCount()));
        descriptionArea.setText(book.getDescription() == null ? "" : book.getDescription());
        if (book.getPublisher() != null) {
            publisherBox.getItems().stream()
                    .filter(item -> item != null && item.equals(book.getPublisher()))
                    .findFirst()
                    .ifPresent(publisherBox::setValue);
        }
        for (Author author : authorItems) {
            if (book.getAuthors().contains(author)) {
                authorList.getSelectionModel().select(author);
            }
        }
        for (Category category : categoryItems) {
            if (book.getCategories().contains(category)) {
                categoryList.getSelectionModel().select(category);
            }
        }
    }

    private BookDetails buildDetails() {
        Publisher publisher = publisherBox.getValue();
        return new BookDetails(
                BookFormParser.blankToNull(isbnField.getText()),
                titleField.getText(),
                publisher == null ? null : publisher.getId(),
                BookFormParser.parseOptionalInt(yearField.getText(), "Yayın yılı"),
                BookFormParser.blankToNull(languageField.getText()),
                BookFormParser.parseOptionalInt(pagesField.getText(), "Sayfa sayısı"),
                BookFormParser.blankToNull(descriptionArea.getText()),
                authorList.getSelectionModel().getSelectedItems().stream().map(Author::getId).toList(),
                categoryList.getSelectionModel().getSelectedItems().stream().map(Category::getId).toList());
    }

    private void addPublisher() {
        Dialogs.prompt("Yeni Yayınevi", "Yayınevi adı:").ifPresent(name -> {
            try {
                Publisher created = context.publisherService().createPublisher(name);
                publisherBox.getItems().add(created);
                publisherBox.setValue(created);
                showError(null);
            } catch (RuntimeException failure) {
                showError(UiErrors.messageFor(failure));
            }
        });
    }

    private void addAuthor() {
        Dialogs.prompt("Yeni Yazar", "Yazar adı soyadı:").ifPresent(name -> {
            try {
                Author created = context.authorService().createAuthor(name, null);
                authorItems.add(created);
                authorList.getSelectionModel().select(created);
                showError(null);
            } catch (RuntimeException failure) {
                showError(UiErrors.messageFor(failure));
            }
        });
    }

    private void addCategory() {
        Dialogs.prompt("Yeni Kategori", "Kategori adı:").ifPresent(name -> {
            try {
                Category created = context.categoryService().createCategory(name);
                categoryItems.add(created);
                categoryList.getSelectionModel().select(created);
                showError(null);
            } catch (RuntimeException failure) {
                showError(UiErrors.messageFor(failure));
            }
        });
    }

    private void showError(String message) {
        boolean visible = message != null;
        errorLabel.setText(visible ? message : "");
        errorLabel.setVisible(visible);
        errorLabel.setManaged(visible);
        if (errorLabel.getScene() != null && errorLabel.getScene().getWindow() != null) {
            errorLabel.getScene().getWindow().sizeToScene();
        }
    }
}
