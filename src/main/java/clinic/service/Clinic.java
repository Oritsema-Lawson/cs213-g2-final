package clinic.service;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import clinic.exceptions.InvalidAssessmentException;
import clinic.model.Appointment;
import clinic.model.Patient;
import clinic.model.Room;
import clinic.model.Staff;
import clinic.model.Visit;
import clinic.model.enums.DegreeOfAid;
import clinic.model.enums.RoomType;
import clinic.persistence.IDatabase;

public class Clinic {
    private String clinicName;
    private ArrayList<Patient> patients;
    private ArrayList<Staff> staff;
    private ArrayList<Room> rooms;
    private ArrayList<Visit> visits;
    private TriageQueue triageQueue;
    private TriageAssessor triageAssessor;
    private AppointmentManager appointmentManager;
    private IDatabase database;

    public Clinic(String clinicName, IDatabase database) {
        this.clinicName = clinicName;
        this.database = database;
        this.patients = new ArrayList<>();
        this.staff = new ArrayList<>();
        this.rooms = new ArrayList<>();
        this.visits = new ArrayList<>();
        this.appointmentManager = new AppointmentManager();
        this.triageAssessor = new TriageAssessor();
        this.triageQueue = new TriageQueue(this.triageAssessor);
    }

    public boolean registerAndTriagePatient(Patient patient, int a, int b, int c, int d, int e) throws InvalidAssessmentException {
        if(patient == null)
            return false;

        patients.add(patient);

        patient.setAssessment(triageAssessor.createAssessment(a, b, c, d, e));
        triageQueue.enqueue(patient);
        return true;
    }

    public ArrayList<Staff> findAvailableStaff(DegreeOfAid req) {
        return staff.stream().filter(x -> x.canProvideAid(req))
                    .collect(Collectors.toCollection(ArrayList::new));
    }

    public ArrayList<Room> findAvailableRoom(RoomType type) {
        return rooms.stream().filter(x -> x.getRoomType() == type)
                    .collect(Collectors.toCollection(ArrayList::new));
    }

    public String getClinicName() { return clinicName; }
    public ArrayList<Patient> getPatients() { return patients; }
    public ArrayList<Staff> getStaff() { return staff; }
    public ArrayList<Room> getRooms() { return rooms; }
    public ArrayList<Visit> getVisits() { return visits; }
    public TriageQueue getTriageQueue() { return triageQueue; }
    public TriageAssessor getTriageAssessor() { return triageAssessor; }
    public AppointmentManager getAppointmentManager() { return appointmentManager; }
    public IDatabase getDatabase() { return database; }

    public void saveAllData() throws IOException {
        if (database == null) 
            return;

        database.saveRooms(rooms);
        database.savePatients(patients);
        database.saveStaff(staff);
        database.saveAppointments(appointmentManager.getAppointments());
    }

    public void loadAllData() throws IOException {
        if (database == null) 
            return;

        // Load independent entities first, then dependent ones so IDs resolve cleanly
        this.rooms = new ArrayList<>(database.loadRooms());
        this.patients = new ArrayList<>(database.loadPatients());
        this.staff = new ArrayList<>(database.loadStaff(this.rooms));

        List<Appointment> loadedAppointments = database.loadAppointments(this.patients, this.staff, this.rooms);
        this.appointmentManager.setAppointments(loadedAppointments);
    }
}
