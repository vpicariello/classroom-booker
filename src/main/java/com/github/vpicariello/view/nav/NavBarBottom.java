package com.github.vpicariello.view.nav;

import javafx.scene.control.Button;
import javafx.scene.control.ContentDisplay;
import javafx.scene.layout.HBox;
import org.kordamp.ikonli.feather.Feather;
import org.kordamp.ikonli.javafx.FontIcon;

public class NavBarBottom extends HBox {

    private final Button settingsButton;
    private final Button infoButton;

    public NavBarBottom() {
        this.settingsButton = createBottomButton(Feather.FTH_SETTINGS);
        this.infoButton = createBottomButton(Feather.FTH_INFO);

        setSpacing(8);
        getChildren().addAll(settingsButton, infoButton);
    }

    private Button createBottomButton(Feather icon) {
        Button button = new Button("", new FontIcon(icon));
        button.setContentDisplay(ContentDisplay.GRAPHIC_ONLY);
        button.getStyleClass().add("navbar-button-bottom");

        return button;
    }

    public Button getSettingsButton() {
        return settingsButton;
    }

    public Button getInfoButton() {
        return infoButton;
    }

}
