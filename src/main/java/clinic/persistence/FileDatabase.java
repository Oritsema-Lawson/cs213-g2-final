package clinic.persistence;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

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

public class FileDatabase implements IDatabase {

    private final Path dataDirectory;

    public FileDatabase(String directoryPath) {
        this.dataDirectory = Path.of(directoryPath);
    }

    @Override
    public void saveRooms(List<Room> rooms) {
        List<String> lines = new ArrayList<>();
        lines.add("roomNum,roomType,available");
        for (Room r : rooms) {
            lines.add(toCsv(r.getRoomNum(), r.getRoomType(), r.isAvailable()));
        }
        writeCsv("rooms.csv", lines);
    }

    @Override
    public List<Room> loadRooms() {
        List<Room> rooms = new ArrayList<>();
        for (String[] row : readCsv("rooms.csv")) {
            RoomType type = RoomType.valueOf(row[1]);
            boolean available = Boolean.parseBoolean(row[2]);
            rooms.add(new Room(row[0], type, available));
        }
        return rooms;
    }

    @Override
    public void savePatients(List<Patient> patients) {
        List<String> lines = new ArrayList<>();
        lines.add("patientId,name,phone,email,dob,classification,arrivalTime,aScore,bScore,cScore,dScore,eScore");
        for (Patient p : patients) {
            String dob = formatDate(p.getDateOfBirth());
            TriageAssessment a = p.getAssessment();
            if (a == null) {
                lines.add(toCsv(p.getPatientId(), p.getName(), p.getPhoneNumber(), p.getEmailAddress(),
                        dob, p.getClassification(), p.getArrivalTime(), "", "", "", "", ""));
            } else {
                lines.add(toCsv(p.getPatientId(), p.getName(), p.getPhoneNumber(), p.getEmailAddress(),
                        dob, p.getClassification(), p.getArrivalTime(),
                        a.aScore, a.bScore, a.cScore, a.dScore, a.eScore));
            }
        }
        writeCsv("patients.csv", lines);
    }

    @Override
    public List<Patient> loadPatients() {
        List<Patient> patients = new ArrayList<>();
        for (String[] row : readCsv("patients.csv")) {
            Date dob = parseDate(row[4]);
            LocalDateTime arrival = row[6].isEmpty() ? null : LocalDateTime.parse(row[6]);

            TriageAssessment assessment = null;
            if (!row[7].isEmpty()) {
                assessment = new TriageAssessment(
                        Integer.parseInt(row[7]),
                        Integer.parseInt(row[8]),
                        Integer.parseInt(row[9]),
                        Integer.parseInt(row[10]),
                        Integer.parseInt(row[11]));
            }

            Patient p = new Patient(row[1], row[0], row[2], row[3], dob, row[0], assessment, row[5]);
            p.setArrivalTime(arrival);
            patients.add(p);
        }
        return patients;
    }

    @Override
    public void saveStaff(List<Staff> staffList) {
        List<String> lines = new ArrayList<>();
        lines.add(
                "type,staffId,name,phone,email,dob,department,degreeOfAid,available,consultTime,extra1,extra2,extra3");
        for (Staff s : staffList) {
            String dob = formatDate(s.getDateOfBirth());
            if (s instanceof Nurse) {
                Nurse n = (Nurse) s;
                lines.add(toCsv("NURSE", s.getStaffId(), s.getName(), s.getPhoneNumber(), s.getEmailAddress(),
                        dob, s.getDepartment(), s.getDegreeOfAid(), s.isAvailable(), s.getConsultTime(),
                        n.isTriageNurse(), n.getAssignment()));
            } else if (s instanceof Doctor) {
                Doctor d = (Doctor) s;
                String officeNum = d.getOffice() == null ? "" : d.getOffice().getRoomNum();
                lines.add(toCsv("DOCTOR", s.getStaffId(), s.getName(), s.getPhoneNumber(), s.getEmailAddress(),
                        dob, s.getDepartment(), s.getDegreeOfAid(), s.isAvailable(), s.getConsultTime(),
                        officeNum, d.getLicenseNumber(), d.isCanAuthorizeTransfer()));
            } else if (s instanceof Specialist) {
                Specialist sp = (Specialist) s;
                lines.add(toCsv("SPECIALIST", s.getStaffId(), s.getName(), s.getPhoneNumber(), s.getEmailAddress(),
                        dob, s.getDepartment(), s.getDegreeOfAid(), s.isAvailable(), s.getConsultTime(),
                        sp.getSpecialization(), sp.requiresReferral()));
            }
        }
        writeCsv("staff.csv", lines);
    }

    @Override
    public List<Staff> loadStaff(List<Room> rooms) {
        List<Staff> staffList = new ArrayList<>();
        for (String[] row : readCsv("staff.csv")) {
            String type = row[0];
            String id = row[1];
            String name = row[2];
            String phone = row[3];
            String email = row[4];
            Date dob = parseDate(row[5]);
            String dept = row[6];
            DegreeOfAid aid = row[7].isEmpty() ? null : DegreeOfAid.valueOf(row[7]);
            boolean available = Boolean.parseBoolean(row[8]);
            int consultTime = Integer.parseInt(row[9]);

            Staff member = null;
            if (type.equals("NURSE")) {
                RoomType assignment = row[11].isEmpty() ? null : RoomType.valueOf(row[11]);
                member = new Nurse(name, id, phone, email, dept, aid, dob, Boolean.parseBoolean(row[10]), assignment);
            } else if (type.equals("DOCTOR")) {
                Room office = findRoom(rooms, row[10]);
                member = new Doctor(name, id, phone, email, dept, dob, office, row[11], Boolean.parseBoolean(row[12]));
            } else if (type.equals("SPECIALIST")) {
                member = new Specialist(name, id, phone, email, dept, aid, dob, row[10], Boolean.parseBoolean(row[11]));
            }

            if (member != null) {
                member.setAvailable(available);
                member.setConsultTime(consultTime);
                staffList.add(member);
            }
        }
        return staffList;
    }

    @Override
    public void saveAppointments(List<Appointment> appointments) {
        List<String> lines = new ArrayList<>();
        lines.add("appointmentId,patientId,staffId,roomNum,startTime,endTime,status");
        for (Appointment a : appointments) {
            lines.add(toCsv(
                    a.getAppointmentId(),
                    a.getPatient().getPatientId(),
                    a.getAssignedStaff().getStaffId(),
                    a.getAssignedRoom().getRoomNum(),
                    a.getStartTime(),
                    a.getEndTime(),
                    a.getStatus()));
        }
        writeCsv("appointments.csv", lines);
    }

    @Override
    public List<Appointment> loadAppointments(List<Patient> patients, List<Staff> staff, List<Room> rooms) {
        List<Appointment> appointments = new ArrayList<>();
        for (String[] row : readCsv("appointments.csv")) {
            Patient patient = findPatient(patients, row[1]);
            Staff assignedStaff = findStaff(staff, row[2]);
            Room room = findRoom(rooms, row[3]);
            if (patient == null || assignedStaff == null || room == null) {
                continue;
            }

            LocalDateTime start = LocalDateTime.parse(row[4]);
            LocalDateTime end = LocalDateTime.parse(row[5]);
            AppointmentStatus status = AppointmentStatus.valueOf(row[6]);
            appointments.add(new Appointment(row[0], patient, assignedStaff, room, start, end, status));
        }
        return appointments;
    }

    private void writeCsv(String fileName, List<String> lines) {
        try {
            Files.createDirectories(dataDirectory);
            Files.write(dataDirectory.resolve(fileName), lines);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private List<String[]> readCsv(String fileName) {
        List<String[]> rows = new ArrayList<>();
        Path file = dataDirectory.resolve(fileName);
        if (!Files.exists(file)) {
            return rows;
        }
        try {
            List<String> lines = Files.readAllLines(file);
            for (int i = 1; i < lines.size(); i++) {
                if (!lines.get(i).isBlank()) {
                    rows.add(lines.get(i).split(",", -1));
                }
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
        return rows;
    }

    private String toCsv(Object... fields) {
        String[] parts = new String[fields.length];
        for (int i = 0; i < fields.length; i++) {
            parts[i] = fields[i] == null ? "" : fields[i].toString();
        }
        return String.join(",", parts);
    }

    private String formatDate(Date date) {
        return date == null ? "" : Long.toString(date.getTime());
    }

    private Date parseDate(String value) {
        return value.isEmpty() ? null : new Date(Long.parseLong(value));
    }

    private Room findRoom(List<Room> rooms, String roomNum) {
        for (Room r : rooms) {
            if (r.getRoomNum().equals(roomNum))
                return r;
        }
        return null;
    }

    private Patient findPatient(List<Patient> patients, String id) {
        for (Patient p : patients) {
            if (p.getPatientId().equals(id))
                return p;
        }
        return null;
    }

    private Staff findStaff(List<Staff> staff, String id) {
        for (Staff s : staff) {
            if (s.getStaffId().equals(id))
                return s;
        }
        return null;
    }
}
