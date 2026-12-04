package clinic.model;

import java.util.Date;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public abstract class Person {
    private String name;
    private String phoneNumber;
    private String emailAddress;
    private Date dateOfBirth;
    private static final Pattern MAIL_REGEX_PATTERN = Pattern.compile("^[A-Z0-9._%+-]+@[A-Z0-9.-]+\\.[A-Z]{2,6}$", Pattern.CASE_INSENSITIVE);
    private static final Pattern PHONE_REGEX_PATTERN = Pattern.compile("^(\\d{10}|\\+\\d{12})$");

    Person() {}

    Person(String name, String id, String phoneNumber, String emailAddress, Date dateOfBirth) {
        setName(name);
        setPhoneNumber(phoneNumber);
        setEmailAddress(emailAddress);
        this.dateOfBirth = dateOfBirth;
    }

    public String getName() { return name; }
    public String getPhoneNumber() { return phoneNumber; }
    public String getEmailAddress() { return emailAddress; }
    public Date getDateOfBirth() { return dateOfBirth; }

    public final void setName(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Name cannot be blank or null.");
        }
        this.name = name.strip().replaceAll("\\s+", " ");
    }

    public final void setPhoneNumber(String phoneNumber) {
        if (phoneNumber == null || !validateNumber(phoneNumber.strip())) {
            throw new IllegalArgumentException("Invalid phone number.");
        }
        this.phoneNumber = phoneNumber.strip();
    }

    public final void setEmailAddress(String emailAddress) {
        if (emailAddress == null || !validateEmail(emailAddress.strip())) {
            throw new IllegalArgumentException("Invalid email address.");
        }
        this.emailAddress = emailAddress.strip();
    }

    public void setDateOfBirth(Date dateOfBirth) {
        this.dateOfBirth = dateOfBirth;
    }

    private static boolean validateNumber(String s) {
        Matcher match = PHONE_REGEX_PATTERN.matcher(s);
        return match.matches();
    }

    private static boolean validateEmail(String s) {
        Matcher match = MAIL_REGEX_PATTERN.matcher(s);
        return match.matches();
    }
}
