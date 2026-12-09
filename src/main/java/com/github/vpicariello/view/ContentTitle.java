package com.github.vpicariello.view;

import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;

/**
 * Shows the name of the content based on what is selected on the navbar
 */
public class ContentTitle extends HBox {

    private final Label label;

    public ContentTitle() {
        this.label = new Label("Prenotazioni");
        setAlignment(Pos.CENTER_LEFT);

        getStyleClass().add("root-pane-title");
        getChildren().add(label);
    }

    public Label getLabel() {
        return label;
    }
}
