package com.github.vpicariello.view;

import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;

import java.io.IOException;
import java.io.InputStream;

/**
 * Brand logo component displayed at the top of the navigation sidebar.
 */
public class Logo extends HBox {

    private static final String LOGO_PATH = "/icons/logo-sidebar.png";
    private static final double LOGO_HEIGHT = 42.0;

    /**
     * Creates the sidebar logo using the bundled brand lockup image,
     * falling back to a text label if the image resource is unavailable.
     */
    public Logo() {
        ImageView logoView = loadLogoImage();
        if (logoView != null) {
            getChildren().add(logoView);
        } else {
            Label fallback = new Label("ClassroomBooker");
            fallback.setMinWidth(Region.USE_PREF_SIZE);
            fallback.setMaxWidth(Region.USE_PREF_SIZE);
            fallback.setMinHeight(Region.USE_PREF_SIZE);
            fallback.setMaxHeight(Region.USE_PREF_SIZE);
            getChildren().add(fallback);
        }

        setAlignment(Pos.CENTER_LEFT);
        setMinWidth(Region.USE_PREF_SIZE);
        setMaxWidth(Double.MAX_VALUE);
        getStyleClass().add("logo");
    }

    private ImageView loadLogoImage() {
        try (InputStream stream = getClass().getResourceAsStream(LOGO_PATH)) {
            if (stream == null) {
                return null;
            }
            ImageView view = new ImageView(new Image(stream));
            view.setFitHeight(LOGO_HEIGHT);
            view.setPreserveRatio(true);
            view.setSmooth(true);
            return view;
        } catch (IOException ignored) {
            return null;
        }
    }
}
