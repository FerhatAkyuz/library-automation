package com.library.ui;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.beans.property.StringProperty;
import javafx.event.ActionEvent;
import javafx.event.EventHandler;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

/**
 * Şifre giriş bileşeni: yazılanı gizler, "Göster" düğmesiyle açığa çıkarır ve Caps Lock açıkken
 * uyarı gösterir. İki alan (gizli ve görünür) aynı metni paylaşır.
 */
public final class PasswordInput extends VBox {

    private final PasswordField hidden = new PasswordField();
    private final TextField visible = new TextField();
    private final ToggleButton toggle = new ToggleButton("Göster");
    private final Label capsWarning = new Label("Caps Lock açık");
    private final Timeline capsPoll;

    public PasswordInput() {
        super(4);
        getStyleClass().add("password-input");

        visible.textProperty().bindBidirectional(hidden.textProperty());
        visible.visibleProperty().bind(toggle.selectedProperty());
        visible.managedProperty().bind(toggle.selectedProperty());
        hidden.visibleProperty().bind(toggle.selectedProperty().not());
        hidden.managedProperty().bind(toggle.selectedProperty().not());
        toggle.selectedProperty().addListener((observable, was, now) -> toggle.setText(now ? "Gizle" : "Göster"));
        toggle.getStyleClass().add("eye-button");
        toggle.setFocusTraversable(false);

        StackPane field = new StackPane(hidden, visible, toggle);
        StackPane.setAlignment(toggle, Pos.CENTER_RIGHT);
        StackPane.setMargin(toggle, new javafx.geometry.Insets(0, 6, 0, 0));
        toggle.setMaxWidth(USE_PREF_SIZE);
        hidden.setMaxWidth(Double.MAX_VALUE);
        visible.setMaxWidth(Double.MAX_VALUE);

        capsWarning.getStyleClass().add("caps-warning");
        capsWarning.setVisible(false);
        capsWarning.setManaged(false);

        getChildren().addAll(field, capsWarning);

        // Caps Lock tuşuna basıldığı anda işletim sistemi durumu henüz güncellenmemiş olabilir ve
        // tuş bırakma olayı her zaman gelmez. Bu yüzden alan odaktayken durum kısa aralıklarla
        // yeniden okunur; uyarı kilit kapanınca hemen kaybolur.
        capsPoll = new Timeline(new KeyFrame(Duration.millis(200), event -> refreshCapsWarning()));
        capsPoll.setCycleCount(Timeline.INDEFINITE);

        for (TextField input : new TextField[] {hidden, visible}) {
            input.addEventFilter(KeyEvent.KEY_PRESSED, event -> refreshCapsWarning());
            input.addEventFilter(KeyEvent.KEY_RELEASED, event -> refreshCapsWarning());
            input.focusedProperty().addListener((observable, was, now) -> {
                if (now) {
                    refreshCapsWarning();
                    capsPoll.play();
                } else if (!hidden.isFocused() && !visible.isFocused()) {
                    capsPoll.stop();
                    showCapsWarning(false);
                }
            });
        }
    }

    private void refreshCapsWarning() {
        showCapsWarning(CapsLock.isOn());
    }

    private void showCapsWarning(boolean show) {
        capsWarning.setVisible(show);
        capsWarning.setManaged(show);
    }

    public String getText() {
        return hidden.getText();
    }

    public void setText(String text) {
        hidden.setText(text);
    }

    public void clear() {
        hidden.clear();
    }

    public StringProperty textProperty() {
        return hidden.textProperty();
    }

    public String getPromptText() {
        return hidden.getPromptText();
    }

    public void setPromptText(String prompt) {
        hidden.setPromptText(prompt);
        visible.setPromptText(prompt);
    }

    /** Odağı o an görünen alana verir. */
    public void focusField() {
        (toggle.isSelected() ? visible : hidden).requestFocus();
    }

    /** Enter tuşuna basıldığında çalışacak işlem. */
    public void setOnAction(EventHandler<ActionEvent> handler) {
        hidden.setOnAction(handler);
        visible.setOnAction(handler);
    }
}
