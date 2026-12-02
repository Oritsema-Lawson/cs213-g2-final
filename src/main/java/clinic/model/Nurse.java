package  clinic.model;

import java.util.Date;

import clinic.exceptions.InvalidAssessmentException;
import clinic.service.TriageAssessor;

import  clinic.model.enums.DegreeOfAid;
import  clinic.model.enums.RoomType;

public class Nurse extends Staff {
    private boolean isTriageNurse;
    private RoomType assignment;

    public Nurse() {}

    public Nurse(String name, String staffId, String phoneNumber, String emailAddress, String department,
            DegreeOfAid degreeOfAid, Date dateOfBirth, boolean isTriageNurse, RoomType assignment) {
        super(name, staffId, phoneNumber, emailAddress, department, degreeOfAid, dateOfBirth, 15);
        this.isTriageNurse = isTriageNurse;
        this.assignment = assignment;
    }

    public boolean isTriageNurse() { return isTriageNurse; }
    public RoomType getAssignment() { return assignment; }


    public void setTriageNurse(boolean isTriageNurse) {
        this.isTriageNurse = isTriageNurse;
    }

    public void setAssignment(RoomType assignment) {
        this.assignment = assignment;
    }

    public void assessPatient(Patient patient, int a, int b, int c, int d, int e)
            throws InvalidAssessmentException {
        if (!isTriageNurse) {
            throw new IllegalStateException("Only a triage nurse can record an assessment");
        }
        if (patient == null) {
            throw new IllegalArgumentException("Patient is required");
        }
        TriageAssessor assessor = new TriageAssessor();
        patient.setAssessment(assessor.createAssessment(a, b, c, d, e));
        // Integration point: Clinic registers the patient and adds them to the triage queue.
    }

}
