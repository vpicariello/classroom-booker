package com.github.vpicariello.view.nav;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.text.TextFlow;
import org.jetbrains.annotations.NotNull;

import java.net.URL;

public class InfoDialog extends Alert {

    /**
     * @param name the name of the application
     * @param ver the version
     * @param year the current year
     */
    public InfoDialog(@NotNull String name, @NotNull String ver, int year) {
        super(AlertType.NONE);
        getDialogPane().getButtonTypes().add(ButtonType.OK);

        Button okButton = (Button) getDialogPane().lookupButton(ButtonType.OK);
        okButton.getStyleClass().add("ok-button");

        URL cssUrl = getClass().getResource("/styles/info.css");
        if (cssUrl != null) {
            getDialogPane().getStylesheets().add(cssUrl.toExternalForm());
        }

        setTitle("Informazioni");

        Label title = new Label(name);
        title.getStyleClass().add("title");

        Label version = new Label(String.format("  v%s (%d)", ver, year));
        version.getStyleClass().add("version");

        Label description = new Label("Applicazione desktop per la gestione e la prenotazione delle aule\n" +
                "di una università."
        );
        description.getStyleClass().add("description");
        VBox.setMargin(description, new Insets(0, 96, 0, 0));

        Label authors = new Label("Autori:\n" +
                "- Vincenzo Maria Picariello\n" +
                "- Flavia Saldutti\n" +
                "- Francesco Maria la Marca\n" +
                "- Michele Simonetti\n"
        );
        authors.getStyleClass().add("authors");
        VBox.setMargin(authors, new Insets(8, 0, 0, 0));

        TextFlow header = new TextFlow(title, version);
        VBox content = new VBox(4, header, description, authors);

        getDialogPane().setContent(content);
    }
}
