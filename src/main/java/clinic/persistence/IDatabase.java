package clinic.persistence;

import java.util.List;

import clinic.model.Appointment;
import clinic.model.Patient;
import clinic.model.Room;
import clinic.model.Staff;

public interface IDatabase {
    void saveRooms(List<Room> rooms);
    List<Room> loadRooms();

    void savePatients(List<Patient> patients);
    List<Patient> loadPatients();

    void saveStaff(List<Staff> staff);
    List<Staff> loadStaff(List<Room> rooms);

    void saveAppointments(List<Appointment> appointments);
    List<Appointment> loadAppointments(List<Patient> patients, List<Staff> staff, List<Room> rooms);
}
