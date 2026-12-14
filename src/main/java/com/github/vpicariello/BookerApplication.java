package com.github.vpicariello;

import com.github.vpicariello.controller.RootController;
import com.github.vpicariello.model.Archive;
import com.github.vpicariello.view.RootPane;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.image.Image;
import javafx.stage.Stage;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.util.Locale;
import java.util.Objects;

/**
 * @brief Main JavaFX application entry point for ClassroomBooker (UC19).
 */
public class BookerApplication extends Application {

    private static final String STYLE_SHEET_PATH = "/styles/app.css";
    private static final String WINDOW_TITLE = "ClassroomBooker";
    private static final String[] ICON_PATHS = {
            "/icons/icon-16.png",
            "/icons/icon-32.png",
            "/icons/icon-64.png",
            "/icons/icon-128.png"
    };

    /**
     * @brief Initializes the application state, loads the archive through {@link RootController}, and shows the main window (UC19).
     *
     * @param stage Primary application stage.
     * @throws Exception If loading required UI resources fails.
     */
    @Override
    public void start(Stage stage) throws Exception {
        Locale.setDefault(Locale.ITALY);
        Archive archive = new Archive();
        RootPane rootPane = new RootPane();
        RootController rootController = new RootController(archive, rootPane);

        // Load archive and abort startup if operator chooses to exit on load error
        if (!rootController.loadArchive()) {
            Platform.exit();
            return;
        }

        // Load css
        URL css = getClass().getResource(STYLE_SHEET_PATH);
        if (css == null) {
            throw new FileNotFoundException("Failed to find style sheet: " + STYLE_SHEET_PATH);
        }

        // Create scene
        Scene scene = new Scene(rootPane);
        scene.getStylesheets().add(Objects.requireNonNull(css).toExternalForm());

        stage.setTitle(WINDOW_TITLE);
        loadIcons(stage);
        stage.setScene(scene);
        stage.setWidth(1200);
        stage.setHeight(800);
        stage.setMinWidth(1000);
        stage.setMinHeight(680);
        stage.show();

        // Update
        rootController.refresh();
    }

    /**
     * Loads the application icons into the given {@code stage}.
     *
     * @param stage primary application stage
     */
    private void loadIcons(Stage stage) {
        for (String path : ICON_PATHS) {
            try (InputStream stream = getClass().getResourceAsStream(path)) {
                if (stream != null) {
                    stage.getIcons().add(new Image(stream));
                }
            } catch (IOException ignored) {
                // Skip unreadable icon resource and keep startup resilient
            }
        }
    }
}
