package  clinic.model;

import java.time.LocalDate;
import java.util.Date;
import java.time.Duration;

import  clinic.model.enums.DegreeOfAid;

public abstract class Staff extends Person {
    private boolean available; 
    private DegreeOfAid maxDegreeOfAid;
    
    public Staff(){}
    
    public Staff(String name, String id, String phoneNumber, String emailAddress, LocalDate dateOfBirth, DegreeOfAid maxDegreeOfAid) {
        super(name, id, phoneNumber, emailAddress, dateOfBirth);
        
        if (maxDegreeOfAid == null || maxDegreeOfAid == DegreeOfAid.TRANSFER_TO_ER){
            throw new IllegalArgumentException("Staff's degree of aid must be basic, advanced and intermediate");
        }
        this.maxDegreeOfAid = maxDegreeOfAid;
        this.available = true;
    }
  

    public DegreeOfAid getMaxDegreeOfAid() { return maxDegreeOfAid; }
    public boolean available() { return available(); }

    public void markOnDuty() {available = true;}
    public void markOffDuty() {available = false;}

    //can a staff treat a patient with this level of care
    public boolean canHandle(DegreeOfAid aid) {
        if(aid == null || aid == DegreeOfAid.TRANSFER_TO_ER){
        return false;
        }
        return aid.compareTo(maxDegreeOfAid) <= 0;
    }
    public abstract Duration getConsultationDuration();
    public abstract boolean requiresSpecialistReferral();
    public abstract String getRole();

    @Override
    public String toString() {
        return getRole() + ": " + super.toString()
                + (available ? " [on duty]" : " [off duty]");
    }

    public boolean canProvideAid(DegreeOfAid degreeOfAid) {
        return this.degreeOfAid.ordinal() >= degreeOfAid.ordinal() ? true : false;
    }

    public void setConsultTime(int consultTime) {
        this.consultTime = consultTime;
    }

    @Override
    public String toString() {
        return staffId + " - " + getName() + " (" + getClass().getSimpleName() + ")";
    }
}