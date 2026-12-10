package com.github.vpicariello.controller;

import com.github.vpicariello.model.Archive;
import com.github.vpicariello.view.RootPane;
import com.github.vpicariello.view.nav.InfoDialog;
import com.github.vpicariello.view.nav.NavBar;
import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.collections.ObservableList;
import javafx.scene.control.Toggle;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCodeCombination;
import javafx.scene.input.KeyCombination;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.Region;
import org.jetbrains.annotations.NotNull;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;


/**
 * Handles all the logic of the navbar.
 */
public class NavBarController {

    private static final KeyCombination CTRL_UP = new KeyCodeCombination(KeyCode.UP, KeyCombination.CONTROL_DOWN);
    private static final KeyCombination CTRL_DOWN = new KeyCodeCombination(KeyCode.DOWN, KeyCombination.CONTROL_DOWN);
    private static final KeyCombination CTRL_S = new KeyCodeCombination(KeyCode.S, KeyCombination.CONTROL_DOWN);

    private final Archive archive;
    private final RootPane root;
    private final NavBar navBar;
    private final SettingsController settingsController;

    public NavBarController(@NotNull Archive archive, @NotNull RootPane root) {
        this.archive = archive;
        this.root = root;
        this.navBar = this.root.getNavBar();

        // Init children controller
        this.settingsController = new SettingsController(archive);

        // Maps buttons to a content page
        Map<ToggleButton, Region> buttonContentMap = new HashMap<>();
        buttonContentMap.put(navBar.getBookingButton(), root.getBookingsPane());
        buttonContentMap.put(navBar.getProfessorButton(), root.getProfessorPane());
        buttonContentMap.put(navBar.getClassroomButton(), root.getClassroomPane());

        // Change the content page on the root pane when a navbar button is clicked
        ReadOnlyObjectProperty<Toggle> property = navBar.getToggleGroup().selectedToggleProperty();
        property.addListener((observable, oldValue, newValue) -> {
            if (!(newValue instanceof ToggleButton)) {
                return;
            }

            ToggleButton button = (ToggleButton) newValue;
            Region newPane = buttonContentMap.get(button);

            if (newPane == null) {
                throw new AssertionError();
            }

            //noinspection StatementWithEmptyBody
            if (root.getCurrentContentPane() == newPane) {
                //todo: reset pane
            }

            root.setContentPane(newPane);
            root.getPageTitle().getLabel().setText(button.getText());
        });

        // Bottom buttons callback
        navBar.getInfoButton().setOnAction(event -> {
            openInfo();
        });

        navBar.getSettingsButton().setOnAction(event -> {
            openSettings();
        });

        addKeyboardShortcuts();
    }

    private void addKeyboardShortcuts() {
        // CTRL + arrow up/down to change content page
        navBar.addEventFilter(KeyEvent.KEY_PRESSED, event -> {
            ToggleGroup group = navBar.getToggleGroup();
            ObservableList<Toggle> toggles = group.getToggles();

            int index = toggles.indexOf(group.getSelectedToggle());

            if (CTRL_UP.match(event)) {
                index--;
                event.consume();
            }

            if (CTRL_DOWN.match(event)) {
                index++;
                event.consume();
            }

            if (index >= 0 && index < toggles.size()) {
                group.selectToggle(toggles.get(index));
            }
        });

        // CTRL + S for settings
        navBar.addEventFilter(KeyEvent.KEY_PRESSED, event -> {
            if (CTRL_S.match(event)) {
                openSettings();
            }
        });
    }


    /**
     * Opens the settings dialog
     */
    private void openSettings() {
        settingsController.openSettings();
    }

    /**
     * Opens the info dialog
     */
    private void openInfo() {
        LocalDate date = LocalDate.now(archive.getClock());
        new InfoDialog("ClassroomBooker", "1.0.0", date.getYear()).show();
    }
}
