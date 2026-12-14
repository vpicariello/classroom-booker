package com.github.vpicariello.view.nav;

import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

/**
 * The navbar located on the left side.
 * Contains the logo too
 */
public class NavBar extends VBox {

    private final NavBarButtons buttons;
    private final NavBarBottom bottom;

    public NavBar() {
        this.buttons = new NavBarButtons();
        VBox.setMargin(buttons, new Insets(0, 32, 16, 16));

        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);

        this.bottom = new NavBarBottom();
        VBox.setMargin(bottom, new Insets(12, 16, 16, 16));

        getChildren().addAll(buttons, spacer, bottom);
    }

    /**
     * Returns the toggle group that contains the content buttons.
     *
     * @return the toggle group
     */
    public ToggleGroup getToggleGroup() {
        return buttons.getToggleGroup();
    }

    /**
     * Returns the button used to select the booking content page.
     *
     * @return the button
     */
    public ToggleButton getBookingButton() {
        return buttons.getBookingButton();
    }

    /**
     * Returns the button used to select the professor content page.
     *
     * @return the button
     */
    public ToggleButton getProfessorButton() {
        return buttons.getProfessorButton();
    }

    /**
     * Returns the button used to select the classroom content page.
     *
     * @return the button
     */
    public ToggleButton getClassroomButton() {
        return buttons.getClassroomButton();
    }


    /**
     * Returns the button used to open the settings page.
     *
     * @return the button
     */
    public Button getSettingsButton() {
        return bottom.getSettingsButton();
    }

    /**
     * Returns the button used to open the info page.
     *
     * @return the button
     */
    public Button getInfoButton() {
        return bottom.getInfoButton();
    }
}

