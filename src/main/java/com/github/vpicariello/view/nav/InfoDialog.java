package com.github.vpicariello.view.nav;

import javafx.scene.control.Alert;
import javafx.scene.control.Label;
import org.jetbrains.annotations.NotNull;

public class InfoDialog extends Alert {

    public InfoDialog(@NotNull String name, @NotNull String version, int year) {
        super(AlertType.INFORMATION);

        setTitle("Informazioni");
        setHeaderText(String.format("%s v%s (%d)", name, version, year));

        getDialogPane().setContent(new Label(
                "Applicazione desktop per la gestione e la prenotazione delle aule di una università.\n\n" +
                        "Autori:\n" +
                        "- Vincenzo Maria Picariello\n" +
                        "- Flavia Saldutti\n" +
                        "- Francesco Maria la Marca\n" +
                        "- Michele Simonetti\n"
        ));
    }
}
