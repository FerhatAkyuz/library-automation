package com.library.ui;

import com.library.config.AppContext;
import com.library.domain.model.Book;
import com.library.domain.model.BookCopy;
import com.library.domain.model.Loan;
import com.library.dto.DashboardStats;
import com.library.security.AuthenticatedUser;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.shape.Rectangle;
import javafx.scene.layout.VBox;
import javafx.geometry.Pos;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/**
 * Ana sayfa: kütüphanenin özet sayılarını kartlar halinde gösterir. İstatistikler yalnızca
 * personel içindir; normal üyelere kısa bir karşılama metni gösterilir.
 */
public final class DashboardController {

    private final AppContext context;
    private final Navigator navigator;

    @FXML
    private Label greetingLabel;
    @FXML
    private Label subtitleLabel;
    @FXML
    private Label errorLabel;
    @FXML
    private StackPane hero;
    @FXML
    private javafx.scene.control.Button suggestButton;
    @FXML
    private ImageView heroImage;
    @FXML
    private GridPane statsGrid;
    @FXML
    private Label booksValue;
    @FXML
    private Label copiesValue;
    @FXML
    private Label availableValue;
    @FXML
    private Label membersValue;
    @FXML
    private Label activeValue;
    @FXML
    private Label overdueValue;
    @FXML
    private VBox categoryBars;
    @FXML
    private VBox overduePanel;
    @FXML
    private VBox overdueList;
    @FXML
    private VBox dueSoonList;

    private static final int MAX_CATEGORIES = 8;
    private static final int MAX_OVERDUE_ROWS = 6;
    private static final int DUE_SOON_DAYS = 3;
    private static final int MAX_DUE_SOON_ROWS = 5;

    /** Oturum başına bir kez gecikme bildirimi göstermek için son bildirilen kullanıcı. */
    private static String notifiedUser;

    /** Ana sayfa için arka planda toplanan tüm veri. */
    private record Snapshot(DashboardStats stats, List<CategoryDistribution.Entry> categories,
                            List<OverdueItem> overdue, List<DueItem> dueSoon) {
    }

    private record DueItem(String member, String book, String remaining) {
    }

    private record OverdueItem(String member, String book, long daysLate) {
    }

    public DashboardController(AppContext context, Navigator navigator) {
        this.context = Objects.requireNonNull(context, "context");
        this.navigator = Objects.requireNonNull(navigator, "navigator");
    }

    @FXML
    private void initialize() {
        AuthenticatedUser user = context.sessionContext().requireCurrent();
        greetingLabel.setText("MERHABA, " + user.fullName().toUpperCase(java.util.Locale.forLanguageTag("tr")));
        setUpHero();
        errorLabel.setVisible(false);
        errorLabel.setManaged(false);

        boolean staff = user.isStaff();
        if (!staff) {
            subtitleLabel.setText("Bugün ne okumak istersiniz? Katalogdan kitapları inceleyebilirsiniz.");
            statsGrid.setVisible(false);
            statsGrid.setManaged(false);
            overduePanel.setVisible(false);
            overduePanel.setManaged(false);
        } else {
            subtitleLabel.setText("Kütüphanenin bugünkü durumu aşağıda; yeni bir ödünç işlemi için hazırız.");
        }
        AsyncTasks.run(() -> collect(staff), this::show, this::showError);
    }

    private Snapshot collect(boolean staff) {
        List<CategoryDistribution.Entry> categories =
                CategoryDistribution.top(context.bookService().listAll(), MAX_CATEGORIES);
        if (!staff) {
            return new Snapshot(null, categories, List.of(), List.of());
        }
        LocalDate today = LocalDate.now();
        List<Loan> overdueLoans = context.loanService().listOverdue(today).stream()
                .sorted(Comparator.comparing(Loan::getDueDate))
                .limit(MAX_OVERDUE_ROWS)
                .toList();
        List<OverdueItem> items = overdueLoans.stream().map(loan -> {
            var member = context.memberService().getById(loan.getMemberId());
            BookCopy copy = context.bookCopyService().getById(loan.getCopyId());
            Book book = context.bookService().getById(copy.getBookId());
            return new OverdueItem(member.getFullName(), book.getTitle(),
                    ChronoUnit.DAYS.between(loan.getDueDate(), today));
        }).toList();
        List<DueItem> dueItems = DueSoon.within(
                        context.loanService().listByStatus(com.library.domain.enums.LoanStatus.ACTIVE),
                        today, DUE_SOON_DAYS).stream()
                .limit(MAX_DUE_SOON_ROWS)
                .map(loan -> {
                    var member = context.memberService().getById(loan.getMemberId());
                    BookCopy copy = context.bookCopyService().getById(loan.getCopyId());
                    Book book = context.bookService().getById(copy.getBookId());
                    return new DueItem(member.getFullName(), book.getTitle(),
                            DueSoon.remainingText(loan.getDueDate(), today));
                }).toList();
        return new Snapshot(context.dashboardService().getStats(), categories, items, dueItems);
    }

    private void show(Snapshot snapshot) {
        if (snapshot.stats() != null) {
            showStats(snapshot.stats());
        }
        showCategories(snapshot.categories());
        showOverdue(snapshot.overdue());
        showDueSoon(snapshot.dueSoon());
        notifyOverdueOnce(snapshot.stats());
    }

    /** Personel girişinde, oturum başına bir kez, geciken iade sayısını kısa bir bildirimle söyler. */
    private void notifyOverdueOnce(DashboardStats stats) {
        if (stats == null || stats.overdueLoans() <= 0 || hero.getScene() == null) {
            return;
        }
        String user = context.sessionContext().requireCurrent().username();
        if (user.equals(notifiedUser)) {
            return;
        }
        notifiedUser = user;
        Toast.show(hero.getScene(), stats.overdueLoans() + " geciken iade var. Ana sayfadan ayrıntılara bakabilirsiniz.");
    }

    private void showDueSoon(List<DueItem> items) {
        dueSoonList.getChildren().clear();
        if (items.isEmpty()) {
            Label none = new Label("Önümüzdeki " + DUE_SOON_DAYS + " gün içinde teslim edilecek kitap yok.");
            none.getStyleClass().add("muted");
            none.setWrapText(true);
            dueSoonList.getChildren().add(none);
            return;
        }
        for (DueItem item : items) {
            Label title = new Label(item.book());
            title.getStyleClass().add("overdue-title");
            title.setWrapText(true);
            Label who = new Label(item.member());
            who.getStyleClass().add("muted");
            VBox text = new VBox(2, title, who);
            HBox.setHgrow(text, Priority.ALWAYS);
            Label remaining = new Label(item.remaining());
            remaining.getStyleClass().add("due-soon-days");
            HBox row = new HBox(10, text, remaining);
            row.setAlignment(Pos.CENTER_LEFT);
            row.getStyleClass().add("overdue-row");
            dueSoonList.getChildren().add(row);
        }
    }

    private void showCategories(List<CategoryDistribution.Entry> entries) {
        categoryBars.getChildren().clear();
        if (entries.isEmpty()) {
            Label empty = new Label("Henüz kategorili kitap yok.");
            empty.getStyleClass().add("muted");
            categoryBars.getChildren().add(empty);
            return;
        }
        long max = entries.get(0).count();
        for (CategoryDistribution.Entry entry : entries) {
            Label name = new Label(entry.name());
            name.getStyleClass().add("bar-caption");
            Region spacer = new Region();
            HBox.setHgrow(spacer, Priority.ALWAYS);
            Label count = new Label(String.valueOf(entry.count()));
            count.getStyleClass().add("bar-count");
            HBox caption = new HBox(name, spacer, count);

            Region fill = new Region();
            fill.getStyleClass().add("bar-fill");
            StackPane track = new StackPane(fill);
            track.getStyleClass().add("bar-track");
            StackPane.setAlignment(fill, Pos.CENTER_LEFT);
            fill.maxWidthProperty().bind(track.widthProperty().multiply((double) entry.count() / max));
            fill.prefWidthProperty().bind(track.widthProperty().multiply((double) entry.count() / max));
            categoryBars.getChildren().add(new VBox(4, caption, track));
        }
    }

    private void showOverdue(List<OverdueItem> items) {
        overdueList.getChildren().clear();
        if (items.isEmpty()) {
            Label none = new Label("Geciken iade yok.");
            none.getStyleClass().add("muted");
            overdueList.getChildren().add(none);
            return;
        }
        for (OverdueItem item : items) {
            Label title = new Label(item.book());
            title.getStyleClass().add("overdue-title");
            title.setWrapText(true);
            Label who = new Label(item.member());
            who.getStyleClass().add("muted");
            VBox text = new VBox(2, title, who);
            HBox.setHgrow(text, Priority.ALWAYS);
            Label days = new Label(item.daysLate() + " gün");
            days.getStyleClass().add("overdue-days");
            HBox row = new HBox(10, text, days);
            row.setAlignment(Pos.CENTER_LEFT);
            row.getStyleClass().add("overdue-row");
            overdueList.getChildren().add(row);
        }
    }

    private void showStats(DashboardStats stats) {
        booksValue.setText(String.valueOf(stats.books()));
        copiesValue.setText(String.valueOf(stats.copies()));
        availableValue.setText(String.valueOf(stats.availableCopies()));
        membersValue.setText(String.valueOf(stats.members()));
        activeValue.setText(String.valueOf(stats.activeLoans()));
        overdueValue.setText(String.valueOf(stats.overdueLoans()));
        if (stats.overdueLoans() > 0) {
            overdueValue.getStyleClass().add("stat-value-danger");
        }
    }

    /** Karşılama bandı: arka plan görseli bandı kaplar (ortadan kırpılır). */
    private void setUpHero() {
        var stream = getClass().getResourceAsStream("/images/hero-library.jpg");
        if (stream != null) {
            heroImage.setImage(new Image(stream));
            heroImage.setPreserveRatio(true);
            heroImage.setSmooth(true);
            heroImage.fitWidthProperty().bind(hero.widthProperty());
        }
        Rectangle clip = new Rectangle();
        clip.widthProperty().bind(hero.widthProperty());
        clip.heightProperty().bind(hero.heightProperty());
        hero.setClip(clip);
    }

    /** Rafta nüshası bulunan rastgele bir kitap seçip ayrıntılarını gösterir. */
    @FXML
    private void onSuggest() {
        suggestButton.setDisable(true);
        AsyncTasks.run(this::pickRandomAvailableBook, bookId -> {
            suggestButton.setDisable(false);
            if (bookId == null) {
                Dialogs.info("Şu an önerecek müsait bir kitap bulunamadı.");
            } else {
                BookDetailDialog.show(hero.getScene().getWindow(), context, bookId);
            }
        }, error -> {
            suggestButton.setDisable(false);
            showError(error);
        });
    }

    private Long pickRandomAvailableBook() {
        List<Book> books = new java.util.ArrayList<>(context.bookService().listAll());
        java.util.Collections.shuffle(books);
        for (Book book : books.stream().limit(40).toList()) {
            if (context.bookCopyService().countAvailable(book.getId()) > 0) {
                return book.getId();
            }
        }
        return null;
    }

    @FXML
    private void onExplore() {
        navigator.openCatalog();
    }

    private void showError(Throwable error) {
        errorLabel.setText(UiErrors.messageFor(error));
        errorLabel.setVisible(true);
        errorLabel.setManaged(true);
    }
}
