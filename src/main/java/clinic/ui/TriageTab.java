package clinic.ui;

import java.util.Date;

import clinic.Main;
import clinic.exceptions.InvalidAssessmentException;
import clinic.exceptions.RoomUnavailableException;
import clinic.model.Patient;
import clinic.model.TriageAssessment;
import clinic.model.Visit;
import clinic.model.enums.DegreeOfAid;
import clinic.model.enums.SeverityLevel;
import clinic.service.Clinic;
import clinic.service.TriageAssessor;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.Window;

public class TriageTab extends BorderPane {

    private final Clinic clinic;
    private final Main app;

    private final ComboBox<Patient> existingPatientBox = new ComboBox<>();
    private final TextField idField = new TextField();
    private final TextField nameField = new TextField();
    private final TextField phoneField = new TextField();
    private final TextField emailField = new TextField();
    private final TextField dobField = new TextField("2002-05-15");

    private final ComboBox<Integer> aBox = createScoreBox();
    private final ComboBox<Integer> bBox = createScoreBox();
    private final ComboBox<Integer> cBox = createScoreBox();
    private final ComboBox<Integer> dBox = createScoreBox();
    private final ComboBox<Integer> eBox = createScoreBox();
    private final Label previewLabel = new Label();

    private final TableView<Patient> queueTable = new TableView<>();
    private final TableView<Patient> allPatientsTable = new TableView<>();

    public TriageTab(Clinic clinic, Main app) {
        this.clinic = clinic;
        this.app = app;

        getStyleClass().add("tab-pane-grid");
        setPadding(new Insets(12));

        setLeft(buildForm());
        setCenter(buildTablesPane());
        updateScorePreview();
    }

    private VBox buildForm() {
        existingPatientBox.setPromptText("New patient (or pick existing)");
        existingPatientBox.setMaxWidth(Double.MAX_VALUE);
        existingPatientBox.setOnAction(ev -> fillFromExistingPatient());

        idField.setPromptText("e.g. P-104");
        nameField.setPromptText("Full name");
        phoneField.setPromptText("0241234567");
        emailField.setPromptText("name@gmail.com");
        dobField.setPromptText("YYYY-MM-DD");

        GridPane infoGrid = new GridPane();
        infoGrid.setHgap(8);
        infoGrid.setVgap(6);
        infoGrid.addRow(0, new Label("Existing:"), existingPatientBox);
        infoGrid.addRow(1, new Label("Patient ID:"), idField);
        infoGrid.addRow(2, new Label("Name:"), nameField);
        infoGrid.addRow(3, new Label("Phone:"), phoneField);
        infoGrid.addRow(4, new Label("Email:"), emailField);
        infoGrid.addRow(5, new Label("Birth Date:"), dobField);

        GridPane scoreGrid = new GridPane();
        scoreGrid.setHgap(8);
        scoreGrid.setVgap(6);
        scoreGrid.addRow(0, new Label("A - Airway (x3):"), aBox);
        scoreGrid.addRow(1, new Label("B - Breathing (x3):"), bBox);
        scoreGrid.addRow(2, new Label("C - Circulation (x2):"), cBox);
        scoreGrid.addRow(3, new Label("D - Disability (x1):"), dBox);
        scoreGrid.addRow(4, new Label("E - Exposure (x1):"), eBox);

        Button ezTriageBtn = new Button("EzTriage");
        ezTriageBtn.setMaxWidth(Double.MAX_VALUE);
        ezTriageBtn.setOnAction(ev -> handleEzTriage());

        Button triageBtn = new Button("Register & Triage");
        triageBtn.setMaxWidth(Double.MAX_VALUE);
        triageBtn.setOnAction(ev -> handleRegisterAndTriage());

        Button registerOnlyBtn = new Button("Register Without Triage");
        registerOnlyBtn.setMaxWidth(Double.MAX_VALUE);
        registerOnlyBtn.setOnAction(ev -> handleRegisterOnly());

        Button clearBtn = new Button("Clear Form");
        clearBtn.setMaxWidth(Double.MAX_VALUE);
        clearBtn.setOnAction(ev -> clearForm());

        VBox box = new VBox(10,
                UiHelper.sectionTitle("Patient Registration"),
                infoGrid,
                UiHelper.sectionTitle("ABCDE Triage Scores (0 - 10)"),
                scoreGrid,
                previewLabel,
                ezTriageBtn,
                triageBtn,
                registerOnlyBtn,
                clearBtn);
        box.setPrefWidth(300);
        box.setPadding(new Insets(0, 14, 0, 0));
        return box;
    }

    private VBox buildTablesPane() {
        TriageAssessor assessor = clinic.getTriageAssessor();

        queueTable.getColumns().add(UiHelper.column("ID", 70, Patient::getPatientId));
        queueTable.getColumns().add(UiHelper.column("Name", 140, Patient::getName));
        queueTable.getColumns().add(UiHelper.column("ABCDE", 95, p -> formatAbcde(p.getAssessment())));
        queueTable.getColumns().add(UiHelper.column("Base Score", 80, p -> formatScore(assessor, p)));
        queueTable.getColumns().add(UiHelper.column("Severity", 90, p -> formatSeverity(assessor, p)));
        queueTable.getColumns().add(UiHelper.column("Recommended Aid", 130, p -> formatAid(assessor, p)));
        queueTable.getColumns().add(UiHelper.column("Arrival", 130, p -> UiHelper.formatDateTime(p.getArrivalTime())));
        queueTable.setPlaceholder(new Label("No patients currently waiting in the triage queue."));

        Button admitNextBtn = new Button("Admit Next in Queue (Start Visit)");
        admitNextBtn.setOnAction(ev -> handleAdmitNext());

        Button refreshAgingBtn = new Button("Refresh Queue Aging");
        refreshAgingBtn.setOnAction(ev -> {
            app.refreshAll();
            app.showStatus("Triage queue priorities refreshed.");
        });

        Button removeFromQueueBtn = new Button("Remove Selected");
        removeFromQueueBtn.setOnAction(ev -> handleRemoveSelected());

        HBox queueActions = new HBox(8, admitNextBtn, refreshAgingBtn, removeFromQueueBtn);

        allPatientsTable.getColumns().add(UiHelper.column("ID", 80, Patient::getPatientId));
        allPatientsTable.getColumns().add(UiHelper.column("Name", 160, Patient::getName));
        allPatientsTable.getColumns().add(UiHelper.column("Phone", 110, Patient::getPhoneNumber));
        allPatientsTable.getColumns().add(UiHelper.column("Email", 160, Patient::getEmailAddress));
        allPatientsTable.getColumns().add(UiHelper.column("Status / Severity", 130, Patient::getClassification));
        allPatientsTable.setPrefHeight(170);
        allPatientsTable.setPlaceholder(new Label("No patients registered yet."));

        VBox.setVgrow(queueTable, Priority.ALWAYS);
        return new VBox(8,
                UiHelper.sectionTitle("Walk-In Priority Triage Queue (Highest Urgency First)"),
                queueTable,
                queueActions,
                UiHelper.sectionTitle("All Registered Patients"),
                allPatientsTable);
    }

    private ComboBox<Integer> createScoreBox() {
        ComboBox<Integer> box = new ComboBox<>();
        for (int i = 0; i <= 10; i++) {
            box.getItems().add(i);
        }
        box.setValue(0);
        box.setPrefWidth(90);
        box.setOnAction(ev -> updateScorePreview());
        return box;
    }

    private void updateScorePreview() {
        try {
            TriageAssessor assessor = clinic.getTriageAssessor();
            TriageAssessment a = assessor.createAssessment(
                    aBox.getValue(), bBox.getValue(), cBox.getValue(), dBox.getValue(), eBox.getValue());
            int total = assessor.calculateTotalScore(a);
            SeverityLevel level = assessor.classify(a);
            DegreeOfAid aid = assessor.recommendAid(a);
            previewLabel.setText("Score: " + total + " | " + level + " | " + aid);
        } catch (InvalidAssessmentException ex) {
            previewLabel.setText(ex.getMessage());
        }
    }

    private void fillFromExistingPatient() {
        Patient p = existingPatientBox.getValue();
        if (p == null) {
            return;
        }
        idField.setText(p.getPatientId());
        nameField.setText(p.getName());
        phoneField.setText(p.getPhoneNumber() == null ? "" : p.getPhoneNumber());
        emailField.setText(p.getEmailAddress() == null ? "" : p.getEmailAddress());
    }

    private Patient buildOrFindPatient() {
        String id = idField.getText().trim();
        String name = nameField.getText().trim();
        if (id.isEmpty() || name.isEmpty()) {
            app.showStatus("Patient ID and Name are required.");
            return null;
        }

        Date dob;
        try {
            dob = UiHelper.parseBirthDate(dobField.getText());
        } catch (Exception ex) {
            app.showStatus("Birth date must use YYYY-MM-DD format.");
            return null;
        }

        try {
            for (Patient existing : clinic.getPatients()) {
                if (existing.getPatientId().equals(id)) {
                    existing.setName(name);
                    existing.setPhoneNumber(phoneField.getText());
                    existing.setEmailAddress(emailField.getText());
                    existing.setDateOfBirth(dob);
                    return existing;
                }
            }
            return new Patient(name, id, phoneField.getText(), emailField.getText(),
                    dob, id, null, "Registered");
        } catch (IllegalArgumentException ex) {
            app.showStatus(ex.getMessage());
            return null;
        }
    }

    private void handleRegisterAndTriage() {
        Patient patient = buildOrFindPatient();
        if (patient == null)
            return;
        
        try {
            clinic.registerAndTriagePatient(patient,
                    aBox.getValue(), bBox.getValue(), cBox.getValue(), dBox.getValue(), eBox.getValue());
            clearForm();
            app.refreshAll();
            app.showStatus("Registered and triaged " + patient.getName() + " (" + patient.getClassification() + ").");
        } catch (InvalidAssessmentException ex) {
            app.showStatus("Triage error: " + ex.getMessage());
        }
    }

    private void handleRegisterOnly() {
        Patient patient = buildOrFindPatient();
        if (patient == null) 
            return;
        
        if (!clinic.getPatients().contains(patient)) {
            clinic.getPatients().add(patient);
        }
        clearForm();
        app.refreshAll();
        app.showStatus("Registered patient " + patient.getName() + " (ready for booking).");
    }

    private void handleAdmitNext() {
        try {
            Visit visit = clinic.allocateNextWalkInVisit();
            if (visit == null) {
                app.showStatus("Triage queue is empty.");
                return;
            }
            app.refreshAll();
            app.showStatus("Started visit " + visit.getVisitId() + " for " + visit.getPatient().getName()
                    + " in room " + visit.getRoom().getRoomNum()
                    + " with " + visit.getAttendingStaff().getName() + ".");
        } catch (RoomUnavailableException | InvalidAssessmentException ex) {
            app.showStatus("Cannot admit patient: " + ex.getMessage());
        }
    }

    private void handleRemoveSelected() {
        Patient selected = queueTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            app.showStatus("Select a patient in the triage queue first.");
            return;
        }
        clinic.getTriageQueue().remove(selected);
        app.refreshAll();
        app.showStatus("Removed " + selected.getName() + " from triage queue.");
    }

    private void clearForm() {
        existingPatientBox.setValue(null);
        idField.clear();
        nameField.clear();
        phoneField.clear();
        emailField.clear();
        aBox.setValue(0);
        bBox.setValue(0);
        cBox.setValue(0);
        dBox.setValue(0);
        eBox.setValue(0);
    }

    private String formatAbcde(TriageAssessment a) {
        if (a == null) return "";
        
        return a.aScore + "/" + a.bScore + "/" + a.cScore + "/" + a.dScore + "/" + a.eScore;
    }

    private String formatScore(TriageAssessor assessor, Patient p) {
        try {
            return Integer.toString(assessor.calculateTotalScore(p.getAssessment()));
        } catch (InvalidAssessmentException ex) {
            return "-";
        }
    }

    private String formatSeverity(TriageAssessor assessor, Patient p) {
        try {
            return assessor.classify(p.getAssessment()).name();
        } catch (InvalidAssessmentException ex) {
            return "-";
        }
    }

    private String formatAid(TriageAssessor assessor, Patient p) {
        try {
            return assessor.recommendAid(p.getAssessment()).name();
        } catch (InvalidAssessmentException ex) {
            return "-";
        }
    }

    public void refresh() {
        Patient currentSelection = existingPatientBox.getValue();
        existingPatientBox.getItems().setAll(clinic.getPatients());
        if (currentSelection != null && clinic.getPatients().contains(currentSelection)) {
            existingPatientBox.setValue(currentSelection);
        }
        queueTable.getItems().setAll(clinic.getTriageQueue().getOrderedSnapshot());
        allPatientsTable.getItems().setAll(clinic.getPatients());
        queueTable.refresh();
        allPatientsTable.refresh();
    }

    public void handleEzTriage() {
        Window parent = getScene() == null ? null : getScene().getWindow();
        EzTriagePopup tr = new EzTriagePopup(parent);
        int[] res = tr.showPopup();

        if(res == null)
            return;

        aBox.setValue(res[0]);
        bBox.setValue(res[1]);
        cBox.setValue(res[2]);
        dBox.setValue(res[3]);
        eBox.setValue(res[4]);
        updateScorePreview();
    }
}
