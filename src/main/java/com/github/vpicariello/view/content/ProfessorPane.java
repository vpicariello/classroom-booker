package com.github.vpicariello.view.content;

import com.github.vpicariello.view.content.professor.ProfessorTable;
import com.github.vpicariello.view.content.professor.ProfessorToolbar;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.net.URL;

/**
 * Passive JavaFX container for the Professors section.
 * Assembles {@link ProfessorToolbar} and {@link ProfessorTable}.
 */

public class ProfessorPane extends VBox{
    private final ProfessorToolbar toolbar;
    private final ProfessorTable table;

    public ProfessorPane() {
        super(12);
        getStyleClass().addAll("content-pane", "professor-pane");

        URL cssUrl = getClass().getResource("/styles/professors.css");
        if (cssUrl != null) {
            getStylesheets().add(cssUrl.toExternalForm());
        }

        this.toolbar = new ProfessorToolbar();
        this.table = new ProfessorTable();
        VBox.setVgrow(table, Priority.ALWAYS);

        getChildren().addAll(toolbar, table);
    }

    public ProfessorToolbar getToolbar() {
        return toolbar;
    }

    public ProfessorTable getTable() {
        return table;
    }
}
