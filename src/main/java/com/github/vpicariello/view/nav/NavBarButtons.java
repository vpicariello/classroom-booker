package com.github.vpicariello.view.nav;

import javafx.animation.Interpolator;
import javafx.animation.TranslateTransition;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.util.Duration;
import org.kordamp.ikonli.feather.Feather;
import org.kordamp.ikonli.javafx.FontIcon;

/**
 * Handles the logic to display the content buttons on the navbar.
 * Allows only a single button pressed at once and plays an animation when changing selection.
 */
public class NavBarButtons extends VBox {

    private static final Duration ANIM_DURATION = Duration.millis(120);

    private final ToggleGroup toggleGroup;
    private final ToggleButton bookingButton;
    private final ToggleButton professorButton;
    private final ToggleButton classroomButton;

    private final Region indicator;
    private TranslateTransition currentAnimation;
    private boolean initialized;

    public NavBarButtons() {
        setSpacing(8);
        setFillWidth(true);

        this.indicator = new Region();
        indicator.getStyleClass().add("navbar-selected-pill");
        indicator.setManaged(false);
        getChildren().add(indicator);

        this.toggleGroup = new ToggleGroup();
        toggleGroup.selectedToggleProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal instanceof ToggleButton) {
                moveIndicatorTo((ToggleButton) newVal, initialized);
                initialized = true;
            } else if (newVal == null && oldVal != null) {
                toggleGroup.selectToggle(oldVal);
            }
        });

        this.bookingButton = addButton("Prenotazioni", Feather.FTH_CALENDAR);
        this.professorButton = addButton("Professori", Feather.FTH_USERS);
        this.classroomButton = addButton("Aule", Feather.FTH_MONITOR);

        toggleGroup.selectToggle(bookingButton);
    }

    private ToggleButton addButton(String label, Feather featherIcon) {
        ToggleButton button = new ToggleButton(label, new FontIcon(featherIcon));
        button.getStyleClass().add("navbar-button");
        button.setToggleGroup(toggleGroup);
        button.setMaxWidth(Double.MAX_VALUE);
        getChildren().add(button);
        return button;
    }

    private void syncIndicatorToButton(ToggleButton btn) {
        double w = btn.getWidth();
        double h = btn.getHeight();
        if (w > 0 && h > 0) {
            indicator.resizeRelocate(btn.getLayoutX(), 0, w, h);
        }
    }

    private void moveIndicatorTo(ToggleButton btn, boolean animate) {
        if (btn.getWidth() <= 0 || btn.getHeight() <= 0) {
            return;
        }

        syncIndicatorToButton(btn);
        double targetY = btn.getLayoutY();

        if (currentAnimation != null) {
            currentAnimation.stop();
        }

        if (!animate) {
            indicator.setTranslateY(targetY);
            return;
        }

        currentAnimation = new TranslateTransition(ANIM_DURATION, indicator);
        currentAnimation.setToY(targetY);
        currentAnimation.setInterpolator(Interpolator.EASE_BOTH);
        currentAnimation.play();
    }

    @Override
    protected void layoutChildren() {
        super.layoutChildren();

        ToggleButton button = (ToggleButton) toggleGroup.getSelectedToggle();
        if (button == null) {
            return;
        }

        if (button.getWidth() > 0 && button.getHeight() > 0) {
            syncIndicatorToButton(button);
            if (!initialized) {
                indicator.setTranslateY(button.getLayoutY());
                initialized = true;
            }
        }
    }

    public ToggleButton getBookingButton() {
        return bookingButton;
    }

    public ToggleButton getProfessorButton() {
        return professorButton;
    }

    public ToggleButton getClassroomButton() {
        return classroomButton;
    }

    public ToggleGroup getToggleGroup() {
        return toggleGroup;
    }
}