package com.github.vpicariello.controller;

import com.github.vpicariello.view.RootPane;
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

import java.util.HashMap;
import java.util.Map;


/**
 * Handles all the logic of the navbar.
 */
public class NavBarController {

    private static final KeyCombination CTRL_UP = new KeyCodeCombination(KeyCode.UP, KeyCombination.CONTROL_DOWN);
    private static final KeyCombination CTRL_DOWN = new KeyCodeCombination(KeyCode.DOWN, KeyCombination.CONTROL_DOWN);

    private final RootPane root;
    private final NavBar navBar;

    public NavBarController(@NotNull RootPane root) {
        this.root = root;
        this.navBar = this.root.getNavBar();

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
            throw new UnsupportedOperationException("info not implemented");
        });

        navBar.getSettingsButton().setOnAction(event -> {
            throw new UnsupportedOperationException("settings not implemented");
        });


        // CTRL + arrow up/down hotkey to change content page
        root.addEventFilter(KeyEvent.KEY_PRESSED, event -> {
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
    }

}
