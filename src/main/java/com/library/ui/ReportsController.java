package com.library.ui;

import com.library.config.AppContext;
import com.library.domain.model.Loan;
import com.library.domain.model.Member;
import com.library.domain.enums.LoanStatus;
import javafx.fxml.FXML;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.layout.VBox;

import java.time.LocalDate;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/**
 * Raporlar ekranı (yalnızca personel): son altı ayın ödünç sayıları ve en aktif üyeler.
 */
public final class ReportsController {

    private static final int MONTHS = 6;
    private static final int TOP_MEMBERS = 8;

    private final AppContext context;

    @FXML
    private BarChart<String, Number> monthlyChart;
    @FXML
    private VBox topMembersBox;
    @FXML
    private Label messageLabel;
    @FXML
    private ProgressIndicator progress;

    /**
     * @param context   uygulama bağlamı
     * @param navigator ekran yöneticisi (kullanılmaz; fabrika sözleşmesi gereği alınır)
     */
    public ReportsController(AppContext context, Navigator navigator) {
        this.context = Objects.requireNonNull(context, "context");
    }

    @FXML
    private void initialize() {
        progress.setVisible(true);
        progress.setManaged(true);
        AsyncTasks.run(this::collect, this::render, error -> {
            progress.setVisible(false);
            progress.setManaged(false);
            messageLabel.setText(UiErrors.messageFor(error));
        });
    }

    private Report collect() {
        List<Loan> loans = new ArrayList<>(context.loanService().listByStatus(LoanStatus.ACTIVE));
        loans.addAll(context.loanService().listByStatus(LoanStatus.RETURNED));
        Map<Long, String> names = new HashMap<>();
        for (Member member : context.memberService().listAll()) {
            names.put(member.getId(), member.getFullName());
        }
        List<LocalDate> dates = loans.stream().map(Loan::getLoanDate).toList();
        List<MonthlyLoanCounts.Entry> months = MonthlyLoanCounts.lastMonths(dates, MONTHS, LocalDate.now());
        List<MonthlyLoanCounts.Ranked> top = MonthlyLoanCounts.top(loans,
                loan -> names.get(loan.getMemberId()), TOP_MEMBERS);
        return new Report(months, top);
    }

    private void render(Report report) {
        progress.setVisible(false);
        progress.setManaged(false);
        XYChart.Series<String, Number> series = new XYChart.Series<>();
        Locale tr = Locale.forLanguageTag("tr-TR");
        for (MonthlyLoanCounts.Entry entry : report.months()) {
            String label = entry.month().getMonth().getDisplayName(TextStyle.SHORT, tr)
                    + " " + String.valueOf(entry.month().getYear()).substring(2);
            series.getData().add(new XYChart.Data<>(label, entry.count()));
        }
        monthlyChart.getData().setAll(List.of(series));

        topMembersBox.getChildren().clear();
        if (report.top().isEmpty()) {
            topMembersBox.getChildren().add(new Label("Henüz ödünç kaydı yok."));
            return;
        }
        int rank = 1;
        for (MonthlyLoanCounts.Ranked ranked : report.top()) {
            Label label = new Label(rank++ + ".  " + ranked.key() + "  —  " + ranked.count() + " ödünç");
            label.setWrapText(true);
            topMembersBox.getChildren().add(label);
        }
    }

    private record Report(List<MonthlyLoanCounts.Entry> months, List<MonthlyLoanCounts.Ranked> top) {
    }
}
