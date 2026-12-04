package com.library.ui;

import com.library.config.AppContext;
import com.library.dto.DashboardStats;
import com.library.security.AuthenticatedUser;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.layout.GridPane;

import java.util.Objects;

/**
 * Ana sayfa: kütüphanenin özet sayılarını kartlar halinde gösterir. İstatistikler yalnızca
 * personel içindir; normal üyelere kısa bir karşılama metni gösterilir.
 */
public final class DashboardController {

    private final AppContext context;

    @FXML
    private Label greetingLabel;
    @FXML
    private Label subtitleLabel;
    @FXML
    private Label errorLabel;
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

    public DashboardController(AppContext context, Navigator navigator) {
        this.context = Objects.requireNonNull(context, "context");
        Objects.requireNonNull(navigator, "navigator");
    }

    @FXML
    private void initialize() {
        AuthenticatedUser user = context.sessionContext().requireCurrent();
        greetingLabel.setText("Merhaba, " + user.fullName());
        errorLabel.setVisible(false);
        errorLabel.setManaged(false);

        if (!user.isStaff()) {
            subtitleLabel.setText("Katalog sekmesinden kitapları inceleyebilirsiniz.");
            statsGrid.setVisible(false);
            statsGrid.setManaged(false);
            return;
        }
        subtitleLabel.setText("Kütüphanenin bugünkü durumu");
        AsyncTasks.run(() -> context.dashboardService().getStats(), this::show, this::showError);
    }

    private void show(DashboardStats stats) {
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

    private void showError(Throwable error) {
        errorLabel.setText(UiErrors.messageFor(error));
        errorLabel.setVisible(true);
        errorLabel.setManaged(true);
    }
}
