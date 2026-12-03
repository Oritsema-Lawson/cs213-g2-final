package clinic.ui;

import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;

import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.Window;

public class EzTriagePopup {
    private static final String[] CATEGORIES = {
        "Airway", "Breathing", "Circulation", "Disability", "Exposure"
    };

    private static final String[][] OPTIONS = {
        {
            "Patient is breathing normally|0",
            "Patient is breathing but sounds obstructed|5",
            "Patient is only making faint/agonal sounds|8",
            "Patient is not breathing and airway is obstructed|10"
        },
        {
            "Normal breathing rate and effort|0",
            "Mild shortness of breath or slight tachypnea|4",
            "Labored breathing or visibly shallow breaths|7",
            "Severe respiratory distress or not breathing|10"
        },
        {
            "Warm skin, normal pulse and color|0",
            "Slightly pale or mildly elevated heart rate|4",
            "Cool/clammy skin, weak/fast pulse, or bleeding|7",
            "No palpable pulse or severe active hemorrhage|10"
        },
        {
            "Alert and oriented|0",
            "Drowsy or confused, responds to voice|4",
            "Responds only to pain|7",
            "Unresponsive / unresponsive pupils|10"
        },
        {
            "Normal skin temperature, no visible trauma|0",
            "Minor cuts, bruises, or mild fever/chills|3",
            "Notable burn, rash, or moderate exposure issue|6",
            "Severe burns, hypothermia/hyperthermia, or major trauma|10"
        }
    };


    private final Stage dialog;
    private final int[] scores = new int[5];
    private int step = 0;
    private boolean completed = false;

    public EzTriagePopup(Window owner) {
        dialog = new Stage();
        dialog.setTitle("Ez Triage");
        dialog.setMinHeight(600);
        dialog.setMinWidth(400);
        
        if(owner != null)
            dialog.initOwner(owner);
    }

    public int[] showPopup() {
        displayStep();
        dialog.initModality(Modality.APPLICATION_MODAL);
        dialog.showAndWait();
        return completed ? scores : null;
    }

    private void displayStep() {
        Label title = new Label(CATEGORIES[step]);
        VBox root = new VBox(10, title);
        root.setPadding(new Insets(16));

        for(String s: OPTIONS[step]) {
            try {
                String[] parts = s.split("\\|");
                Button option = new Button(parts[0]);
                
                option.setMaxWidth(Double.MAX_VALUE);
                option.setPrefHeight(75);
                option.setMaxHeight(Double.MAX_VALUE);
                VBox.setVgrow(option, Priority.ALWAYS);

                option.setOnAction(x -> setScore(Integer.parseInt(parts[1])));

                root.getChildren().add(option);
            } catch (Exception e) {
                Alert alert = new Alert(Alert.AlertType.ERROR);
                alert.initOwner(dialog);
                alert.setTitle("Invalid Option");
                alert.setHeaderText("Could not parse triage option");
                alert.setContentText("Skipping malformed entry: " + s);
                alert.showAndWait();
            }
        }

        Scene scene = new Scene(root, 400, 600);
        // Should probably find a way to do this without updating the scene every time so the stylesheet isn't applied 5 seperate times but 
        // highkey don't feel like it
        applyStylesheet(scene);
        dialog.setScene(scene);
    }

    private void setScore(int score) {
        scores[step] = score;

        if(step < CATEGORIES.length - 1) {
            step++;
            displayStep();
        } else {
            completed = true;
            dialog.close();
        }
    }


    // Worst way to do this but I'm feeling lazy.
    private void applyStylesheet(Scene scene) {
        URL resource = getClass().getResource("/style.css");
        if (resource != null) {
            scene.getStylesheets().add(resource.toExternalForm());
        } else if (Files.exists(Path.of("src/main/resources/style.css"))) {
            scene.getStylesheets().add(Path.of("src/main/resources/style.css").toUri().toString());
        }
    }
}
