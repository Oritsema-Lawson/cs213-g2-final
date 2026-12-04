package clinic.ui;

import java.util.Date;

import clinic.Main;
import clinic.model.Doctor;
import clinic.model.Nurse;
import clinic.model.Room;
import clinic.model.Specialist;
import clinic.model.Staff;
import clinic.model.enums.DegreeOfAid;
import clinic.model.enums.RoomType;
import clinic.service.Clinic;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

public class ResourcesTab extends VBox {

    private final Clinic clinic;
    private final Main app;

    private final TableView<Room> roomsTable = new TableView<>();
    private final TextField roomNumField = new TextField();
    private final ComboBox<RoomType> roomTypeBox = new ComboBox<>();

    private final TableView<Staff> staffTable = new TableView<>();
    private final ComboBox<String> roleBox = new ComboBox<>();
    private final TextField staffIdField = new TextField();
    private final TextField staffNameField = new TextField();
    private final TextField staffPhoneField = new TextField();
    private final TextField staffEmailField = new TextField();
    private final TextField staffDeptField = new TextField();
    private final ComboBox<DegreeOfAid> aidBox = new ComboBox<>();

    private final ComboBox<RoomType> nurseStationBox = new ComboBox<>();
    private final ComboBox<Room> doctorOfficeBox = new ComboBox<>();
    private final TextField extraTextField = new TextField();
    private final CheckBox flagCheckBox = new CheckBox("Triage Nurse");

    public ResourcesTab(Clinic clinic, Main app) {
        this.clinic = clinic;
        this.app = app;

        getStyleClass().add("tab-pane-grid");
        setSpacing(14);
        setPadding(new Insets(12));

        VBox roomsPane = buildRoomsSection();
        HBox staffPane = buildStaffSection();
        VBox.setVgrow(staffPane, Priority.ALWAYS);

        getChildren().addAll(roomsPane, staffPane);
    }

    private VBox buildRoomsSection() {
        roomsTable.getColumns().add(UiHelper.column("Room #", 120, Room::getRoomNum));
        roomsTable.getColumns().add(UiHelper.column("Room Type", 200, r -> r.getRoomType().name()));
        roomsTable.getColumns()
                .add(UiHelper.column("Availability", 130, r -> r.isAvailable() ? "Available" : "Occupied"));
        roomsTable.setPrefHeight(155);
        roomsTable.setPlaceholder(new Label("No rooms configured."));

        roomNumField.setPromptText("Room # (e.g. C-102)");
        roomTypeBox.getItems().setAll(RoomType.values());
        roomTypeBox.setValue(RoomType.CONSULTATION_ROOM);

        Button addRoomBtn = new Button("Add Room");
        addRoomBtn.setOnAction(ev -> handleAddRoom());

        Button toggleRoomBtn = new Button("Toggle Selected Availability");
        toggleRoomBtn.setOnAction(ev -> handleToggleRoom());

        HBox controls = new HBox(8, new Label("Room #:"), roomNumField,
                new Label("Type:"), roomTypeBox, addRoomBtn, toggleRoomBtn);

        return new VBox(8, UiHelper.sectionTitle("Clinic Rooms"), roomsTable, controls);
    }

    private HBox buildStaffSection() {
        roleBox.getItems().addAll("NURSE", "DOCTOR", "SPECIALIST");
        roleBox.setValue("NURSE");
        roleBox.setMaxWidth(Double.MAX_VALUE);
        roleBox.setOnAction(ev -> updateRoleFields());

        aidBox.getItems().setAll(DegreeOfAid.values());
        aidBox.setValue(DegreeOfAid.BASIC_CARE);
        aidBox.setMaxWidth(Double.MAX_VALUE);

        nurseStationBox.getItems().setAll(RoomType.values());
        nurseStationBox.setValue(RoomType.CONSULTATION_ROOM);
        nurseStationBox.setMaxWidth(Double.MAX_VALUE);
        doctorOfficeBox.setMaxWidth(Double.MAX_VALUE);

        staffIdField.setPromptText("e.g. N-02");
        staffNameField.setPromptText("Full name");
        staffPhoneField.setPromptText("0241112222");
        staffEmailField.setPromptText("staff@gmail.com");
        staffDeptField.setPromptText("Department");

        GridPane form = new GridPane();
        form.setHgap(8);
        form.setVgap(6);
        form.addRow(0, new Label("Role:"), roleBox);
        form.addRow(1, new Label("Staff ID:"), staffIdField);
        form.addRow(2, new Label("Name:"), staffNameField);
        form.addRow(3, new Label("Phone:"), staffPhoneField);
        form.addRow(4, new Label("Email:"), staffEmailField);
        form.addRow(5, new Label("Dept:"), staffDeptField);
        form.addRow(6, new Label("Max Aid:"), aidBox);
        form.addRow(7, new Label("Nurse Station:"), nurseStationBox);
        form.addRow(8, new Label("Doctor Office:"), doctorOfficeBox);
        form.addRow(9, new Label("License / Spec:"), extraTextField);
        form.add(flagCheckBox, 1, 10);

        Button addStaffBtn = new Button("Add Staff Member");
        addStaffBtn.setMaxWidth(Double.MAX_VALUE);
        addStaffBtn.setOnAction(ev -> handleAddStaff());

        VBox leftForm = new VBox(8, UiHelper.sectionTitle("Add Staff"), form, addStaffBtn);
        leftForm.setPrefWidth(295);

        staffTable.getColumns().add(UiHelper.column("ID", 70, Staff::getStaffId));
        staffTable.getColumns().add(UiHelper.column("Role", 95, s -> s.getClass().getSimpleName()));
        staffTable.getColumns().add(UiHelper.column("Name", 150, Staff::getName));
        staffTable.getColumns().add(UiHelper.column("Department", 130, Staff::getDepartment));
        staffTable.getColumns().add(UiHelper.column("Max Aid", 125, s -> s.getDegreeOfAid().name()));
        staffTable.getColumns().add(UiHelper.column("Consult", 65, s -> s.getConsultTime() + "m"));
        staffTable.getColumns().add(UiHelper.column("Details", 175, this::describeStaffDetails));
        staffTable.getColumns().add(UiHelper.column("Status", 90, s -> s.isAvailable() ? "Available" : "Busy"));
        staffTable.setPlaceholder(new Label("No staff added yet."));

        Button toggleStaffBtn = new Button("Toggle Selected Staff Availability");
        toggleStaffBtn.setOnAction(ev -> handleToggleStaff());

        VBox.setVgrow(staffTable, Priority.ALWAYS);
        VBox rightTable = new VBox(8, UiHelper.sectionTitle("Clinic Staff Roster"), staffTable, toggleStaffBtn);
        HBox.setHgrow(rightTable, Priority.ALWAYS);

        updateRoleFields();
        return new HBox(14, leftForm, rightTable);
    }

    private void updateRoleFields() {
        String role = roleBox.getValue();
        boolean isNurse = "NURSE".equals(role);
        boolean isDoctor = "DOCTOR".equals(role);

        aidBox.setDisable(isDoctor);
        if (isDoctor) {
            aidBox.setValue(DegreeOfAid.ADVANCED_CARE);
        }
        nurseStationBox.setDisable(!isNurse);
        doctorOfficeBox.setDisable(!isDoctor);
        extraTextField.setDisable(isNurse);

        if (isNurse) {
            extraTextField.setPromptText("N/A for Nurse");
            flagCheckBox.setText("Triage Nurse");
        } else if (isDoctor) {
            extraTextField.setPromptText("License # (e.g. GMA-100)");
            flagCheckBox.setText("Can Authorize Transfer");
        } else {
            extraTextField.setPromptText("Specialization (e.g. Cardiology)");
            flagCheckBox.setText("Requires Referral");
        }
    }

    private void handleAddRoom() {
        String num = roomNumField.getText().trim();
        if (num.isEmpty()) {
            app.showStatus("Enter a room number.");
            return;
        }
        for (Room existing : clinic.getRooms()) {
            if (existing.getRoomNum().equalsIgnoreCase(num)) {
                app.showStatus("Room " + num + " already exists.");
                return;
            }
        }
        try {
            clinic.getRooms().add(new Room(num, roomTypeBox.getValue(), true));
            roomNumField.clear();
            app.refreshAll();
            app.showStatus("Added room " + num + ".");
        } catch (IllegalArgumentException ex) {
            app.showStatus(ex.getMessage());
        }
    }

    private void handleToggleRoom() {
        Room selected = roomsTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            app.showStatus("Select a room first.");
            return;
        }
        selected.setAvailable(!selected.isAvailable());
        app.refreshAll();
        app.showStatus("Room " + selected.getRoomNum() + " is now " + (selected.isAvailable() ? "Available" : "Occupied") + ".");

    }

    private void handleAddStaff() {
        String id = staffIdField.getText().trim();
        String name = staffNameField.getText().trim();
        if (id.isEmpty() || name.isEmpty()) {
            app.showStatus("Staff ID and Name are required.");
            return;
        }
        for (Staff existing : clinic.getStaff()) {
            if (existing.getStaffId().equalsIgnoreCase(id)) {
                app.showStatus("Staff ID " + id + " already exists.");
                return;
            }
        }

        String phone = staffPhoneField.getText().trim();
        String email = staffEmailField.getText().trim();
        String dept = staffDeptField.getText().trim();
        Date dob = new Date(788918400000L);
        String role = roleBox.getValue();

        Staff member;
        try {
            if ("NURSE".equals(role)) {
                member = new Nurse(name, id, phone, email, dept,
                        aidBox.getValue(), dob, flagCheckBox.isSelected(), nurseStationBox.getValue());
            } else if ("DOCTOR".equals(role)) {
                member = new Doctor(name, id, phone, email, dept,
                        dob, doctorOfficeBox.getValue(), extraTextField.getText(), flagCheckBox.isSelected());
            } else {
                member = new Specialist(name, id, phone, email, dept,
                        aidBox.getValue(), dob, extraTextField.getText(), flagCheckBox.isSelected());
            }
        } catch (IllegalArgumentException ex) {
            app.showStatus(ex.getMessage());
            return;
        }

        clinic.getStaff().add(member);
        staffIdField.clear();
        staffNameField.clear();
        extraTextField.clear();
        app.refreshAll();
        app.showStatus("Added " + role.toLowerCase() + " " + name + ".");
    }

    private void handleToggleStaff() {
        Staff selected = staffTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            app.showStatus("Select a staff member first.");
            return;
        }
        selected.setAvailable(!selected.isAvailable());
        app.refreshAll();
        app.showStatus(selected.getName() + " is now " + (selected.isAvailable() ? "Available" : "Busy") + ".");
    }

    private String describeStaffDetails(Staff s) {
        if (s instanceof Nurse n) {
            return (n.isTriageNurse() ? "Triage | " : "") + n.getAssignment();
        } else if (s instanceof Doctor d) {
            String office = d.getOffice() == null ? "No Office" : d.getOffice().getRoomNum();
            return "Lic: " + d.getLicenseNumber() + " | " + office;
        } else if (s instanceof Specialist sp) {
            return sp.getSpecialization() + (sp.requiresReferral() ? " (Referral)" : "");
        }
        return "";
    }

    public void refresh() {
        roomsTable.getItems().setAll(clinic.getRooms());
        staffTable.getItems().setAll(clinic.getStaff());
        doctorOfficeBox.getItems().setAll(clinic.getRooms());
        roomsTable.refresh();
        staffTable.refresh();
    }
}
