package clinic.service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Date;
import java.util.stream.Collectors;

import clinic.exceptions.InvalidAssessmentException;
import clinic.exceptions.RoomUnavailableException;
import clinic.exceptions.SchedulingClashException;
import clinic.model.Appointment;
import clinic.model.Doctor;
import clinic.model.Nurse;
import clinic.model.Patient;
import clinic.model.Room;
import clinic.model.Specialist;
import clinic.model.Staff;
import clinic.model.TriageAssessment;
import clinic.model.Visit;
import clinic.model.enums.AppointmentStatus;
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
        if (patient == null) {
            return false;
        }
        if (!patients.contains(patient)) {
            patients.add(patient);
        }

        TriageAssessment assessment = triageAssessor.createAssessment(a, b, c, d, e);
        patient.setAssessment(assessment);
        patient.setArrivalTime(LocalDateTime.now());
        patient.setClassification(triageAssessor.classify(assessment).name());

        triageQueue.remove(patient);
        triageQueue.enqueue(patient);
        return true;
    }

    public Visit allocateNextWalkInVisit() throws RoomUnavailableException, InvalidAssessmentException {
        Patient nextPatient = triageQueue.peek();

        if (nextPatient == null)
            return null;

        DegreeOfAid requiredAid = triageAssessor.recommendAid(nextPatient.getAssessment());
        ArrayList<Staff> availableStaff = findAvailableStaff(requiredAid);

        if (availableStaff.isEmpty())
            throw new RoomUnavailableException("No available staff qualified for " + requiredAid.name() + ".");

        RoomType roomType = switch (requiredAid) {
            case BASIC_CARE -> RoomType.CONSULTATION_ROOM;
            case ADVANCED_CARE -> RoomType.TREATMENT_ROOM;
            case IMMEDIATE_CARE -> RoomType.TREATMENT_ROOM;
            case TRANSFER -> RoomType.EMERGENCY_HOLD;
        };

        ArrayList<Room> availableRooms = findAvailableRoom(roomType);
        if (availableRooms.isEmpty()) {
            for (Room r : rooms) {
                if (r.isAvailable()) {
                    availableRooms.add(r);
                }
            }
        }

        if (availableRooms.isEmpty())
            throw new RoomUnavailableException("No available rooms for " + roomType + ".");
        

        Staff assignedStaff = availableStaff.get(0);
        Room assignedRoom = availableRooms.get(0);

        triageQueue.dequeue();
        assignedStaff.setAvailable(false);
        assignedRoom.setAvailable(false);
        nextPatient.setClassification("IN_VISIT");

        String visitId = "V" + (visits.size() + 1);
        Visit visit = new Visit(visitId, nextPatient, assignedStaff, assignedRoom, null);
        visits.add(visit);
        return visit;
    }

    public Visit startAppointmentVisit(Appointment appointment) throws RoomUnavailableException {
        if (appointment == null) {
            return null;
        }
        Staff assignedStaff = appointment.getAssignedStaff();
        Room assignedRoom = appointment.getAssignedRoom();

        if (!assignedRoom.isAvailable()) {
            throw new RoomUnavailableException("Room " + assignedRoom.getRoomNum() + " is currently occupied.");
        }
        if (!assignedStaff.isAvailable()) {
            throw new RoomUnavailableException("Staff " + assignedStaff.getName() + " is currently busy.");
        }

        assignedStaff.setAvailable(false);
        assignedRoom.setAvailable(false);
        appointment.setStatus(AppointmentStatus.CONFIRMED);
        triageQueue.remove(appointment.getPatient());
        appointment.getPatient().setClassification("IN_VISIT");

        String visitId = "V" + (visits.size() + 1);
        Visit visit = new Visit(visitId, appointment.getPatient(), assignedStaff, assignedRoom, appointment);
        visits.add(visit);
        return visit;
    }

    public ArrayList<Staff> findAvailableStaff(DegreeOfAid req) {
        return staff.stream()
                .filter(x -> x.isAvailable() && x.canProvideAid(req))
                .collect(Collectors.toCollection(ArrayList::new));
    }

    public ArrayList<Room> findAvailableRoom(RoomType type) {
        return rooms.stream()
                .filter(x -> x.isAvailable() && x.getRoomType() == type)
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

    public void saveAllData() {
        if (database == null)
            return;
        
        database.saveRooms(rooms);
        database.savePatients(patients);
        database.saveStaff(staff);
        database.saveAppointments(appointmentManager.getAppointments());
    }

    public void loadAllData() {
        if (database == null) 
            return;
        
        this.rooms = new ArrayList<>(database.loadRooms());
        this.patients = new ArrayList<>(database.loadPatients());
        this.staff = new ArrayList<>(database.loadStaff(this.rooms));
        this.appointmentManager.setAppointments(database.loadAppointments(this.patients, this.staff, this.rooms));
        this.visits.clear();

        this.triageQueue = new TriageQueue(this.triageAssessor);
        for (Patient p : this.patients) {
            String cls = p.getClassification();
            boolean complete = "IN_VISIT".equals(cls) || "DISCHARGED".equals(cls);

            if (p.getAssessment() != null && !complete)
                this.triageQueue.enqueue(p);
        }
    }

    // Method below is AI generated, just in the interest of "I don't really feel like writing sample data by hand"
    public void loadSampleData() {
        rooms.clear();
        staff.clear();
        patients.clear();
        visits.clear();
        triageQueue = new TriageQueue(triageAssessor);
        appointmentManager.setAppointments(new ArrayList<>());

        Room r1 = new Room("C-101", RoomType.CONSULTATION_ROOM, true);
        Room r2 = new Room("T-201", RoomType.TREATMENT_ROOM, true);
        Room r3 = new Room("E-301", RoomType.EMERGENCY_HOLD, true);
        Room r4 = new Room("W-401", RoomType.INPATIENT_STAY, true);
        rooms.add(r1);
        rooms.add(r2);
        rooms.add(r3);
        rooms.add(r4);

        Nurse n1 = new Nurse("Grace Mensah", "N-01", "0241112222", "grace@gmail.com",
                "Triage", DegreeOfAid.BASIC_CARE, new Date(915148800000L), true, RoomType.CONSULTATION_ROOM);
        Doctor d1 = new Doctor("Dr. Kwame Osei", "D-01", "0203334444", "kwame@gmail.com",
                "General Medicine", new Date(631152000000L), r1, "GMA-4421", true);
        Specialist s1 = new Specialist("Dr. Ama Boateng", "S-01", "0556667777", "ama@gmail.com",
                "Emergency & Trauma", DegreeOfAid.TRANSFER, new Date(567993600000L), "Emergency Care", false);
        staff.add(n1);
        staff.add(d1);
        staff.add(s1);

        try 
        {
            Patient p1 = new Patient("Kofi Asante", "P-101", "0249990000", "kofi@gmail.com",
                    new Date(978307200000L), "P-101", null, "");
            registerAndTriagePatient(p1, 1, 2, 1, 0, 1);

            Patient p2 = new Patient("Esi Owusu", "P-102", "0508887777", "esi@gmail.com",
                    new Date(1041379200000L), "P-102", null, "");
            registerAndTriagePatient(p2, 5, 5, 4, 2, 1);

            Patient p3 = new Patient("Yaw Appiah", "P-103", "0275554444", "yaw@gmail.com",
                    new Date(883612800000L), "P-103", null, "Scheduled");
            patients.add(p3);

            LocalDateTime tomorrowMorning = LocalDateTime.now().plusDays(1).withHour(10).withMinute(0).withSecond(0).withNano(0);
            appointmentManager.bookAppointment(p3, d1, r1, tomorrowMorning);
        } 
        catch (InvalidAssessmentException | SchedulingClashException ex) 
        {

        }
    }
}
