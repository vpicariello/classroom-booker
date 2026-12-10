package com.github.vpicariello;

import com.github.vpicariello.controller.RootController;
import com.github.vpicariello.model.Archive;
import com.github.vpicariello.view.RootPane;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.FileNotFoundException;
import java.net.URL;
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

        // Create scene
        Scene scene = new Scene(rootPane);

        // Load css
        URL css = getClass().getResource(STYLE_SHEET_PATH);
        if (css == null) {
            throw new FileNotFoundException("Failed to find style sheet: " + STYLE_SHEET_PATH);
        }

        scene.getStylesheets().add(Objects.requireNonNull(css).toExternalForm());

        stage.setScene(scene);
        stage.setWidth(1200);
        stage.setHeight(800);
        stage.show();
    }

    public Archive getArchive() {
        return archive;
    }

    public RootPane getRootPane() {
        return rootPane;
    }

    public RootController getRootController() {
        return rootController;
    }
}
