package com.github.vpicariello.view.content.classroom;

import com.github.vpicariello.model.classroom.Building;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.ListCell;
import javafx.scene.control.TextField;
import javafx.scene.control.TextFormatter;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import org.jetbrains.annotations.NotNull;
import org.kordamp.ikonli.feather.Feather;
import org.kordamp.ikonli.javafx.FontIcon;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * Top search, filter, and action bar of the Classrooms section (UC1, UC4, FI1.11-FI1.17).
 *
 * Provides text search by classroom code or name, optional filtering by campus
 * building and minimum seat capacity, a reset action, and the primary button to
 * register a new classroom.
 *
 * @author Francesco
 */
public class ClassroomToolbar extends HBox {

    private final TextField searchField;
    private final ComboBox<Building> buildingFilter;
    private final TextField minCapacityField;
    private final Button clearFiltersButton;
    private final Button addButton;

    /**
     * Creates the toolbar for the Classrooms section.
     */
    public ClassroomToolbar() {
        super(10);
        setAlignment(Pos.CENTER_LEFT);
        getStyleClass().add("classroom-toolbar");

        // Search input with leading Feather icon
        FontIcon searchIcon = new FontIcon(Feather.FTH_SEARCH);
        searchIcon.getStyleClass().add("classroom-search-icon");

        this.searchField = new TextField();
        searchField.setPromptText("Cerca per codice o nome...");
        searchField.setPrefWidth(240);
        searchField.getStyleClass().add("classroom-search-input");

        HBox searchBox = new HBox(8, searchIcon, searchField);
        searchBox.setAlignment(Pos.CENTER_LEFT);
        searchBox.getStyleClass().add("classroom-search-box");

        // Building filter (null represents "all buildings"; populated from active classrooms, FI1.14)
        this.buildingFilter = new ComboBox<>();
        buildingFilter.getItems().add(null);
        buildingFilter.setValue(null);
        buildingFilter.setPrefWidth(165);
        buildingFilter.getStyleClass().add("classroom-filter-combo");
        buildingFilter.setButtonCell(createBuildingCell());
        buildingFilter.setCellFactory(listView -> createBuildingCell());

        // Minimum capacity numeric filter
        this.minCapacityField = new TextField();
        minCapacityField.setPromptText("Capienza min.");
        minCapacityField.setPrefWidth(120);
        minCapacityField.getStyleClass().add("classroom-filter-field");
        minCapacityField.setTextFormatter(new TextFormatter<>(change ->
                change.getControlNewText().matches("\\d{0,5}") ? change : null
        ));

        // Reset filters button
        FontIcon clearIcon = new FontIcon(Feather.FTH_X);
        this.clearFiltersButton = new Button("Pulisci", clearIcon);
        clearFiltersButton.getStyleClass().add("classroom-secondary-button");
        clearFiltersButton.setMinWidth(Region.USE_PREF_SIZE);

        // Push primary action button to the right edge
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        // Primary add classroom button
        FontIcon addIcon = new FontIcon(Feather.FTH_PLUS);
        this.addButton = new Button("Nuova aula", addIcon);
        addButton.getStyleClass().add("classroom-add-button");
        addButton.setMinWidth(Region.USE_PREF_SIZE);

        getChildren().addAll(
                searchBox,
                buildingFilter,
                minCapacityField,
                clearFiltersButton,
                spacer,
                addButton
        );
    }

    private ListCell<Building> createBuildingCell() {
        return new ListCell<Building>() {
            @Override
            protected void updateItem(Building item, boolean empty) {
                super.updateItem(item, empty);
                if (empty) {
                    setText(null);
                } else if (item == null) {
                    setText("Tutti gli edifici");
                } else {
                    setText("Edificio " + item.name());
                }
            }
        };
    }

    /**
     * Updates the selectable buildings in the filter combo box (FI1.14).
     * <p>
     * Preserves the current selection when still present among {@code buildings};
     * otherwise resets the filter to all buildings ({@code null}).
     *
     * @param buildings Active buildings to display after the "all buildings" option.
     */
    public void setAvailableBuildings(@NotNull Collection<Building> buildings) {
        List<Building> expected = new ArrayList<>(buildings.size() + 1);
        expected.add(null);
        expected.addAll(buildings);

        if (buildingFilter.getItems().equals(expected)) {
            return;
        }

        Building current = buildingFilter.getValue();
        buildingFilter.getItems().setAll(expected);
        buildingFilter.setValue((current != null && buildings.contains(current)) ? current : null);
    }

    /**
     * Resets all search and filter controls to their default unfiltered state (FI1.17).
     */
    public void resetFilters() {
        searchField.clear();
        buildingFilter.setValue(null);
        minCapacityField.clear();
    }

    /**
     * Returns the search text field for code or name filtering.
     *
     * @return Non-null search {@code TextField}.
     */
    public @NotNull TextField getSearchField() {
        return searchField;
    }

    /**
     * Returns the building filter combo box ({@code null} means all buildings).
     *
     * @return Non-null building {@code ComboBox}.
     */
    public @NotNull ComboBox<Building> getBuildingFilter() {
        return buildingFilter;
    }

    /**
     * Returns the minimum capacity filter field.
     *
     * @return Non-null minimum capacity {@code TextField}.
     */
    public @NotNull TextField getMinCapacityField() {
        return minCapacityField;
    }

    /**
     * Returns the button that clears search text and active filters.
     *
     * @return Non-null clear {@code Button}.
     */
    public @NotNull Button getClearFiltersButton() {
        return clearFiltersButton;
    }

    /**
     * Returns the primary button that opens the new classroom dialog.
     *
     * @return Non-null add {@code Button}.
     */
    public @NotNull Button getAddButton() {
        return addButton;
    }
}
