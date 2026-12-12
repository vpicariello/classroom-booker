package com.github.vpicariello.view.content;

import com.github.vpicariello.view.content.classroom.ClassroomTable;
import com.github.vpicariello.view.content.classroom.ClassroomToolbar;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import org.jetbrains.annotations.NotNull;

import java.net.URL;

/**
 * Main content pane for the Classrooms section (UC1-UC5).
 *
 * Combines the search/filter toolbar and the classrooms table inside a styled
 * vertical container compatible with {@code RootPane}.
 *
 * @author Francesco
 * @see ClassroomToolbar
 * @see ClassroomTable
 */
public class ClassroomPane extends VBox {

    private static final String STYLE_SHEET_PATH = "/styles/classrooms.css";

    private final ClassroomToolbar toolbar;
    private final ClassroomTable table;

    /**
     * Creates the Classrooms content pane with its toolbar and table.
     */
    public ClassroomPane() {
        super(14);

        URL cssUrl = getClass().getResource(STYLE_SHEET_PATH);
        if (cssUrl != null) {
            getStylesheets().add(cssUrl.toExternalForm());
        }

        getStyleClass().addAll("content-pane", "classroom-pane");
        setFillWidth(true);

        this.toolbar = new ClassroomToolbar();
        this.table = new ClassroomTable();
        VBox.setVgrow(table, Priority.ALWAYS);

        getChildren().addAll(toolbar, table);
    }

    /**
     * Returns the search, filter, and action toolbar of this pane.
     *
     * @return Non-null {@code ClassroomToolbar}.
     */
    public @NotNull ClassroomToolbar getToolbar() {
        return toolbar;
    }

    /**
     * Returns the table displaying active classrooms and per-row actions.
     *
     * @return Non-null {@code ClassroomTable}.
     */
    public @NotNull ClassroomTable getTable() {
        return table;
    }
}
