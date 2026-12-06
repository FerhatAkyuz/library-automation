package com.library.ui;

import com.library.config.AppContext;
import com.library.domain.model.Author;
import com.library.domain.model.Book;
import com.library.domain.model.Category;
import javafx.animation.FadeTransition;
import javafx.animation.PauseTransition;
import javafx.animation.TranslateTransition;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.SVGPath;
import javafx.util.Duration;

import java.util.List;
import java.util.Objects;
import java.util.Random;
import java.util.stream.Collectors;

/**
 * Sağ altta yüzen sohbet asistanı: yuvarlak bir düğme ve tıklayınca açılan sohbet paneli.
 * Konuşma mantığı {@link ChatBotEngine}'dedir; kitap önerileri {@link BookRecommender} ile
 * gerçek katalogdan seçilir.
 */
final class ChatBotView extends StackPane {

    private static final int SUGGESTIONS = 3;
    private static final String CHAT_ICON =
            "M4 4h16a2 2 0 0 1 2 2v9a2 2 0 0 1-2 2H9l-5 4v-4H4a2 2 0 0 1-2-2V6a2 2 0 0 1 2-2z";

    private final AppContext context;
    private final Runnable openCatalog;
    private final ChatBotEngine engine = new ChatBotEngine();
    private final Random random = new Random();

    private final VBox panel = new VBox();
    private final VBox messages = new VBox(10);
    private final ScrollPane scroll = new ScrollPane(messages);
    private final FlowPane options = new FlowPane(8, 8);
    private final TextField input = new TextField();
    private final Button fab = new Button();
    private boolean started;

    /**
     * @param context     uygulama bağlamı (katalog verisi için)
     * @param openCatalog "Kataloğu aç" seçeneğinin çalıştıracağı iş
     */
    ChatBotView(AppContext context, Runnable openCatalog) {
        this.context = Objects.requireNonNull(context, "context");
        this.openCatalog = Objects.requireNonNull(openCatalog, "openCatalog");
        setPickOnBounds(false);
        StackPane.setAlignment(this, Pos.BOTTOM_RIGHT);
        StackPane.setMargin(this, new Insets(0, 24, 24, 0));
        setMaxSize(USE_PREF_SIZE, USE_PREF_SIZE);

        buildFab();
        buildPanel();
        VBox column = new VBox(14, panel, fab);
        column.setAlignment(Pos.BOTTOM_RIGHT);
        column.setPickOnBounds(false);
        column.setMaxSize(USE_PREF_SIZE, USE_PREF_SIZE);
        getChildren().add(column);
        panel.setVisible(false);
        panel.setManaged(false);
    }

    private void buildFab() {
        SVGPath icon = new SVGPath();
        icon.setContent(CHAT_ICON);
        icon.getStyleClass().add("chat-fab-icon");
        fab.setGraphic(icon);
        fab.getStyleClass().add("chat-fab");
        fab.setOnAction(event -> toggle());
        fab.setTooltip(new javafx.scene.control.Tooltip("Kütüphane Asistanı"));
    }

    private void buildPanel() {
        panel.getStyleClass().add("chat-panel");
        panel.setPrefSize(370, 540);
        panel.setMinSize(370, 540);
        panel.setMaxSize(370, 540);

        Label avatar = new Label("K");
        avatar.getStyleClass().add("chat-avatar");
        Label title = new Label("Kütüphane Asistanı");
        title.getStyleClass().add("chat-title");
        Label subtitle = new Label("Size yardımcı olmak için buradayım");
        subtitle.getStyleClass().add("chat-subtitle");
        Button close = new Button("✕");
        close.getStyleClass().add("chat-close");
        close.setOnAction(event -> toggle());
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox header = new HBox(12, avatar, new VBox(2, title, subtitle), spacer, close);
        header.setAlignment(Pos.CENTER_LEFT);
        header.getStyleClass().add("chat-header");

        messages.setPadding(new Insets(16, 14, 8, 14));
        scroll.getStyleClass().add("chat-scroll");
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setPannable(true);
        VBox.setVgrow(scroll, Priority.ALWAYS);
        messages.heightProperty().addListener((observable, old, now) -> scroll.setVvalue(1.0));

        options.getStyleClass().add("chat-options");
        options.setPadding(new Insets(4, 14, 10, 14));

        input.setPromptText("Bir şey yazın…");
        input.getStyleClass().add("chat-input");
        HBox.setHgrow(input, Priority.ALWAYS);
        input.setOnAction(event -> sendTyped());
        Button send = new Button("Gönder");
        send.getStyleClass().add("chat-send");
        send.setOnAction(event -> sendTyped());
        HBox inputRow = new HBox(8, input, send);
        inputRow.getStyleClass().add("chat-input-row");
        inputRow.setAlignment(Pos.CENTER);

        panel.getChildren().addAll(header, scroll, options, inputRow);
    }

    private void toggle() {
        boolean show = !panel.isVisible();
        if (show) {
            panel.setVisible(true);
            panel.setManaged(true);
            panel.setOpacity(0);
            panel.setTranslateY(16);
            FadeTransition fade = new FadeTransition(Duration.millis(200), panel);
            fade.setToValue(1);
            TranslateTransition slide = new TranslateTransition(Duration.millis(220), panel);
            slide.setToY(0);
            fade.play();
            slide.play();
            if (!started) {
                started = true;
                present(engine.start());
            }
            input.requestFocus();
        } else {
            FadeTransition fade = new FadeTransition(Duration.millis(150), panel);
            fade.setToValue(0);
            fade.setOnFinished(event -> {
                panel.setVisible(false);
                panel.setManaged(false);
            });
            fade.play();
        }
    }

    private void sendTyped() {
        String text = input.getText();
        if (text == null || text.isBlank()) {
            return;
        }
        input.clear();
        addBubble(text.strip(), true);
        reply(() -> engine.ask(text));
    }

    private void choose(ChatBotEngine.Option option) {
        addBubble(option.label(), true);
        reply(() -> engine.select(option.target()));
    }

    /** Kısa bir "yazıyor" beklemesinin ardından yanıtı gösterir. */
    private void reply(java.util.function.Supplier<ChatBotEngine.Reply> supplier) {
        options.getChildren().clear();
        PauseTransition typing = new PauseTransition(Duration.millis(380));
        typing.setOnFinished(event -> present(supplier.get()));
        typing.play();
    }

    private void present(ChatBotEngine.Reply reply) {
        options.getChildren().clear();
        for (String message : reply.messages()) {
            addBubble(message, false);
        }
        switch (reply.action()) {
            case OPEN_CATALOG -> {
                openCatalog.run();
                showOptions(reply.options());
            }
            case RECOMMEND -> AsyncTasks.run(() -> findBooks(reply.keywords()), books -> {
                addBubble(describe(books), false);
                showOptions(reply.options());
            }, error -> {
                addBubble("Kitapları getirirken bir sorun oluştu: " + UiErrors.messageFor(error), false);
                showOptions(reply.options());
            });
            case STATS -> AsyncTasks.run(() -> context.dashboardService().getStats(), stats -> {
                addBubble("Güncel durum:\n"
                        + "• " + stats.books() + " kitap, " + stats.copies() + " nüsha (" + stats.availableCopies() + " rafta)\n"
                        + "• " + stats.members() + " üye\n"
                        + "• " + stats.activeLoans() + " aktif ödünç, " + stats.overdueLoans() + " gecikmiş", false);
                showOptions(reply.options());
            }, error -> {
                addBubble("Bu bilgiyi getiremedim: " + UiErrors.messageFor(error), false);
                showOptions(reply.options());
            });
            case SEARCH -> AsyncTasks.run(() -> searchBooks(reply.keywords().get(0)), books -> {
                addBubble(describeSearch(books), false);
                showOptions(reply.options());
            }, error -> {
                addBubble("Arama yapılamadı: " + UiErrors.messageFor(error), false);
                showOptions(reply.options());
            });
            default -> showOptions(reply.options());
        }
    }

    private List<BookRecommender.Candidate> searchBooks(String term) {
        List<BookRecommender.Candidate> all = context.bookService().listAll().stream()
                .map(ChatBotView::toCandidate)
                .toList();
        return BookRecommender.search(all, term, SUGGESTIONS + 2);
    }

    private static String describeSearch(List<BookRecommender.Candidate> books) {
        if (books.isEmpty()) {
            return "Katalogda eşleşen kitap bulamadım. Yazımı değiştirip tekrar deneyebilirsiniz.";
        }
        return "Katalogda şunları buldum:\n" + books.stream()
                .map(book -> "• " + book.title() + " — " + book.authors())
                .collect(Collectors.joining("\n"));
    }

    private List<BookRecommender.Candidate> findBooks(List<String> keywords) {
        List<BookRecommender.Candidate> all = context.bookService().listAll().stream()
                .map(ChatBotView::toCandidate)
                .toList();
        return BookRecommender.pick(all, keywords, SUGGESTIONS, random);
    }

    private static BookRecommender.Candidate toCandidate(Book book) {
        String authors = book.getAuthors().stream().map(Author::getFullName).collect(Collectors.joining(", "));
        List<String> categories = book.getCategories().stream().map(Category::getName).toList();
        return new BookRecommender.Candidate(book.getTitle(), authors, categories);
    }

    private static String describe(List<BookRecommender.Candidate> books) {
        if (books.isEmpty()) {
            return "Bu türde şu an kitap bulamadım. Başka bir tür deneyebilir veya demo verilerini yüklediğinizden emin olabilirsiniz.";
        }
        return "Size şunları öneririm:\n" + books.stream()
                .map(book -> "• " + book.title() + " — " + book.authors())
                .collect(Collectors.joining("\n"));
    }

    private void showOptions(List<ChatBotEngine.Option> list) {
        options.getChildren().clear();
        for (ChatBotEngine.Option option : list) {
            Button chip = new Button(option.label());
            chip.getStyleClass().add("chat-chip");
            chip.setOnAction(event -> choose(option));
            options.getChildren().add(chip);
        }
    }

    private void addBubble(String text, boolean user) {
        Label bubble = new Label(text);
        bubble.setWrapText(true);
        bubble.setMaxWidth(270);
        bubble.getStyleClass().add(user ? "chat-bubble-user" : "chat-bubble-bot");
        HBox row = new HBox(bubble);
        row.setAlignment(user ? Pos.CENTER_RIGHT : Pos.CENTER_LEFT);
        row.setOpacity(0);
        messages.getChildren().add(row);
        FadeTransition fade = new FadeTransition(Duration.millis(220), row);
        fade.setToValue(1);
        fade.play();
    }
}
