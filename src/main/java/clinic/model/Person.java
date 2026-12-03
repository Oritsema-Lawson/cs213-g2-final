package  clinic.model;

import java.time.LocalDate;
import java.util.Date;

public abstract class Person {
    private String name;
    private String getId;
    private String phoneNumber;
    private String emailAddress;
    private LocalDate dateOfBirth;
    
    Person(){}
    Person(String name, String getId, String phoneNumber, String emailAddress, LocalDate dateOfBirth) {
        setName(name);
        setGetId(getId);
        setPhoneNumber(phoneNumber);
        setEmailAddress(emailAddress);
        setDateOfBirth(dateOfBirth);
    }

    public String getName() { return name; }
    public String getId() {return getId; }
    public String getPhoneNumber() { return phoneNumber; }
    public String getEmailAddress() { return emailAddress; }
    public Date getDateOfBirth() { return dateOfBirth; }

    
    public void setName(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Name cannot be blank");
        }
        this.name = name.trim();
    }

    public void setGetId (String getId){
        if (getId == null || getId.isBlank()){
            throw new IllegalArgumentException("Id cannot be blank");
        }
        this.getId = getId.trim();
    }

    public void setPhoneNumber(String phoneNumber) {
        if (phoneNumber == null || !phoneNumber.matches("\\+?[0-9]{9,15}")) {
            throw new IllegalArgumentException("Invalid Phone Number");
        }
        this.phoneNumber = phoneNumber;
    }

    
    public void setEmailAddress(String emailAddress) {
        if (emailAddress == null || !emailAddress.endsWith("@gmail.com")) {
            throw new IllegalArgumentException("Invalid email address.");
        }
        this.emailAddress = emailAddress;
    }

    @Override
    public String toString() { return name + " (" + getId + ")"; }
}
