package com.github.vpicariello.view;

import com.github.vpicariello.view.content.BookingsPane;
import com.github.vpicariello.view.content.ClassroomPane;
import com.github.vpicariello.view.content.ProfessorPane;
import com.github.vpicariello.view.nav.NavBar;
import javafx.geometry.HPos;
import javafx.geometry.Insets;
import javafx.scene.control.Separator;
import javafx.scene.layout.*;
import org.jetbrains.annotations.NotNull;

/**
 * The root pane of the view. Shows the {@link Logo}, the {@link NavBar}, the {@link ContentTitle}
 * and a pane that shows the content based on what is selected on the navbar.
 * <p>
 * Extends {@link GridPane} and creates constraints for a 2x2 grid where the bottom left
 * region takes as much space as possible and shows the content.
 */
public class RootPane extends GridPane {

    private final NavBar navBar;
    private final ContentTitle contentTitle;
    private final Logo logo;
    private final BookingsPane bookingsPane;
    private final ClassroomPane classroomPane;
    private final ProfessorPane professorPane;

    /**
     * The content currently shown, based on what is selected on the navbar
     */
    private Region currentContent;

    public RootPane() {
        this.bookingsPane = new BookingsPane();
        this.classroomPane = new ClassroomPane();
        this.professorPane = new ProfessorPane();

        this.logo = new Logo();
        GridPane.setMargin(logo, new Insets(16, 32, 16, 16));

        this.navBar = new NavBar();
        // todo: navbar margin

        this.contentTitle = new ContentTitle();
        GridPane.setMargin(contentTitle, new Insets(0, 0, 0, 16));

        add(logo, 0, 0);
        add(navBar, 0, 1);
        add(contentTitle, 2, 0);
        setContentPane(bookingsPane); // set initial content

        // add separator
        Separator separator = new Separator(javafx.geometry.Orientation.VERTICAL);
        GridPane.setVgrow(separator, Priority.ALWAYS);

        add(separator, 1, 0, 1, 2);
        GridPane.setHalignment(separator, HPos.CENTER);

        addConstraints();
        getStyleClass().add("root-pane");
    }

    /**
     * Adds the constraints to the pane
     */
    private void addConstraints() {
        ColumnConstraints col0 = new ColumnConstraints();
        col0.setHgrow(Priority.NEVER);

        ColumnConstraints dividerCol = new ColumnConstraints();
        dividerCol.setHgrow(Priority.NEVER);
        dividerCol.setMinWidth(Region.USE_PREF_SIZE);

        ColumnConstraints col2 = new ColumnConstraints();
        col2.setHgrow(Priority.ALWAYS);
        col2.setFillWidth(true);

        RowConstraints row0 = new RowConstraints();
        row0.setVgrow(Priority.NEVER);

        RowConstraints row1 = new RowConstraints();
        row1.setVgrow(Priority.ALWAYS);
        row1.setFillHeight(true);

        getColumnConstraints().addAll(col0, dividerCol, col2);
        getRowConstraints().addAll(row0, row1);
    }


    /**
     * Sets the content displayed on the pane.
     * Called by the controller when a navbar interaction causes a content change.
     *
     * @param content the new content
     * @pre {@code content != null}
     * @post {@link currentContent} is now set to the {@code content} argument
     */
    public void setContentPane(@NotNull Region content) {
        if (currentContent == content) {
            return;
        }

        getChildren().remove(currentContent);
        add(content, 2, 1);
        GridPane.setMargin(content, new Insets(0, 16, 16, 16));

        currentContent = content;
    }

    /**
     * Returns the content pane currently showing on this pane.
     *
     * @return the content pane
     */
    public Region getCurrentContentPane() {
        return currentContent;
    }

    public ContentTitle getPageTitle() {
        return contentTitle;
    }

    public NavBar getNavBar() {
        return navBar;
    }


    public BookingsPane getBookingsPane() {
        return bookingsPane;
    }

    public ProfessorPane getProfessorPane() {
        return professorPane;
    }

    public ClassroomPane getClassroomPane() {
        return classroomPane;
    }
}
