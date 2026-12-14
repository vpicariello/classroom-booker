package com.github.vpicariello.view.content.professor;

import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;

import org.kordamp.ikonli.feather.Feather;
import org.kordamp.ikonli.javafx.FontIcon;

/**
 * @author Michele
 * Top search and action bar of the Professors section.
 */
public class ProfessorToolbar extends HBox {
    private final TextField searchField;
    private final Button clearSearchButton;
    private final Button addButton;

    public ProfessorToolbar() {
        super(10);
        setAlignment(Pos.CENTER_LEFT);

        FontIcon searchIcon = new FontIcon(Feather.FTH_SEARCH);
        searchIcon.getStyleClass().add("professor-search-icon");

        this.searchField = new TextField();
        searchField.setPromptText("Cerca per nome, cognome o email...");
        searchField.setPrefWidth(280);
        searchField.getStyleClass().add("professor-search-input");
        HBox.setHgrow(searchField, Priority.ALWAYS);

        HBox searchBox = new HBox(8, searchIcon, searchField);
        searchBox.setAlignment(Pos.CENTER_LEFT);
        searchBox.getStyleClass().add("professor-search-box");

        this.clearSearchButton = new Button("Pulisci", new FontIcon(Feather.FTH_X));
        clearSearchButton.getStyleClass().add("professor-toolbar-button");
        clearSearchButton.setMinWidth(Region.USE_PREF_SIZE);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        this.addButton = new Button("Nuovo docente", new FontIcon(Feather.FTH_PLUS));
        addButton.getStyleClass().add("professor-add-button");
        addButton.setMinWidth(Region.USE_PREF_SIZE);

        getChildren().addAll(searchBox, clearSearchButton, spacer, addButton);
    }

    public TextField getSearchField() {
        return searchField;
    }
    public Button getClearSearchButton() {
        return clearSearchButton;
    }
    public Button getAddButton() {
        return addButton;
    }
}

