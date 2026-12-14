package com.github.vpicariello.controller;

import com.github.vpicariello.model.Archive;
import com.github.vpicariello.model.classroom.Building;
import com.github.vpicariello.model.classroom.Classroom;
import com.github.vpicariello.model.filter.Filter;
import com.github.vpicariello.view.content.ClassroomPane;
import com.github.vpicariello.view.content.classroom.ClassroomDialog;
import com.github.vpicariello.view.content.classroom.ClassroomTable;
import com.github.vpicariello.view.content.classroom.ClassroomToolbar;
import com.github.vpicariello.view.content.classroom.DeleteClassroomDialog;
import javafx.beans.binding.Bindings;
import javafx.beans.binding.StringBinding;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.event.ActionEvent;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.DialogPane;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.Region;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.net.URL;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

/**
 * Controller for the Classrooms section (UC1-UC5, FI1.1-FI1.17).
 *
 * Mediates between {@code Archive} and {@code ClassroomPane}, handling live
 * search and filtering, creation and editing dialogs with JavaFX validation
 * bindings, removal confirmation with future-booking warnings, and navigation
 * to a classroom's bookings view.
 *
 * @author Francesco
 * @see Archive
 * @see ClassroomPane
 */
public class ClassroomController {

    private static final String CLASSROOM_ID_REGEX = "[A-Za-z0-9-]{1,20}";

    private final Archive archive;
    private final ClassroomPane classroomPane;
    private final ClassroomToolbar toolbar;
    private final ClassroomTable table;
    private final ClassroomDialog classroomDialog;
    private final BooleanProperty editMode;

    private Consumer<Classroom> onShowBookings;
    private boolean updatingBuildingFilter;

    /**
     * Creates and wires the controller for the Classrooms section.
     *
     * @param archive       Model facade managing classrooms and bookings.
     * @param classroomPane View pane displaying the classrooms toolbar and table.
     * @pre {@code archive != null} and {@code classroomPane != null}.
     */
    public ClassroomController(@NotNull Archive archive, @NotNull ClassroomPane classroomPane) {
        if (archive == null) {
            throw new IllegalArgumentException("archive must not be null.");
        }
        if (classroomPane == null) {
            throw new IllegalArgumentException("classroomPane must not be null.");
        }

        this.archive = archive;
        this.classroomPane = classroomPane;
        this.toolbar = classroomPane.getToolbar();
        this.table = classroomPane.getTable();
        this.classroomDialog = new ClassroomDialog(allBuildingCodes());
        this.editMode = new SimpleBooleanProperty(false);

        bindToolbarActions();
        bindTableActions();
        configureDialogValidation();
        configureDialogActions();

        refresh();
    }

    private void bindToolbarActions() {
        toolbar.getSearchField().textProperty().addListener((obs, oldVal, newVal) -> refresh());
        toolbar.getBuildingFilter().valueProperty().addListener((obs, oldVal, newVal) -> {
            if (!updatingBuildingFilter) {
                refresh();
            }
        });
        toolbar.getMinCapacityField().textProperty().addListener((obs, oldVal, newVal) -> refresh());

        toolbar.getClearFiltersButton().setOnAction(event -> {
            toolbar.resetFilters();
            refresh();
        });

        toolbar.getAddButton().setOnAction(event -> openCreateDialog());
    }

    private void bindTableActions() {
        table.setOnEdit(this::openEditDialog);
        table.setOnDelete(this::openDeleteDialog);
        table.setOnShowBookings(this::handleShowBookings);
    }

    private void configureDialogValidation() {
        StringBinding validationError = Bindings.createStringBinding(
                this::validateDialogInput,
                editMode,
                classroomDialog.getIdField().textProperty(),
                classroomDialog.getNameField().textProperty(),
                classroomDialog.getBuildingCombo().valueProperty(),
                classroomDialog.getFloorField().textProperty(),
                classroomDialog.getCapacityField().textProperty()
        );

        classroomDialog.getErrorLabel().textProperty().bind(validationError);
        classroomDialog.getSaveButton().disableProperty().bind(validationError.isNotEmpty());
    }

    private void configureDialogActions() {
        // Intercept Save to keep the dialog open if persistence fails
        classroomDialog.getSaveButton().addEventFilter(ActionEvent.ACTION, event -> {
            if (!saveClassroom()) {
                event.consume();
            }
        });

        DialogPane pane = classroomDialog.getDialogPane();
        pane.addEventFilter(KeyEvent.KEY_PRESSED, event -> {
            if (event.getCode() == KeyCode.ENTER && !classroomDialog.getSaveButton().isDisabled()) {
                event.consume();
                if (saveClassroom()) {
                    classroomDialog.closeDialog();
                }
            }

            if (event.getCode() == KeyCode.ESCAPE) {
                classroomDialog.closeDialog();
            }
        });
    }

    /**
     * Reloads the classrooms table applying the current search text and active filters (UC4, FI1.10-FI1.17).
     */
    public void refresh() {
        refreshBuildingFilter();

        String query = safeText(toolbar.getSearchField().getText());
        String selectedBuildingCode = toolbar.getBuildingFilter().getValue();
        Building selectedBuilding = (selectedBuildingCode == null) ? null : Building.valueOf(selectedBuildingCode);
        Integer minCapacity = parseOptionalPositiveInt(toolbar.getMinCapacityField().getText());

        Filter<Classroom> filter = buildFilter(selectedBuilding, minCapacity);
        Iterator<Classroom> matching = archive.findClassroom(query, filter);

        List<ClassroomTable.ClassroomRow> rows = new ArrayList<>();
        while (matching.hasNext()) {
            Classroom classroom = matching.next();
            rows.add(new ClassroomTable.ClassroomRow(
                    classroom.getId(),
                    classroom.getName(),
                    classroom.getBuilding().name(),
                    classroom.getFloor(),
                    classroom.getCapacity()
            ));
        }

        boolean hasActiveFilter = !query.trim().isEmpty()
                || selectedBuilding != null
                || !safeText(toolbar.getMinCapacityField().getText()).trim().isEmpty();

        table.setEmptyMessage(hasActiveFilter
                ? "Nessuna aula corrisponde ai criteri di ricerca."
                : "Nessuna aula registrata.");
        table.setRows(rows);
    }

    private void refreshBuildingFilter() {
        Set<Building> activeBuildings = EnumSet.noneOf(Building.class);
        Iterator<Classroom> allActive = archive.findClassroom("", null);
        while (allActive.hasNext()) {
            activeBuildings.add(allActive.next().getBuilding());
        }

        List<String> buildingCodes = new ArrayList<>(activeBuildings.size());
        for (Building building : activeBuildings) {
            buildingCodes.add(building.name());
        }

        updatingBuildingFilter = true;
        try {
            toolbar.setAvailableBuildings(buildingCodes);
        } finally {
            updatingBuildingFilter = false;
        }
    }

    private static List<String> allBuildingCodes() {
        List<String> codes = new ArrayList<>(Building.VALUES.size());
        for (Building building : Building.VALUES) {
            codes.add(building.name());
        }
        return codes;
    }

    private @Nullable Filter<Classroom> buildFilter(Building building, Integer minCapacity) {
        Filter<Classroom> buildingFilter = (building == null)
                ? null
                : classroom -> classroom.getBuilding() == building;

        Filter<Classroom> capacityFilter = (minCapacity == null)
                ? null
                : classroom -> classroom.getCapacity() >= minCapacity;

        if (buildingFilter != null && capacityFilter != null) {
            return Filter.and(buildingFilter, capacityFilter);
        }
        return (buildingFilter != null) ? buildingFilter : capacityFilter;
    }

    /**
     * Opens the modal dialog to register a new classroom (UC1).
     */
    public void openCreateDialog() {
        editMode.set(false);
        classroomDialog.configureForCreate();
        classroomDialog.showAndWait();
    }

    private void openEditDialog(ClassroomTable.ClassroomRow row) {
        editMode.set(true);
        classroomDialog.configureForEdit(row);
        classroomDialog.showAndWait();
    }

    private void openDeleteDialog(ClassroomTable.ClassroomRow row) {
        int futureBookings = archive.countFutureBookingsForClassroom(row.getId());
        DeleteClassroomDialog confirmDialog = new DeleteClassroomDialog(row, futureBookings);

        boolean confirmed = confirmDialog.showAndWait().orElse(false);
        if (!confirmed) {
            return;
        }

        try {
            archive.deleteClassroom(row.getId());
            refresh();
        } catch (IOException e) {
            showErrorAlert(
                    "Errore di salvataggio",
                    "Impossibile rimuovere l'aula " + row.getId() + ".",
                    "Le modifiche sono state annullate per mantenere coerente l'archivio. Verifica i permessi di scrittura e riprova."
            );
        }
    }

    private void handleShowBookings(ClassroomTable.ClassroomRow row) {
        if (onShowBookings == null) {
            return;
        }

        Classroom classroom = archive.getClassroom(row.getId());
        if (classroom != null) {
            onShowBookings.accept(classroom);
        }
    }

    private String validateDialogInput() {
        String id = safeText(classroomDialog.getIdField().getText()).trim();
        if (!editMode.get()) {
            if (id.isEmpty()) {
                return "Inserisci il codice dell'aula.";
            }
            if (!id.matches(CLASSROOM_ID_REGEX)) {
                return "Il codice può contenere solo lettere, cifre e trattini (max 20 caratteri).";
            }
            if (archive.getClassroom(id, true) != null) {
                return "Esiste già un'aula registrata con questo codice.";
            }
        }

        String name = safeText(classroomDialog.getNameField().getText()).trim();
        if (name.isEmpty()) {
            return "Inserisci il nome dell'aula.";
        }

        if (classroomDialog.getBuildingCombo().getValue() == null) {
            return "Seleziona l'edificio.";
        }

        String floorText = safeText(classroomDialog.getFloorField().getText()).trim();
        if (parseOptionalInt(floorText) == null) {
            return "Inserisci un piano valido (numero intero).";
        }

        Integer capacity = parseOptionalPositiveInt(classroomDialog.getCapacityField().getText());
        if (capacity == null) {
            return "La capienza deve essere un numero intero maggiore di zero.";
        }

        return "";
    }

    private boolean saveClassroom() {
        String validationError = validateDialogInput();
        if (!validationError.isEmpty()) {
            return false;
        }

        String id = classroomDialog.getIdField().getText().trim();
        String name = classroomDialog.getNameField().getText().trim();
        Building building = Building.valueOf(classroomDialog.getBuildingCombo().getValue());
        int floor = Integer.parseInt(classroomDialog.getFloorField().getText().trim());
        int capacity = Integer.parseInt(classroomDialog.getCapacityField().getText().trim());

        Classroom classroom = new Classroom(id, name, building, floor, capacity);

        try {
            if (editMode.get()) {
                archive.updateClassroom(classroom);
            } else {
                archive.addClassroom(classroom);
            }
            refresh();
            return true;
        } catch (IllegalStateException e) {
            String details = editMode.get()
                    ? "L'aula selezionata non è più presente nell'archivio."
                    : "Esiste già un'aula registrata con il codice inserito.";
            showErrorAlert("Dati non validi", "Impossibile salvare l'aula.", details);
            return false;
        } catch (IllegalArgumentException e) {
            showErrorAlert("Dati non validi", "Impossibile salvare l'aula.", "Controlla i campi inseriti e riprova.");
            return false;
        } catch (IOException e) {
            showErrorAlert(
                    "Errore di salvataggio",
                    "Impossibile salvare le modifiche su file. Le modifiche sono state annullate.",
                    "Verifica i permessi di scrittura nella cartella dell'archivio e riprova."
            );
            return false;
        }
    }

    private void showErrorAlert(String title, String header, String details) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(title);
        alert.setHeaderText(header);
        alert.setContentText((details == null || details.trim().isEmpty())
                ? "Si è verificato un errore imprevisto."
                : details);
        alert.getDialogPane().setPrefWidth(460);
        alert.getDialogPane().setMinHeight(Region.USE_PREF_SIZE);

        URL cssUrl = getClass().getResource("/styles/classroom-dialog.css");
        if (cssUrl != null) {
            alert.getDialogPane().getStylesheets().add(cssUrl.toExternalForm());
        }
        Button okButton = (Button) alert.getDialogPane().lookupButton(ButtonType.OK);
        if (okButton != null) {
            okButton.getStyleClass().add("save-button");
            ButtonBar.setButtonUniformSize(okButton, false);
            okButton.setMinWidth(Region.USE_PREF_SIZE);
        }

        alert.showAndWait();
    }

    private static String safeText(String value) {
        return (value == null) ? "" : value;
    }

    private static @Nullable Integer parseOptionalInt(String text) {
        String trimmed = safeText(text).trim();
        if (trimmed.isEmpty()) {
            return null;
        }
        try {
            return Integer.parseInt(trimmed);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static @Nullable Integer parseOptionalPositiveInt(String text) {
        Integer value = parseOptionalInt(text);
        if (value == null || value <= 0) {
            return null;
        }
        return value;
    }

    /**
     * Registers a callback invoked when the operator requests a classroom's bookings view (UC5).
     *
     * @param callback Callback receiving the selected {@code Classroom}, or {@code null} to clear.
     */
    public void setOnShowBookings(@Nullable Consumer<Classroom> callback) {
        this.onShowBookings = callback;
    }

    /**
     * Returns the {@code ClassroomPane} managed by this controller.
     *
     * @return Non-null {@code ClassroomPane}.
     */
    public @NotNull ClassroomPane getClassroomPane() {
        return classroomPane;
    }
}
