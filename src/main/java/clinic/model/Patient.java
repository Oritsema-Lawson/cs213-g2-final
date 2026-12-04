package clinic.model;

import java.time.LocalDateTime;
import java.util.Date;

public class Patient extends Person {

    private String patientId;
    private TriageAssessment assessment;
    private String classification;
    private LocalDateTime arrivalTime;

    public Patient(String name, String id, String phoneNumber, String emailAddress,
                   Date dateOfBirth, String patientId, TriageAssessment assessment, String classification) {
        super(name, id, phoneNumber, emailAddress, dateOfBirth);
        setPatientId(patientId);
        this.assessment = assessment;
        setClassification(classification);
        this.arrivalTime = LocalDateTime.now();
    }

    public String getPatientId() { return patientId; }
    public TriageAssessment getAssessment() { return assessment; }
    public String getClassification() { return classification; }
    public LocalDateTime getArrivalTime() { return arrivalTime; }

    public final void setPatientId(String patientId) {
        if (patientId == null || patientId.isBlank()) {
            throw new IllegalArgumentException("Patient ID cannot be blank or null.");
        }
        this.patientId = patientId.strip();
    }

    public void setAssessment(TriageAssessment assessment) {
        this.assessment = assessment;
    }

    public final void setClassification(String classification) {
        this.classification = classification == null ? "" : classification.strip();
    }

    public void setArrivalTime(LocalDateTime arrivalTime) {
        this.arrivalTime = arrivalTime;
    }

    @Override
    public String toString() {
        return patientId + " - " + getName();
    }
}
