package com.github.vpicariello.view.nav;

import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.Region;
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

        ButtonBar buttonBar = (ButtonBar) getDialogPane().lookup(".button-bar");
        if (buttonBar != null) {
            buttonBar.setButtonOrder("+O");
        }

        Button okButton = (Button) getDialogPane().lookupButton(ButtonType.OK);
        okButton.getStyleClass().add("ok-button");
        ButtonBar.setButtonUniformSize(okButton, false);
        okButton.setMinWidth(Region.USE_PREF_SIZE);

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
        description.setWrapText(true);
        description.setMinHeight(Region.USE_PREF_SIZE);

        Label authors = new Label("Autori:\n" +
                "- Vincenzo Maria Picariello\n" +
                "- Flavia Saldutti\n" +
                "- Francesco Maria La Marca\n" +
                "- Michele Simonetti\n"
        );
        authors.getStyleClass().add("authors");
        authors.setMinHeight(Region.USE_PREF_SIZE);
        VBox.setMargin(authors, new Insets(8, 0, 0, 0));

        TextFlow header = new TextFlow(title, version);
        VBox content = new VBox(6, header, description, authors);
        content.setPadding(new Insets(16, 20, 8, 20));
        content.setPrefWidth(420);
        content.setMinHeight(Region.USE_PREF_SIZE);

        getDialogPane().setMinHeight(Region.USE_PREF_SIZE);
        getDialogPane().setContent(content);
    }
}
