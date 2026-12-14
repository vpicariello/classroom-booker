package com.github.vpicariello.controller;

import com.github.vpicariello.model.Archive;
import com.github.vpicariello.view.RootPane;
import com.github.vpicariello.view.nav.NavBar;
import javafx.scene.control.ToggleButton;
import org.jetbrains.annotations.NotNull;

/**
 * Handles all the communication between the view and the model (through the facade {@link Archive})
 */
public class RootController {

    private final Archive archive;
    private final RootPane rootPane;

    public RootController(@NotNull Archive archive, @NotNull RootPane root) {
        this.archive = archive;
        this.rootPane = root;

        // Init controllers
        NavBarController navBarController = new NavBarController(archive, root);
        BookingPaneController bookingController = new BookingPaneController(archive, rootPane.getBookingsPane());
        ClassroomController classroomController = new ClassroomController(archive, root.getClassroomPane());
        ProfessorController professorController = new ProfessorController(archive, root.getProfessorPane());
        AvailableClassroomsController availableClassroomsController = new AvailableClassroomsController(archive);

        bookingController.setOnOpenAvailableSearch(availableClassroomsController::openDialog);
        availableClassroomsController.setOnBookClassroom(bookingController::openNewBookingPrefilled);

        classroomController.setOnShowBookings(classroom -> {
            selectBookingPane();
            bookingController.filterByClassroom(classroom);
        });

        professorController.setOnShowBookings(professor -> {
            selectBookingPane();
            bookingController.filterByProfessor(professor);
        });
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
