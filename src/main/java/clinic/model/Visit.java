package clinic.model;

import java.time.LocalDateTime;

import clinic.model.enums.AppointmentStatus;

public class Visit {
    private final String visitId;
    private final Patient patient;
    private final Staff attendingStaff;
    private final Room room;
    private final Appointment appointment;
    private final LocalDateTime checkInTime;
    private String clinicalNotes;
    private boolean active;

    public Visit(String visitId, Patient patient, Staff attendingStaff, Room room, Appointment linkedAppointment) {
        if (visitId == null || visitId.isBlank()) {
            throw new IllegalArgumentException("Visit ID cannot be blank or null.");
        }
        this.visitId = visitId.strip();
        this.patient = patient;
        this.attendingStaff = attendingStaff;
        this.room = room;
        this.appointment = linkedAppointment;
        this.checkInTime = LocalDateTime.now();
        this.clinicalNotes = "";
        this.active = true;
    }

    public boolean isWalkIn() {
        return appointment == null;
    }

    public void addClinicalNotes(String notes) {
        if (notes == null || notes.isBlank())
            return;
        
        if (this.clinicalNotes.isEmpty()) {
            this.clinicalNotes = notes.trim();
        } else {
            this.clinicalNotes = this.clinicalNotes + "\n" + notes.trim();
        }
    }

    public void completeVisit() {
        this.active = false;
        if (attendingStaff != null) {
            attendingStaff.setAvailable(true);
        }
        if (room != null) {
            room.setAvailable(true);
        }
        if (appointment != null) {
            appointment.setStatus(AppointmentStatus.COMPLETED);
        }
        if (patient != null) {
            patient.setClassification("DISCHARGED");
        }
    }

    public String getVisitId() { return visitId; }
    public Patient getPatient() { return patient; }
    public Staff getAttendingStaff() { return attendingStaff; }
    public Room getRoom() { return room; }
    public Appointment getLinkedAppointment() { return appointment; }
    public LocalDateTime getCheckInTime() { return checkInTime; }
    public String getClinicalNotes() { return clinicalNotes; }
    public boolean isActive() { return active; }

    public void setClinicalNotes(String clinicalNotes) {
        this.clinicalNotes = clinicalNotes == null ? "" : clinicalNotes.strip();
    }

    @Override
    public String toString() {
        return visitId + " - " + (patient != null ? patient.getName() : "Unknown");
    }
}
