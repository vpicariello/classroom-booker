package com.github.vpicariello.view.content.classroom;

import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.TextField;
import javafx.scene.control.TextFormatter;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import org.jetbrains.annotations.NotNull;

import java.net.URL;
import java.util.Collection;

/**
 * Modal dialog for registering a new classroom (UC1) or editing an existing one (UC2).
 *
 * Follows the visual structure and stylesheet conventions of {@code SettingsDialog}.
 * In edit mode, the classroom code field is disabled to enforce immutability (FI1.6).
 *
 * @author Francesco
 */
public class ClassroomDialog extends Dialog<Void> {

    private static final String STYLE_SHEET_PATH = "/styles/classroom-dialog.css";

    private final TextField idField;
    private final Label idHintLabel;
    private final TextField nameField;
    private final ComboBox<String> buildingCombo;
    private final TextField floorField;
    private final TextField capacityField;
    private final Label errorLabel;
    private final Button saveButton;
    private final Button cancelButton;

    /**
     * Creates a reusable classroom form dialog populated with the selectable building codes.
     *
     * @param availableBuildings Building codes shown in the building selector.
     * @pre {@code availableBuildings != null}.
     */
    public ClassroomDialog(@NotNull Collection<String> availableBuildings) {
        if (availableBuildings == null) {
            throw new IllegalArgumentException("availableBuildings must not be null.");
        }
        URL cssUrl = getClass().getResource(STYLE_SHEET_PATH);
        if (cssUrl != null) {
            getDialogPane().getStylesheets().add(cssUrl.toExternalForm());
        }

        // Configure dialog buttons with Cancel before Save
        ButtonType cancelType = new ButtonType("Annulla", ButtonBar.ButtonData.CANCEL_CLOSE);
        ButtonType saveType = new ButtonType("Salva", ButtonBar.ButtonData.APPLY);
        getDialogPane().getButtonTypes().addAll(cancelType, saveType);

        ButtonBar buttonBar = (ButtonBar) getDialogPane().lookup(".button-bar");
        if (buttonBar != null) {
            buttonBar.setButtonOrder("+CA");
        }

        this.cancelButton = (Button) getDialogPane().lookupButton(cancelType);
        cancelButton.getStyleClass().add("cancel-button");
        ButtonBar.setButtonUniformSize(cancelButton, false);
        cancelButton.setMinWidth(Region.USE_PREF_SIZE);

        this.saveButton = (Button) getDialogPane().lookupButton(saveType);
        saveButton.getStyleClass().add("save-button");
        ButtonBar.setButtonUniformSize(saveButton, false);
        saveButton.setMinWidth(Region.USE_PREF_SIZE);

        // Classroom code field (FI1.3, FI1.6)
        Label idLabel = createFieldLabel("Codice aula");
        this.idField = new TextField();
        idField.setPromptText("Es. F-01");
        idField.getStyleClass().add("form-field");

        this.idHintLabel = new Label("Lettere, cifre e trattini, massimo 20 caratteri.");
        idHintLabel.getStyleClass().add("description");
        idHintLabel.setWrapText(true);
        idHintLabel.setMinHeight(Region.USE_PREF_SIZE);

        // Classroom name field
        Label nameLabel = createFieldLabel("Nome aula");
        this.nameField = new TextField();
        nameField.setPromptText("Es. Aula Magna");
        nameField.getStyleClass().add("form-field");

        // Building, floor, and capacity in a compact row grid
        Label buildingLabel = createFieldLabel("Edificio");
        this.buildingCombo = new ComboBox<>();
        buildingCombo.getItems().addAll(availableBuildings);
        buildingCombo.setMaxWidth(Double.MAX_VALUE);
        buildingCombo.getStyleClass().add("form-combo");
        buildingCombo.setButtonCell(createBuildingCell());
        buildingCombo.setCellFactory(listView -> createBuildingCell());

        Label floorLabel = createFieldLabel("Piano");
        this.floorField = new TextField();
        floorField.setPromptText("Es. 0, 1, -1");
        floorField.getStyleClass().add("form-field");
        floorField.setTextFormatter(new TextFormatter<>(change ->
                change.getControlNewText().matches("-?\\d{0,2}") ? change : null
        ));

        Label capacityLabel = createFieldLabel("Capienza");
        this.capacityField = new TextField();
        capacityField.setPromptText("Es. 80");
        capacityField.getStyleClass().add("form-field");
        capacityField.setTextFormatter(new TextFormatter<>(change ->
                change.getControlNewText().matches("\\d{0,5}") ? change : null
        ));

        GridPane detailsGrid = new GridPane();
        detailsGrid.setHgap(12);
        detailsGrid.setVgap(4);
        for (int i = 0; i < 3; i++) {
            ColumnConstraints col = new ColumnConstraints();
            col.setPercentWidth(33.33);
            col.setHgrow(Priority.ALWAYS);
            detailsGrid.getColumnConstraints().add(col);
        }
        detailsGrid.add(buildingLabel, 0, 0);
        detailsGrid.add(floorLabel, 1, 0);
        detailsGrid.add(capacityLabel, 2, 0);
        detailsGrid.add(buildingCombo, 0, 1);
        detailsGrid.add(floorField, 1, 1);
        detailsGrid.add(capacityField, 2, 1);

        // Live validation feedback label
        this.errorLabel = new Label();
        errorLabel.setWrapText(true);
        errorLabel.setMinHeight(Region.USE_PREF_SIZE);
        errorLabel.getStyleClass().add("error-label");
        errorLabel.setVisible(false);
        errorLabel.setManaged(false);
        errorLabel.textProperty().addListener((obs, oldText, newText) -> {
            boolean hasText = newText != null && !newText.trim().isEmpty();
            errorLabel.setVisible(hasText);
            errorLabel.setManaged(hasText);
            if (getDialogPane().getScene() != null && getDialogPane().getScene().getWindow() != null) {
                getDialogPane().applyCss();
                getDialogPane().layout();
                getDialogPane().getScene().getWindow().sizeToScene();
            }
        });

        VBox content = new VBox(
                10,
                new VBox(4, idLabel, idField, idHintLabel),
                new VBox(4, nameLabel, nameField),
                detailsGrid,
                errorLabel
        );
        content.setPadding(new Insets(16, 20, 8, 20));
        content.setPrefWidth(460);
        content.setMinHeight(Region.USE_PREF_SIZE);

        getDialogPane().setMinHeight(Region.USE_PREF_SIZE);
        getDialogPane().setContent(content);
    }

    private Label createFieldLabel(String text) {
        Label label = new Label(text);
        label.getStyleClass().add("field-label");
        return label;
    }

    private ListCell<String> createBuildingCell() {
        return new ListCell<String>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                } else {
                    setText("Edificio " + item);
                }
            }
        };
    }

    /**
     * Configures the dialog for creating a new classroom (UC1).
     */
    public void configureForCreate() {
        setTitle("Nuova aula");
        idField.setDisable(false);
        idField.clear();
        idHintLabel.setText("Lettere, cifre e trattini, massimo 20 caratteri.");
        nameField.clear();
        buildingCombo.setValue(buildingCombo.getItems().isEmpty() ? null : buildingCombo.getItems().get(0));
        floorField.setText("0");
        capacityField.clear();
    }

    /**
     * Configures the dialog for editing an existing classroom (UC2, FI1.6).
     *
     * @param row Existing classroom data used to prefill all fields.
     * @pre {@code row != null}.
     */
    public void configureForEdit(@NotNull ClassroomTable.ClassroomRow row) {
        if (row == null) {
            throw new IllegalArgumentException("row must not be null.");
        }

        setTitle("Modifica aula");
        idField.setText(row.getId());
        idField.setDisable(true);
        idHintLabel.setText("Il codice dell'aula non può essere modificato.");
        nameField.setText(row.getName());
        buildingCombo.setValue(row.getBuilding());
        floorField.setText(String.valueOf(row.getFloor()));
        capacityField.setText(String.valueOf(row.getCapacity()));
    }

    /**
     * Closes the dialog window if currently shown.
     */
    public void closeDialog() {
        if (getDialogPane().getScene() != null && getDialogPane().getScene().getWindow() != null) {
            getDialogPane().getScene().getWindow().hide();
        }
    }

    /**
     * Returns the classroom code text field.
     *
     * @return Non-null code {@code TextField}.
     */
    public @NotNull TextField getIdField() {
        return idField;
    }

    /**
     * Returns the classroom name text field.
     *
     * @return Non-null name {@code TextField}.
     */
    public @NotNull TextField getNameField() {
        return nameField;
    }

    /**
     * Returns the campus building code selector.
     *
     * @return Non-null {@code ComboBox} of building codes.
     */
    public @NotNull ComboBox<String> getBuildingCombo() {
        return buildingCombo;
    }

    /**
     * Returns the floor number text field.
     *
     * @return Non-null floor {@code TextField}.
     */
    public @NotNull TextField getFloorField() {
        return floorField;
    }

    /**
     * Returns the seat capacity text field.
     *
     * @return Non-null capacity {@code TextField}.
     */
    public @NotNull TextField getCapacityField() {
        return capacityField;
    }

    /**
     * Returns the validation error label.
     *
     * @return Non-null error {@code Label}.
     */
    public @NotNull Label getErrorLabel() {
        return errorLabel;
    }

    /**
     * Returns the primary Save button.
     *
     * @return Non-null save {@code Button}.
     */
    public @NotNull Button getSaveButton() {
        return saveButton;
    }

    /**
     * Returns the Cancel button.
     *
     * @return Non-null cancel {@code Button}.
     */
    public @NotNull Button getCancelButton() {
        return cancelButton;
    }
}
