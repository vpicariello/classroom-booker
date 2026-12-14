package com.github.vpicariello.controller;

import com.github.vpicariello.model.Archive;
import com.github.vpicariello.view.ArchiveLoadErrorDialog;
import com.github.vpicariello.view.RootPane;
import com.github.vpicariello.view.nav.NavBar;
import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.scene.control.Toggle;
import javafx.scene.control.ToggleButton;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * @brief Handles all communication between the view and the model through {@link Archive}.
 */
public class RootController {

    private static final Map<Archive.StorageType, String> STORAGE_LABELS;

    static {
        Map<Archive.StorageType, String> labels = new EnumMap<>(Archive.StorageType.class);
        labels.put(Archive.StorageType.PROFESSORS, "Archivio dei docenti (professors.bin)");
        labels.put(Archive.StorageType.CLASSROOMS, "Archivio delle aule (classrooms.bin)");
        labels.put(Archive.StorageType.BOOKINGS, "Archivio delle prenotazioni e serie ricorrenti (bookings.bin)");
        labels.put(Archive.StorageType.SETTINGS, "Configurazione dell'applicazione (settings.txt)");
        STORAGE_LABELS = Collections.unmodifiableMap(labels);
    }

    private final Archive archive;
    private final RootPane rootPane;
    private final BookingPaneController bookingController;
    private final ClassroomController classroomController;
    private final ProfessorController professorController;

    public RootController(@NotNull Archive archive, @NotNull RootPane root) {
        this.archive = archive;
        this.rootPane = root;

        // Init controllers
        NavBarController navBarController = new NavBarController(archive, root);
        bookingController = new BookingPaneController(archive, rootPane.getBookingsPane());
        classroomController = new ClassroomController(archive, root.getClassroomPane());
        professorController = new ProfessorController(archive, root.getProfessorPane());
        AvailableClassroomsController availableClassroomsController = new AvailableClassroomsController(archive);

        bookingController.setOnOpenAvailableSearch(availableClassroomsController::openDialog);
        availableClassroomsController.setOnBookClassroom(bookingController::openNewBookingPrefilled);

        // Switch to bookings tab when show bookings is clicked on a classroom/professor
        classroomController.setOnShowBookings(classroom -> {
            selectBookingPane();
            bookingController.filterByClassroom(classroom);
        });

        professorController.setOnShowBookings(professor -> {
            selectBookingPane();
            bookingController.filterByProfessor(professor);
        });

        // Refresh content panes when tab is changed
        ReadOnlyObjectProperty<Toggle> toggleProperty = root.getNavBar().getToggleGroup().selectedToggleProperty();
        toggleProperty.addListener((observable, oldValue, newValue) -> refresh());
    }

    /**
     * Loads archive and settings from disk, prompting the operator on failure.
     *
     * @return {@code true} if startup should continue to the main window,
     * {@code false} if the operator chose to exit.
     */
    public boolean loadArchive() {
        List<Archive.FailedLoad> failedLoads = archive.loadAll();
        if (failedLoads.isEmpty()) {
            return true;
        }

        List<String> failedEntries = new ArrayList<>();
        boolean hasArchiveError = false;
        boolean hasSettingsError = false;

        for (Archive.FailedLoad failedLoad : failedLoads) {
            if (failedLoad.getStorageType() == Archive.StorageType.SETTINGS) {
                hasSettingsError = true;
            } else {
                hasArchiveError = true;
            }
            failedEntries.add(formatFailedLoad(failedLoad));
        }

        ArchiveLoadErrorDialog dialog = new ArchiveLoadErrorDialog(
                failedEntries,
                hasArchiveError,
                hasSettingsError
        );

        ArchiveLoadErrorDialog.RecoveryOption option = dialog.showAndWait()
                .orElse(ArchiveLoadErrorDialog.RecoveryOption.EXIT);

        if (option == ArchiveLoadErrorDialog.RecoveryOption.START_EMPTY) {
            archive.clearArchive();
            return true;
        }

        if (option == ArchiveLoadErrorDialog.RecoveryOption.START_READABLE) {
            archive.discardOrphanedBookings();
            return true;
        }

        return false;
    }

    private String formatFailedLoad(Archive.FailedLoad failedLoad) {
        String label = STORAGE_LABELS.getOrDefault(
                failedLoad.getStorageType(),
                failedLoad.getStorageType().getFileName()
        );
        String reason = failedLoad.isMissingFile()
                ? "file mancante"
                : "file non leggibile o danneggiato";
        return label + " — " + reason;
    }

    public void refresh() {
        bookingController.refresh();
        classroomController.refresh();
        professorController.refresh();
    }

    private void selectBookingPane() {
        NavBar navBar = rootPane.getNavBar();
        ToggleButton button = navBar.getBookingButton();

        navBar.getToggleGroup().selectToggle(button);
    }

    public RootPane getRootPane() {
        return rootPane;
    }

    public Archive getArchive() {
        return archive;
    }
}
