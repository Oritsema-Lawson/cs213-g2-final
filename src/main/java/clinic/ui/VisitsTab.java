package clinic.ui;

import clinic.Main;
import clinic.model.Visit;
import clinic.service.Clinic;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

public class VisitsTab extends BorderPane {

    private final Clinic clinic;
    private final Main app;

    private final TableView<Visit> visitsTable = new TableView<>();
    private final Label selectedVisitLabel = new Label("Select a visit to view or update notes.");
    private final TextArea notesArea = new TextArea();

    public VisitsTab(Clinic clinic, Main app) {
        this.clinic = clinic;
        this.app = app;

        getStyleClass().add("tab-pane-grid");
        setPadding(new Insets(12));

        setCenter(buildTablePane());
        setRight(buildDetailsPane());
    }

    private VBox buildTablePane() {
        visitsTable.getColumns().add(UiHelper.column("Visit ID", 75, Visit::getVisitId));
        visitsTable.getColumns().add(UiHelper.column("Patient", 150, v -> v.getPatient().getName()));
        visitsTable.getColumns().add(UiHelper.column("Type", 100, v -> v.isWalkIn() ? "Walk-In" : "Appointment"));
        visitsTable.getColumns().add(UiHelper.column("Staff", 160, v -> v.getAttendingStaff().getName()));
        visitsTable.getColumns().add(UiHelper.column("Room", 90, v -> v.getRoom().getRoomNum()));
        visitsTable.getColumns().add(UiHelper.column("Check-In", 135, v -> UiHelper.formatDateTime(v.getCheckInTime())));
        visitsTable.getColumns().add(UiHelper.column("Status", 95, v -> v.isActive() ? "ACTIVE" : "COMPLETED"));
        visitsTable.setPlaceholder(new Label("No visits yet. Admit a patient from Triage or check in an Appointment."));

        visitsTable.getSelectionModel().selectedItemProperty().addListener((obs, oldV, selected) -> {
            if (selected == null) {
                selectedVisitLabel.setText("Select a visit to view or update notes.");
                notesArea.clear();
            } else {
                selectedVisitLabel.setText(selected.getVisitId() + " | " + selected.getPatient().getName()
                        + " (" + (selected.isActive() ? "ACTIVE" : "COMPLETED") + ")");
                notesArea.setText(selected.getClinicalNotes());
            }
        });

        VBox.setVgrow(visitsTable, Priority.ALWAYS);
        VBox box = new VBox(8, UiHelper.sectionTitle("Clinic Visits (Walk-In & Scheduled)"), visitsTable);
        box.setPadding(new Insets(0, 14, 0, 0));
        return box;
    }

    private VBox buildDetailsPane() {
        notesArea.setPromptText("Enter clinical observations, treatment details, or discharge notes...");
        notesArea.setWrapText(true);
        notesArea.setPrefRowCount(10);

        Button saveNotesBtn = new Button("Save Clinical Notes");
        saveNotesBtn.setMaxWidth(Double.MAX_VALUE);
        saveNotesBtn.setOnAction(ev -> handleSaveNotes());

        Button completeBtn = new Button("Complete Visit & Discharge");
        completeBtn.setMaxWidth(Double.MAX_VALUE);
        completeBtn.setOnAction(ev -> handleCompleteVisit());

        VBox.setVgrow(notesArea, Priority.ALWAYS);
        VBox box = new VBox(10,
                UiHelper.sectionTitle("Visit Notes & Discharge"),
                selectedVisitLabel,
                notesArea,
                saveNotesBtn,
                completeBtn);
        box.setPrefWidth(300);
        return box;
    }

    private void handleSaveNotes() {
        Visit selected = visitsTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            app.showStatus("Select a visit first.");
            return;
        }
        selected.setClinicalNotes(notesArea.getText().trim());
        app.refreshAll();
        app.showStatus("Saved clinical notes for visit " + selected.getVisitId() + ".");
    }

    private void handleCompleteVisit() {
        Visit selected = visitsTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            app.showStatus("Select a visit to complete.");
            return;
        }
        if (!selected.isActive()) {
            app.showStatus("Visit " + selected.getVisitId() + " is already completed.");
            return;
        }
        selected.setClinicalNotes(notesArea.getText().trim());
        selected.completeVisit();
        app.refreshAll();
        app.showStatus("Completed visit " + selected.getVisitId()
                + ". Freed room " + selected.getRoom().getRoomNum()
                + " and " + selected.getAttendingStaff().getName() + ".");
    }

    public void refresh() {
        Visit selected = visitsTable.getSelectionModel().getSelectedItem();
        visitsTable.getItems().setAll(clinic.getVisits());
        visitsTable.refresh();
        if (selected != null && clinic.getVisits().contains(selected)) {
            visitsTable.getSelectionModel().select(selected);
        }
    }
}
