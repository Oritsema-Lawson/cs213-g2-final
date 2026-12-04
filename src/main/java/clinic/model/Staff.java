package clinic.model;

import java.util.Date;

import clinic.model.enums.DegreeOfAid;

public abstract class Staff extends Person {
    private String staffId;
    private String department;
    private boolean available;
    private int consultTime;
    private DegreeOfAid degreeOfAid;

    public Staff() {}

    public Staff(String name, String staffId, String phoneNumber, String emailAddress,
                 String department, DegreeOfAid degreeOfAid, Date dateOfBirth, int consultTime) {
        super(name, staffId, phoneNumber, emailAddress, dateOfBirth);
        setStaffId(staffId);
        setDepartment(department);
        setConsultTime(consultTime);
        this.degreeOfAid = degreeOfAid;
        this.available = true;
    }

    public String getStaffId() { return staffId; }
    public String getDepartment() { return department; }
    public DegreeOfAid getDegreeOfAid() { return degreeOfAid; }
    public boolean isAvailable() { return available; }
    public int getConsultTime() { return consultTime; }

    public final void setStaffId(String staffId) {
        if (staffId == null || staffId.isBlank()) {
            throw new IllegalArgumentException("Staff ID cannot be blank or null.");
        }
        this.staffId = staffId.strip();
    }

    public final void setDepartment(String department) {
        this.department = department == null ? "" : department.strip().toUpperCase();
    }

    public void setAvailable(boolean available) {
        this.available = available;
    }

    public boolean canProvideAid(DegreeOfAid requiredAid) {
        if (this.degreeOfAid == null || requiredAid == null) {
            return false;
        }
        return this.degreeOfAid.ordinal() >= requiredAid.ordinal();
    }

    public final void setConsultTime(int consultTime) {
        if (consultTime <= 0) {
            throw new IllegalArgumentException("Consultation time must be positive.");
        }
        this.consultTime = consultTime;
    }

    @Override
    public String toString() {
        return staffId + " - " + getName() + " (" + getClass().getSimpleName() + ")";
    }
}
