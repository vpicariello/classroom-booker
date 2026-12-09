package com.github.vpicariello.view;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import org.kordamp.ikonli.feather.Feather;
import org.kordamp.ikonli.javafx.FontIcon;

public class Logo extends HBox {

    public Logo() {
        FontIcon icon = new FontIcon(Feather.FTH_CHECK_SQUARE);
        icon.setIconSize(32);
        HBox.setMargin(icon, new Insets(0, 5, 0, 0));

        Label label = new Label("ClassroomBooker");

        label.setMinWidth(Region.USE_PREF_SIZE);
        label.setPrefWidth(Region.USE_COMPUTED_SIZE);
        label.setMaxWidth(Region.USE_PREF_SIZE);
        label.setMinHeight(Region.USE_PREF_SIZE);
        label.setMaxHeight(Region.USE_PREF_SIZE);

        getChildren().addAll(icon, label);
        setAlignment(Pos.CENTER);

        // Do not wrap logo
        setMinWidth(Region.USE_PREF_SIZE);
        setMaxWidth(Double.MAX_VALUE);
        getStyleClass().add("logo");
    }
}