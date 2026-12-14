package com.github.vpicariello.controller;

import com.github.vpicariello.model.Archive;
import com.github.vpicariello.view.RootPane;
import com.github.vpicariello.view.nav.NavBar;
import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.scene.control.Toggle;
import javafx.scene.control.ToggleButton;
import org.jetbrains.annotations.NotNull;

/**
 * Handles all the communication between the view and the model (through the facade {@link Archive})
 */
public class RootController {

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
