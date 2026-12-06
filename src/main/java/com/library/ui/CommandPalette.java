package com.library.ui;

import com.library.config.AppContext;
import com.library.domain.model.Author;
import com.library.domain.model.Book;
import javafx.animation.FadeTransition;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * Ctrl+K ile açılan komut paleti: ekranlara geçiş, tema ve çıkış komutlarının yanında kataloğu da
 * arar; bir kitap seçilince ayrıntı penceresi açılır. Esc veya dışarı tıklama kapatır.
 */
final class CommandPalette extends StackPane {

    private static final int MAX_RESULTS = 8;
    private static final String BOOK_PREFIX = "book:";

    private final AppContext context;
    private final Map<String, Runnable> commands = new LinkedHashMap<>();
    private final List<CommandPaletteModel.Item> commandItems = new ArrayList<>();
    private final List<CommandPaletteModel.Item> bookItems = new ArrayList<>();
    private final TextField input = new TextField();
    private final ListView<CommandPaletteModel.Item> results = new ListView<>();

    /** @param context uygulama bağlamı (kitap araması için) */
    CommandPalette(AppContext context) {
        this.context = Objects.requireNonNull(context, "context");
        getStyleClass().add("palette-backdrop");
        setAlignment(Pos.TOP_CENTER);
        setVisible(false);
        setManaged(false);

        input.setPromptText("Komut yazın veya kitap arayın…");
        input.getStyleClass().add("palette-input");
        results.getStyleClass().add("palette-list");
        results.setFocusTraversable(false);
        results.setPrefHeight(8 * 52 + 4);
        results.setCellFactory(list -> new ListCell<>() {
            @Override
            protected void updateItem(CommandPaletteModel.Item item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setGraphic(null);
                    return;
                }
                Label title = new Label(item.title());
                title.getStyleClass().add("palette-title");
                Label subtitle = new Label(item.subtitle() == null ? "" : item.subtitle());
                subtitle.getStyleClass().add("palette-subtitle");
                setGraphic(new VBox(1, title, subtitle));
            }
        });

        VBox card = new VBox(10, input, results);
        card.getStyleClass().add("palette-card");
        card.setMaxWidth(640);
        card.setMaxHeight(Region.USE_PREF_SIZE);
        StackPane.setMargin(card, new Insets(110, 24, 0, 24));
        getChildren().add(card);

        // Dışarı tıklayınca kapanır; kartın içindeki tıklamalar kapatmaz.
        setOnMouseClicked(event -> {
            if (event.getTarget() == this) {
                close();
            }
        });
        input.textProperty().addListener((observable, old, now) -> refresh());
        input.setOnKeyPressed(event -> {
            switch (event.getCode()) {
                case ESCAPE -> close();
                case DOWN -> results.getSelectionModel().selectNext();
                case UP -> results.getSelectionModel().selectPrevious();
                case ENTER -> runSelected();
                default -> { }
            }
        });
        results.setOnMouseClicked(event -> {
            if (event.getClickCount() == 1) {
                runSelected();
            }
        });
    }

    /**
     * Bir komut ekler.
     *
     * @param id     komut kimliği
     * @param title  görünen ad
     * @param hint   ikinci satır
     * @param action çalıştırılacak iş
     */
    void addCommand(String id, String title, String hint, Runnable action) {
        commands.put(id, action);
        commandItems.add(new CommandPaletteModel.Item(id, title, hint));
    }

    /** Paleti açar; kitap listesi arka planda yüklenir. */
    void open() {
        input.clear();
        setVisible(true);
        setManaged(true);
        setOpacity(0);
        FadeTransition fade = new FadeTransition(Duration.millis(140), this);
        fade.setToValue(1);
        fade.play();
        refresh();
        input.requestFocus();
        AsyncTasks.run(this::loadBooks, items -> {
            bookItems.clear();
            bookItems.addAll(items);
            refresh();
        }, error -> { });
    }

    boolean isOpen() {
        return isVisible();
    }

    void close() {
        setVisible(false);
        setManaged(false);
    }

    private List<CommandPaletteModel.Item> loadBooks() {
        return context.bookService().listAll().stream()
                .map(book -> new CommandPaletteModel.Item(BOOK_PREFIX + book.getId(),
                        book.getTitle(), authorsOf(book)))
                .toList();
    }

    private static String authorsOf(Book book) {
        return book.getAuthors().stream().map(Author::getFullName).collect(Collectors.joining(", "));
    }

    private void refresh() {
        List<CommandPaletteModel.Item> all = new ArrayList<>(commandItems);
        all.addAll(bookItems);
        List<CommandPaletteModel.Item> shown = CommandPaletteModel.filter(all, input.getText(), MAX_RESULTS);
        results.getItems().setAll(shown);
        if (!shown.isEmpty()) {
            results.getSelectionModel().selectFirst();
        }
    }

    private void runSelected() {
        CommandPaletteModel.Item item = results.getSelectionModel().getSelectedItem();
        if (item == null) {
            return;
        }
        close();
        if (item.id().startsWith(BOOK_PREFIX)) {
            Long bookId = Long.valueOf(item.id().substring(BOOK_PREFIX.length()));
            BookDetailDialog.show(getScene().getWindow(), context, bookId);
            return;
        }
        Runnable action = commands.get(item.id());
        if (action != null) {
            action.run();
        }
    }
}
