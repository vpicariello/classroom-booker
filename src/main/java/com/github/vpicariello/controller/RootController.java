package com.github.vpicariello.controller;

import com.github.vpicariello.model.Archive;
import com.github.vpicariello.view.RootPane;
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
        new NavBarController(archive, root);
    }

    public RootPane getRootPane() {
        return rootPane;
    }

    public Archive getArchive() {
        return archive;
    }
}
