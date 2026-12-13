package com.github.vpicariello;

import com.github.vpicariello.controller.RootController;
import com.github.vpicariello.model.Archive;
import com.github.vpicariello.view.RootPane;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class BookerApplication extends Application {

    private static final String STYLE_SHEET_PATH = "/styles/app.css";

    private Archive archive;
    private RootPane rootPane;
    private RootController rootController;

    @Override
    public void start(Stage stage) throws Exception {
        this.archive = new Archive();
        this.rootPane = new RootPane();
        this.rootController = new RootController(archive, rootPane);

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

        // Load archive
        loadArchive();
    }

    /**
     * Loads the archive and shows a dialog if something failed.
     */
    private void loadArchive() {
        String[] names = {"professors", "classrooms", "bookings", "settings"};
        ThrowingRunnable[] runnables = {
                archive::loadProfessors,
                archive::loadClassrooms,
                archive::loadBookings,
                archive::loadSettings,
        };

        List<FailedLoad> failed = new ArrayList<>();

        // Load all
        for (int i = 0; i < runnables.length; i++) {
            ThrowingRunnable runnable = runnables[i];

            try {
                runnable.run();
            } catch (FileNotFoundException ignored) {
                // Don't report, file will be created when
            } catch (IOException e) {
                failed.add(new FailedLoad(names[i], e));
            }
        }

        if (failed.isEmpty()) {
            return;
        }

        // Show dialog that asks if the operator wants to quit or keep using the application with corrupted data
        // todo: show dialog (feat/ui)
    }

    /**
     * Represents a storage that failed to load.
     */
    private static class FailedLoad {

        private final String archiveName;
        private final IOException exception;

        private FailedLoad(String name, IOException exception) {
            this.archiveName = name;
            this.exception = exception;
        }
    }

    private interface ThrowingRunnable {

        void run() throws IOException;

    }

}
