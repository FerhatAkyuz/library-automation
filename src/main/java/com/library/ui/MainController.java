package com.library.ui;

import com.library.config.AppContext;
import com.library.domain.enums.Role;
import com.library.security.AuthenticatedUser;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.CheckMenuItem;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCodeCombination;
import javafx.scene.input.KeyCombination;
import javafx.scene.control.MenuButton;
import javafx.scene.control.Toggle;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.StackPane;

import java.util.Objects;

/**
 * Ana pencere kabuğu: sol kenar çubuğu (gezinme), üst başlık (sayfa adı, kullanıcı menüsü) ve
 * ekranların değiştirildiği içerik alanı. Ekranlar her seçildiğinde yeniden yüklenir; böylece her
 * zaman güncel veriyi gösterir. Menü öğeleri role göre gizlenir (asıl yetki denetimi servis katmanındadır).
 */
public final class MainController {

    private final AppContext context;
    private final Navigator navigator;
    private static final javafx.util.Duration IDLE_TIMEOUT = javafx.util.Duration.minutes(15);

    private static final double NAV_OFFSET = 100;

    private Runnable currentView = () -> { };
    private CommandPalette palette;
    private IdleMonitor idleMonitor;

    @FXML
    private ToggleGroup navGroup;
    @FXML
    private ToggleButton dashboardNav;
    @FXML
    private ToggleButton catalogNav;
    @FXML
    private ToggleButton loansNav;
    @FXML
    private ToggleButton membersNav;
    @FXML
    private ToggleButton usersNav;
    @FXML
    private ToggleButton reportsNav;
    @FXML
    private MenuButton userMenu;
    @FXML
    private StackPane contentHost;
    @FXML
    private CheckMenuItem darkThemeItem;

    public MainController(AppContext context, Navigator navigator) {
        this.context = Objects.requireNonNull(context, "context");
        this.navigator = Objects.requireNonNull(navigator, "navigator");
    }

    @FXML
    private void initialize() {
        AuthenticatedUser user = context.sessionContext().requireCurrent();
        darkThemeItem.setSelected(UiPreferences.isDark());
        userMenu.setText(user.fullName() + " · " + user.role().getDisplayName());
        javafx.scene.layout.StackPane avatar = new javafx.scene.layout.StackPane(
                new javafx.scene.control.Label(Initials.of(user.fullName())));
        avatar.getStyleClass().add("topbar-avatar");
        userMenu.setGraphic(avatar);

        boolean staff = user.isStaff();
        boolean admin = user.role() == Role.ADMIN;
        setVisible(loansNav, staff);
        setVisible(membersNav, staff);
        setVisible(usersNav, admin);
        setVisible(reportsNav, staff);

        // Seçili düğmenin tekrar tıklanıp seçimin kalkmasını engeller.
        navGroup.selectedToggleProperty().addListener((observable, previous, current) -> {
            if (current == null && previous != null) {
                previous.setSelected(true);
            }
        });
        navigator.setCatalogOpener(() -> {
            catalogNav.setSelected(true);
            onShowCatalog();
        });
        dashboardNav.setSelected(true);
        show("Ana Sayfa", "/fxml/dashboard.fxml");
        ((javafx.scene.layout.StackPane) contentHost.getParent()).getChildren()
                .add(new ChatBotView(context, navigator::openCatalog));
        setUpPalette(user.isStaff(), user.role() == Role.ADMIN);
        contentHost.sceneProperty().addListener((observable, previous, scene) -> {
            if (scene != null) {
                registerShortcuts(scene);
            }
        });
    }

    /** Klavye kısayolları: Ctrl+1..6 ekran değiştirir, F5 yeniler, Ctrl+F aramaya odaklanır. */
    private void registerShortcuts(javafx.scene.Scene scene) {
        bind(scene, KeyCode.DIGIT1, dashboardNav, this::onShowDashboard);
        bind(scene, KeyCode.DIGIT2, catalogNav, this::onShowCatalog);
        bind(scene, KeyCode.DIGIT3, loansNav, this::onShowLoans);
        bind(scene, KeyCode.DIGIT4, membersNav, this::onShowMembers);
        bind(scene, KeyCode.DIGIT5, usersNav, this::onShowUsers);
        bind(scene, KeyCode.DIGIT6, reportsNav, this::onShowReports);
        idleMonitor = new IdleMonitor(scene, IDLE_TIMEOUT, () -> {
            logout();
            javafx.application.Platform.runLater(() ->
                    Dialogs.info("Uzun süre işlem yapılmadığı için oturumunuz güvenlik amacıyla kapatıldı."));
        });
        scene.getAccelerators().put(new KeyCodeCombination(KeyCode.F5), () -> currentView.run());
        scene.getAccelerators().put(new KeyCodeCombination(KeyCode.K, KeyCombination.CONTROL_DOWN), () -> {
            if (palette != null) {
                if (palette.isOpen()) {
                    palette.close();
                } else {
                    palette.open();
                }
            }
        });
        scene.getAccelerators().put(new KeyCodeCombination(KeyCode.F, KeyCombination.CONTROL_DOWN), () -> {
            Node search = contentHost.lookup("#searchField");
            if (search != null) {
                search.requestFocus();
            }
        });
    }

    private void bind(javafx.scene.Scene scene, KeyCode key, ToggleButton button, Runnable action) {
        scene.getAccelerators().put(new KeyCodeCombination(key, KeyCombination.CONTROL_DOWN), () -> {
            if (button.isManaged()) {
                button.setSelected(true);
                action.run();
            }
        });
    }

    @FXML
    private void onShowDashboard() {
        show("Ana Sayfa", "/fxml/dashboard.fxml");
    }

    @FXML
    private void onShowCatalog() {
        show("Katalog", "/fxml/catalog.fxml");
    }

    @FXML
    private void onShowLoans() {
        show("Ödünç / İade", "/fxml/loans.fxml");
    }

    /** Ctrl+K komut paletini kurar: ekran geçişleri, tema ve çıkış komutları. */
    private void setUpPalette(boolean staff, boolean admin) {
        palette = new CommandPalette(context);
        palette.addCommand("nav:dashboard", "Ana Sayfa", "Ekrana git", () -> goTo(dashboardNav, this::onShowDashboard));
        palette.addCommand("nav:catalog", "Katalog", "Ekrana git", () -> goTo(catalogNav, this::onShowCatalog));
        if (staff) {
            palette.addCommand("nav:loans", "Ödünç / İade", "Ekrana git", () -> goTo(loansNav, this::onShowLoans));
            palette.addCommand("nav:members", "Üyeler", "Ekrana git", () -> goTo(membersNav, this::onShowMembers));
            palette.addCommand("nav:reports", "Raporlar", "Ekrana git", () -> goTo(reportsNav, this::onShowReports));
        }
        if (admin) {
            palette.addCommand("nav:users", "Kullanıcılar", "Ekrana git", () -> goTo(usersNav, this::onShowUsers));
        }
        palette.addCommand("theme", "Koyu temayı aç / kapat", "Görünüm", () -> {
            darkThemeItem.setSelected(!darkThemeItem.isSelected());
            onToggleTheme();
        });
        palette.addCommand("password", "Şifremi değiştir", "Hesap", this::onChangePassword);
        palette.addCommand("logout", "Çıkış yap", "Hesap", this::onLogout);
        ((javafx.scene.layout.StackPane) contentHost.getParent()).getChildren().add(palette);
    }

    private void goTo(ToggleButton button, Runnable action) {
        button.setSelected(true);
        action.run();
    }

    @FXML
    private void onShowReports() {
        show("Raporlar", "/fxml/reports.fxml");
    }

    @FXML
    private void onShowMembers() {
        show("Üyeler", "/fxml/members.fxml");
    }

    @FXML
    private void onShowUsers() {
        show("Kullanıcılar", "/fxml/users.fxml");
    }

    @FXML
    private void onToggleTheme() {
        UiPreferences.setDark(darkThemeItem.isSelected());
        navigator.applyTheme(contentHost.getScene().getRoot());
    }

    @FXML
    private void onAbout() {
        Dialogs.info("""
                Kütüphane Otomasyonu

                Klavye kısayolları
                Ctrl+1 … Ctrl+6   Ekranlar arasında geçiş
                Ctrl+K            Komut paleti (ekran, kitap ara)
                Ctrl+F            Aramaya odaklan
                F5                Ekranı yenile

                Güvenlik: 15 dakika hareketsiz kalınca oturum otomatik kapanır.""");
    }

    @FXML
    private void onChangePassword() {
        if (ChangePasswordDialog.show(context)) {
            Toast.show(contentHost.getScene(), "Şifreniz değiştirildi.");
        }
    }

    @FXML
    private void onLogout() {
        logout();
    }

    private void logout() {
        if (idleMonitor != null) {
            idleMonitor.stop();
            idleMonitor = null;
        }
        context.authService().logout();
        navigator.showLogin();
    }

    private void show(String title, String fxmlPath) {
        currentView = () -> show(title, fxmlPath);
        Node view = navigator.loadView(fxmlPath);
        // Ana sayfa menü çubuğunun altına kadar uzanır; diğer ekranlar çubuğun altından başlar.
        boolean fullBleed = "/fxml/dashboard.fxml".equals(fxmlPath);
        contentHost.setPadding(fullBleed ? javafx.geometry.Insets.EMPTY : new javafx.geometry.Insets(NAV_OFFSET, 0, 0, 0));
        contentHost.getChildren().setAll(view);
        UiEffects.fadeIn(view, 220);
    }

    private static void setVisible(Node node, boolean visible) {
        node.setVisible(visible);
        node.setManaged(visible);
    }

    /** Test ve okunabilirlik için: seçili gezinme düğmesi. */
    Toggle selectedNavigation() {
        return navGroup.getSelectedToggle();
    }
}
