package com.github.vpicariello;

import com.github.vpicariello.controller.RootController;
import com.github.vpicariello.model.Archive;
import com.github.vpicariello.view.RootPane;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.FileNotFoundException;
import java.net.URL;
import java.util.Objects;

/**
 * @brief Main JavaFX application entry point for ClassroomBooker (UC19).
 */
public class BookerApplication extends Application {

    private static final String STYLE_SHEET_PATH = "/styles/app.css";

    /**
     * @brief Initializes the application state, loads the archive through {@link RootController}, and shows the main window (UC19).
     *
     * @param stage Primary application stage.
     * @throws Exception If loading required UI resources fails.
     */
    @Override
    public void start(Stage stage) throws Exception {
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

        stage.setScene(scene);
        stage.setWidth(1200);
        stage.setHeight(800);
        stage.show();

        // Update
        rootController.refresh();
    }

}
