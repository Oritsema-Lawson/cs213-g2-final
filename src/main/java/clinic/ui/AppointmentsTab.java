package clinic.ui;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

import clinic.Main;
import clinic.exceptions.RoomUnavailableException;
import clinic.exceptions.SchedulingClashException;
import clinic.model.Appointment;
import clinic.model.Patient;
import clinic.model.Room;
import clinic.model.Staff;
import clinic.model.Visit;
import clinic.model.enums.AppointmentStatus;
import clinic.service.AppointmentManager;
import clinic.service.Clinic;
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

public class AppointmentsTab extends BorderPane {

    private final Clinic clinic;
    private final Main app;

    private final ComboBox<Patient> patientBox = new ComboBox<>();
    private final ComboBox<Staff> staffBox = new ComboBox<>();
    private final ComboBox<Room> roomBox = new ComboBox<>();
    private final TextField dateField = new TextField(LocalDate.now().plusDays(1).toString());
    private final TextField timeField = new TextField("10:00");

    private final ComboBox<Patient> filterPatientBox = new ComboBox<>();
    private final TableView<Appointment> appointmentsTable = new TableView<>();

    public AppointmentsTab(Clinic clinic, Main app) {
        this.clinic = clinic;
        this.app = app;

        getStyleClass().add("tab-pane-grid");
        setPadding(new Insets(12));

        setLeft(buildBookingForm());
        setCenter(buildAppointmentsPane());
    }

    private VBox buildBookingForm() {
        patientBox.setMaxWidth(Double.MAX_VALUE);
        staffBox.setMaxWidth(Double.MAX_VALUE);
        roomBox.setMaxWidth(Double.MAX_VALUE);
        patientBox.setPromptText("Select patient");
        staffBox.setPromptText("Select staff");
        roomBox.setPromptText("Select room");

        GridPane grid = new GridPane();
        grid.setHgap(8);
        grid.setVgap(8);
        grid.addRow(0, new Label("Patient:"), patientBox);
        grid.addRow(1, new Label("Staff:"), staffBox);
        grid.addRow(2, new Label("Room:"), roomBox);
        grid.addRow(3, new Label("Date:"), dateField);
        grid.addRow(4, new Label("Time (HH:MM):"), timeField);

        Button bookBtn = new Button("Book Appointment");
        bookBtn.setMaxWidth(Double.MAX_VALUE);
        bookBtn.setOnAction(ev -> handleBook());

        filterPatientBox.setMaxWidth(Double.MAX_VALUE);
        filterPatientBox.setPromptText("Filter by patient");

        Button applyFilterBtn = new Button("Filter");
        applyFilterBtn.setOnAction(ev -> handleFilter());

        Button showAllBtn = new Button("Show All");
        showAllBtn.setOnAction(ev -> {
            filterPatientBox.setValue(null);
            refresh();
        });

        HBox filterButtons = new HBox(8, applyFilterBtn, showAllBtn);

        VBox box = new VBox(10,
                UiHelper.sectionTitle("Book New Appointment"),
                grid,
                bookBtn,
                UiHelper.sectionTitle("Patient Appointment Lookup"),
                filterPatientBox,
                filterButtons);
        box.setPrefWidth(295);
        box.setPadding(new Insets(0, 14, 0, 0));
        return box;
    }

    private VBox buildAppointmentsPane() {
        appointmentsTable.getColumns().add(UiHelper.column("ID", 130, Appointment::getAppointmentId));
        appointmentsTable.getColumns().add(UiHelper.column("Patient", 135, a -> a.getPatient().getName()));
        appointmentsTable.getColumns().add(UiHelper.column("Staff", 145, a -> a.getAssignedStaff().getName()));
        appointmentsTable.getColumns().add(UiHelper.column("Room", 80, a -> a.getAssignedRoom().getRoomNum()));
        appointmentsTable.getColumns().add(UiHelper.column("Start", 125, a -> UiHelper.formatDateTime(a.getStartTime())));
        appointmentsTable.getColumns().add(UiHelper.column("End", 125, a -> UiHelper.formatDateTime(a.getEndTime())));
        appointmentsTable.getColumns().add(UiHelper.column("Status", 95, a -> a.getStatus().name()));
        appointmentsTable.setPlaceholder(new Label("No appointments booked."));

        Button confirmBtn = new Button("Confirm");
        confirmBtn.setOnAction(ev -> updateSelectedStatus("CONFIRM"));

        Button checkInBtn = new Button("Check In (Start Visit)");
        checkInBtn.setOnAction(ev -> handleCheckIn());

        Button missedBtn = new Button("Mark Missed");
        missedBtn.setOnAction(ev -> updateSelectedStatus("MISSED"));

        Button cancelBtn = new Button("Cancel");
        cancelBtn.setOnAction(ev -> updateSelectedStatus("CANCEL"));

        HBox actions = new HBox(8, confirmBtn, checkInBtn, missedBtn, cancelBtn);

        VBox.setVgrow(appointmentsTable, Priority.ALWAYS);
        return new VBox(8,
                UiHelper.sectionTitle("Scheduled Appointments"),
                appointmentsTable,
                actions);
    }

    private void handleBook() {
        Patient patient = patientBox.getValue();
        Staff staff = staffBox.getValue();
        Room room = roomBox.getValue();
        if (patient == null || staff == null || room == null) {
            app.showStatus("Select a patient, staff member, and room.");
            return;
        }

        LocalDateTime start;
        try {
            LocalDate date = LocalDate.parse(dateField.getText().trim());
            LocalTime time = LocalTime.parse(timeField.getText().trim());
            start = LocalDateTime.of(date, time);
        } catch (Exception ex) {
            app.showStatus("Enter Date as YYYY-MM-DD and Time as HH:MM (e.g. 14:30).");
            return;
        }

        try {
            clinic.getAppointmentManager().bookAppointment(patient, staff, room, start);
            app.refreshAll();
            app.showStatus("Booked appointment for " + patient.getName() + " with " + staff.getName() + ".");
        } catch (SchedulingClashException ex) {
            app.showStatus("Scheduling clash: " + ex.getMessage());
        }
    }

    private void handleFilter() {
        Patient p = filterPatientBox.getValue();
        if (p == null) {
            app.showStatus("Pick a patient to filter appointments.");
            return;
        }
        List<Appointment> matches = clinic.getAppointmentManager().getAppointmentsForPatient(p);
        appointmentsTable.getItems().setAll(matches);
        app.showStatus("Showing " + matches.size() + " appointment(s) for " + p.getName() + ".");
    }

    private void handleCheckIn() {
        Appointment selected = appointmentsTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            app.showStatus("Select an appointment to check in.");
            return;
        }
        if (selected.getStatus() == AppointmentStatus.CANCELLED
                || selected.getStatus() == AppointmentStatus.COMPLETED
                || selected.getStatus() == AppointmentStatus.MISSED) {
            app.showStatus("Cannot check in an appointment with status " + selected.getStatus() + ".");
            return;
        }
        try {
            Visit visit = clinic.startAppointmentVisit(selected);
            app.refreshAll();
            app.showStatus("Checked in " + visit.getPatient().getName() + " -> Visit " + visit.getVisitId() + ".");
        } catch (RoomUnavailableException ex) {
            app.showStatus("Check-in blocked: " + ex.getMessage());
        }
    }

    private void updateSelectedStatus(String action) {
        Appointment selected = appointmentsTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            app.showStatus("Select an appointment first.");
            return;
        }
        AppointmentManager mgr = clinic.getAppointmentManager();
        String id = selected.getAppointmentId();
        switch (action) {
            case "CONFIRM" -> mgr.confirmAppointment(id);
            case "MISSED" -> mgr.markAppointmentMissed(id);
            case "CANCEL" -> mgr.cancelAppointment(id);
        }
        app.refreshAll();
        app.showStatus("Updated appointment " + id + " to " + selected.getStatus() + ".");
    }

    public void refresh() {
        Patient selP = patientBox.getValue();
        Staff selS = staffBox.getValue();
        Room selR = roomBox.getValue();

        patientBox.getItems().setAll(clinic.getPatients());
        staffBox.getItems().setAll(clinic.getStaff());
        roomBox.getItems().setAll(clinic.getRooms());
        filterPatientBox.getItems().setAll(clinic.getPatients());

        if (selP != null && clinic.getPatients().contains(selP)) patientBox.setValue(selP);
        if (selS != null && clinic.getStaff().contains(selS)) staffBox.setValue(selS);
        if (selR != null && clinic.getRooms().contains(selR)) roomBox.setValue(selR);

        Patient filter = filterPatientBox.getValue();
        if (filter != null && clinic.getPatients().contains(filter)) {
            appointmentsTable.getItems().setAll(clinic.getAppointmentManager().getAppointmentsForPatient(filter));
        } else {
            appointmentsTable.getItems().setAll(clinic.getAppointmentManager().getAppointments());
        }
        appointmentsTable.refresh();
    }
}
