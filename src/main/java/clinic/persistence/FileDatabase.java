package clinic.persistence;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import clinic.model.Appointment;
import clinic.model.Doctor;
import clinic.model.Nurse;
import clinic.model.Patient;
import clinic.model.Room;
import clinic.model.Specialist;
import clinic.model.Staff;
import clinic.model.TriageAssessment;
import clinic.model.enums.AppointmentStatus;
import clinic.model.enums.DegreeOfAid;
import clinic.model.enums.RoomType;

// Uses CSV file persistence
public class FileDatabase implements IDatabase {

    private static final String ROOMS_FILE = "rooms.csv";
    private static final String PATIENTS_FILE = "patients.csv";
    private static final String STAFF_FILE = "staff.csv";
    private static final String APPOINTMENTS_FILE = "appointments.csv";

    private static final String ROOMS_HEADER = "roomNum,roomType,available";
    private static final String PATIENTS_HEADER = "patientId,name,phoneNumber,emailAddress,dateOfBirth,classification,arrivalTime,aScore,bScore,cScore,dScore,eScore";
    private static final String STAFF_HEADER = "staffType,staffId,name,phoneNumber,emailAddress,dateOfBirth,department,degreeOfAid,available,consultTime,"
            + "isTriageNurse,assignment,officeRoomNum,licenseNumber,canAuthorizeTransfer,specialization,requiresReferral";
    private static final String APPOINTMENTS_HEADER = "appointmentId,patientId,staffId,roomNum,startTime,endTime,status";

    private final Path dataDirectory;

    public FileDatabase(String directoryPath) {
        this(Path.of(Objects.requireNonNull(directoryPath, "directoryPath cannot be null")));
    }

    public FileDatabase(Path dataDirectory) {
        this.dataDirectory = Objects.requireNonNull(dataDirectory, "dataDirectory cannot be null");
    }

    public Path getDataDirectory() {
        return dataDirectory;
    }

    @Override
    public void saveRooms(List<Room> rooms) throws IOException {
        List<String> lines = new ArrayList<>();
        lines.add(ROOMS_HEADER);

        if (rooms != null) {
            for (Room room : rooms) {
                if (room == null) {
                    continue;
                }
                lines.add(toCsvLine(
                        room.getRoomNum(),
                        enumToString(room.getRoomType()),
                        Boolean.toString(room.isAvailable())));
            }
        }

        writeLines(dataDirectory.resolve(ROOMS_FILE), lines);
    }

    @Override
    public List<Room> loadRooms() throws IOException {
        List<Room> rooms = new ArrayList<>();
        for (List<String> row : readCsvRecords(dataDirectory.resolve(ROOMS_FILE))) {
            if (row.size() < 3) {
                continue;
            }
            String roomNum = row.get(0);
            RoomType roomType = parseEnum(RoomType.class, row.get(1));
            boolean available = Boolean.parseBoolean(row.get(2));
            rooms.add(new Room(roomNum, roomType, available));
        }
        return rooms;
    }

    @Override
    public void savePatients(List<Patient> patients) throws IOException {
        List<String> lines = new ArrayList<>();
        lines.add(PATIENTS_HEADER);

        if (patients != null) {
            for (Patient patient : patients) {
                if (patient == null) {
                    continue;
                }
                TriageAssessment assessment = patient.getAssessment();
                lines.add(toCsvLine(
                        patient.getPatientId(),
                        patient.getName(),
                        patient.getPhoneNumber(),
                        patient.getEmailAddress(),
                        dateToString(patient.getDateOfBirth()),
                        patient.getClassification(),
                        dateTimeToString(patient.getArrivalTime()),
                        assessment != null ? Integer.toString(assessment.aScore) : "",
                        assessment != null ? Integer.toString(assessment.bScore) : "",
                        assessment != null ? Integer.toString(assessment.cScore) : "",
                        assessment != null ? Integer.toString(assessment.dScore) : "",
                        assessment != null ? Integer.toString(assessment.eScore) : ""));
            }
        }

        writeLines(dataDirectory.resolve(PATIENTS_FILE), lines);
    }

    @Override
    public List<Patient> loadPatients() throws IOException {
        List<Patient> patients = new ArrayList<>();
        for (List<String> row : readCsvRecords(dataDirectory.resolve(PATIENTS_FILE))) {
            if (row.size() < 12) {
                continue;
            }
            String patientId = row.get(0);
            String name = row.get(1);
            String phoneNumber = emptyToNull(row.get(2));
            String emailAddress = emptyToNull(row.get(3));
            Date dateOfBirth = parseDate(row.get(4));
            String classification = emptyToNull(row.get(5));
            LocalDateTime arrivalTime = parseDateTime(row.get(6));

            TriageAssessment assessment = null;
            if (!row.get(7).isEmpty()) {
                assessment = new TriageAssessment(
                        Integer.parseInt(row.get(7)),
                        Integer.parseInt(row.get(8)),
                        Integer.parseInt(row.get(9)),
                        Integer.parseInt(row.get(10)),
                        Integer.parseInt(row.get(11)));
            }

            Patient patient = new Patient(
                    name, patientId, phoneNumber, emailAddress,
                    dateOfBirth, patientId, assessment, classification);
            patient.setArrivalTime(arrivalTime);
            patients.add(patient);
        }
        return patients;
    }

    @Override
    public void saveStaff(List<Staff> staff) throws IOException {
        List<String> lines = new ArrayList<>();
        lines.add(STAFF_HEADER);

        if (staff != null) {
            for (Staff member : staff) {
                if (member == null) {
                    continue;
                }
                String staffType;
                String isTriageNurse = "";
                String assignment = "";
                String officeRoomNum = "";
                String licenseNumber = "";
                String canAuthorizeTransfer = "";
                String specialization = "";
                String requiresReferral = "";

                if (member instanceof Nurse nurse) {
                    staffType = "NURSE";
                    isTriageNurse = Boolean.toString(nurse.isTriageNurse());
                    assignment = enumToString(nurse.getAssignment());
                } else if (member instanceof Doctor doctor) {
                    staffType = "DOCTOR";
                    officeRoomNum = doctor.getOffice() != null ? doctor.getOffice().getRoomNum() : "";
                    licenseNumber = doctor.getLicenseNumber();
                    canAuthorizeTransfer = Boolean.toString(doctor.isCanAuthorizeTransfer());
                } else if (member instanceof Specialist specialist) {
                    staffType = "SPECIALIST";
                    specialization = specialist.getSpecialization();
                    requiresReferral = Boolean.toString(specialist.requiresReferral());
                } else {
                    throw new IOException("Unsupported Staff subclass: " + member.getClass().getName());
                }

                lines.add(toCsvLine(
                        staffType,
                        member.getStaffId(),
                        member.getName(),
                        member.getPhoneNumber(),
                        member.getEmailAddress(),
                        dateToString(member.getDateOfBirth()),
                        member.getDepartment(),
                        enumToString(member.getDegreeOfAid()),
                        Boolean.toString(member.isAvailable()),
                        Integer.toString(member.getConsultTime()),
                        isTriageNurse,
                        assignment,
                        officeRoomNum,
                        licenseNumber,
                        canAuthorizeTransfer,
                        specialization,
                        requiresReferral));
            }
        }

        writeLines(dataDirectory.resolve(STAFF_FILE), lines);
    }

    @Override
    public List<Staff> loadStaff(List<Room> rooms) throws IOException {
        Map<String, Room> roomsByNum = indexRooms(rooms);
        List<Staff> staff = new ArrayList<>();

        for (List<String> row : readCsvRecords(dataDirectory.resolve(STAFF_FILE))) {
            if (row.size() < 17) {
                continue;
            }
            String staffType = row.get(0);
            String staffId = row.get(1);
            String name = row.get(2);
            String phoneNumber = emptyToNull(row.get(3));
            String emailAddress = emptyToNull(row.get(4));
            Date dateOfBirth = parseDate(row.get(5));
            String department = emptyToNull(row.get(6));
            DegreeOfAid degreeOfAid = parseEnum(DegreeOfAid.class, row.get(7));
            boolean available = Boolean.parseBoolean(row.get(8));
            int consultTime = Integer.parseInt(row.get(9));

            Staff member;
            switch (staffType) {
                case "NURSE" -> {
                    boolean isTriageNurse = Boolean.parseBoolean(row.get(10));
                    RoomType assignment = parseEnum(RoomType.class, row.get(11));
                    member = new Nurse(
                            name, staffId, phoneNumber, emailAddress, department,
                            degreeOfAid, dateOfBirth, isTriageNurse, assignment);
                }
                case "DOCTOR" -> {
                    String officeRoomNum = row.get(12);
                    Room office = officeRoomNum.isEmpty() ? null : roomsByNum.get(officeRoomNum);
                    String licenseNumber = emptyToNull(row.get(13));
                    boolean canAuthorizeTransfer = Boolean.parseBoolean(row.get(14));
                    member = new Doctor(
                            name, staffId, phoneNumber, emailAddress, department,
                            dateOfBirth, office, licenseNumber, canAuthorizeTransfer);
                }
                case "SPECIALIST" -> {
                    String specialization = emptyToNull(row.get(15));
                    boolean requiresReferral = Boolean.parseBoolean(row.get(16));
                    member = new Specialist(
                            name, staffId, phoneNumber, emailAddress, department,
                            degreeOfAid, dateOfBirth, specialization, requiresReferral);
                }
                default -> {
                    System.err.println("Skipping unknown staffType in " + STAFF_FILE + ": " + staffType);
                    continue;
                }
            }

            member.setAvailable(available);
            member.setConsultTime(consultTime);
            staff.add(member);
        }

        return staff;
    }

    @Override
    public void saveAppointments(List<Appointment> appointments) throws IOException {
        List<String> lines = new ArrayList<>();
        lines.add(APPOINTMENTS_HEADER);

        if (appointments != null) {
            for (Appointment appointment : appointments) {
                if (appointment == null) {
                    continue;
                }
                String patientId = appointment.getPatient() != null ? appointment.getPatient().getPatientId() : "";
                String staffId = appointment.getAssignedStaff() != null ? appointment.getAssignedStaff().getStaffId()
                        : "";
                String roomNum = appointment.getAssignedRoom() != null ? appointment.getAssignedRoom().getRoomNum()
                        : "";

                lines.add(toCsvLine(
                        appointment.getAppointmentId(),
                        patientId,
                        staffId,
                        roomNum,
                        dateTimeToString(appointment.getStartTime()),
                        dateTimeToString(appointment.getEndTime()),
                        enumToString(appointment.getStatus())));
            }
        }

        writeLines(dataDirectory.resolve(APPOINTMENTS_FILE), lines);
    }

    @Override
    public List<Appointment> loadAppointments(List<Patient> patients, List<Staff> staff, List<Room> rooms)
            throws IOException {
        Map<String, Patient> patientsById = indexPatients(patients);
        Map<String, Staff> staffById = indexStaff(staff);
        Map<String, Room> roomsByNum = indexRooms(rooms);

        List<Appointment> appointments = new ArrayList<>();
        for (List<String> row : readCsvRecords(dataDirectory.resolve(APPOINTMENTS_FILE))) {
            if (row.size() < 7) {
                continue;
            }
            String appointmentId = row.get(0);
            Patient patient = patientsById.get(row.get(1));
            Staff assignedStaff = staffById.get(row.get(2));
            Room assignedRoom = roomsByNum.get(row.get(3));

            if (patient == null || assignedStaff == null || assignedRoom == null) {
                System.err.println("Skipping appointment '" + appointmentId
                        + "' due to missing referenced patient/staff/room.");
                continue;
            }

            LocalDateTime startTime = parseDateTime(row.get(4));
            LocalDateTime endTime = parseDateTime(row.get(5));
            AppointmentStatus status = parseEnum(AppointmentStatus.class, row.get(6));

            appointments.add(new Appointment(
                    appointmentId, patient, assignedStaff, assignedRoom, startTime, endTime, status));
        }
        return appointments;
    }

    private static Map<String, Room> indexRooms(List<Room> rooms) {
        Map<String, Room> map = new HashMap<>();
        if (rooms != null) {
            for (Room room : rooms) {
                if (room != null && room.getRoomNum() != null) {
                    map.put(room.getRoomNum(), room);
                }
            }
        }
        return map;
    }

    private static Map<String, Patient> indexPatients(List<Patient> patients) {
        Map<String, Patient> map = new HashMap<>();
        if (patients != null) {
            for (Patient patient : patients) {
                if (patient != null && patient.getPatientId() != null) {
                    map.put(patient.getPatientId(), patient);
                }
            }
        }
        return map;
    }

    private static Map<String, Staff> indexStaff(List<Staff> staff) {
        Map<String, Staff> map = new HashMap<>();
        if (staff != null) {
            for (Staff member : staff) {
                if (member != null && member.getStaffId() != null) {
                    map.put(member.getStaffId(), member);
                }
            }
        }
        return map;
    }

    private void writeLines(Path file, List<String> lines) throws IOException {
        Files.createDirectories(dataDirectory);
        String content = String.join(System.lineSeparator(), lines) + System.lineSeparator();
        Files.writeString(file, content, StandardCharsets.UTF_8);
    }

    private List<List<String>> readCsvRecords(Path file) throws IOException {
        if (!Files.exists(file)) {
            return List.of();
        }
        String content = Files.readString(file, StandardCharsets.UTF_8);
        List<List<String>> allRows = parseCsv(content);
        if (allRows.size() <= 1) {
            return List.of();
        }
        // Skip header row (index 0)
        return allRows.subList(1, allRows.size());
    }

    private static String toCsvLine(String... fields) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < fields.length; i++) {
            if (i > 0) {
                sb.append(',');
            }
            sb.append(escapeCsv(fields[i]));
        }
        return sb.toString();
    }

    private static String escapeCsv(String value) {
        if (value == null) {
            return "";
        }
        boolean needsQuotes = value.indexOf(',') >= 0
                || value.indexOf('"') >= 0
                || value.indexOf('\n') >= 0
                || value.indexOf('\r') >= 0;
        if (!needsQuotes) {
            return value;
        }
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }

    private static List<List<String>> parseCsv(String content) {
        List<List<String>> rows = new ArrayList<>();
        List<String> currentRow = new ArrayList<>();
        StringBuilder currentField = new StringBuilder();
        boolean inQuotes = false;
        boolean sawQuote = false;

        int i = 0;
        int len = content.length();
        while (i < len) {
            char c = content.charAt(i);
            if (inQuotes) {
                if (c == '"') {
                    if (i + 1 < len && content.charAt(i + 1) == '"') {
                        currentField.append('"');
                        i += 2;
                    } else {
                        inQuotes = false;
                        i++;
                    }
                } else {
                    currentField.append(c);
                    i++;
                }
            } else {
                if (c == '"') {
                    inQuotes = true;
                    sawQuote = true;
                    i++;
                } else if (c == ',') {
                    currentRow.add(currentField.toString());
                    currentField.setLength(0);
                    sawQuote = false;
                    i++;
                } else if (c == '\r' || c == '\n') {
                    if (c == '\r' && i + 1 < len && content.charAt(i + 1) == '\n') {
                        i += 2;
                    } else {
                        i++;
                    }
                    if (!currentRow.isEmpty() || currentField.length() > 0 || sawQuote) {
                        currentRow.add(currentField.toString());
                        rows.add(currentRow);
                        currentRow = new ArrayList<>();
                        currentField.setLength(0);
                        sawQuote = false;
                    }
                } else {
                    currentField.append(c);
                    i++;
                }
            }
        }

        if (!currentRow.isEmpty() || currentField.length() > 0 || sawQuote) {
            currentRow.add(currentField.toString());
            rows.add(currentRow);
        }

        return rows;
    }

    // -------------------------------------------------------------------------
    // Type Conversion Helpers
    // -------------------------------------------------------------------------

    private static String emptyToNull(String value) {
        return (value == null || value.isEmpty()) ? null : value;
    }

    private static String dateToString(Date date) {
        return date == null ? "" : date.toInstant().toString();
    }

    private static Date parseDate(String value) {
        return (value == null || value.isEmpty()) ? null : Date.from(Instant.parse(value));
    }

    private static String dateTimeToString(LocalDateTime dateTime) {
        return dateTime == null ? "" : dateTime.toString();
    }

    private static LocalDateTime parseDateTime(String value) {
        return (value == null || value.isEmpty()) ? null : LocalDateTime.parse(value);
    }

    private static String enumToString(Enum<?> value) {
        return value == null ? "" : value.name();
    }

    private static <E extends Enum<E>> E parseEnum(Class<E> enumType, String value) {
        return (value == null || value.isEmpty()) ? null : Enum.valueOf(enumType, value);
    }
}
