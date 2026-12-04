package com.library.ui;

import com.library.config.AppContext;
import com.library.domain.enums.Role;
import com.library.security.AuthenticatedUser;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.CheckMenuItem;
import javafx.scene.control.Label;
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
    private Label staffCaption;
    @FXML
    private Label pageTitle;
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

        boolean staff = user.isStaff();
        boolean admin = user.role() == Role.ADMIN;
        setVisible(loansNav, staff);
        setVisible(membersNav, staff);
        setVisible(staffCaption, staff);
        setVisible(usersNav, admin);

        // Seçili düğmenin tekrar tıklanıp seçimin kalkmasını engeller.
        navGroup.selectedToggleProperty().addListener((observable, previous, current) -> {
            if (current == null && previous != null) {
                previous.setSelected(true);
            }
        });
        dashboardNav.setSelected(true);
        show("Ana Sayfa", "/fxml/dashboard.fxml");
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
    private void onChangePassword() {
        ChangePasswordDialog.show(context);
    }

    @FXML
    private void onLogout() {
        context.authService().logout();
        navigator.showLogin();
    }

    private void show(String title, String fxmlPath) {
        pageTitle.setText(title);
        Node view = navigator.loadView(fxmlPath);
        contentHost.getChildren().setAll(view);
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
