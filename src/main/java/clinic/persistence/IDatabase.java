package clinic.persistence;

import java.io.IOException;
import java.util.List;

import clinic.model.Appointment;
import clinic.model.Patient;
import clinic.model.Room;
import clinic.model.Staff;

public interface IDatabase {

    void saveRooms(List<Room> rooms) throws IOException;

    List<Room> loadRooms() throws IOException;

    void savePatients(List<Patient> patients) throws IOException;

    List<Patient> loadPatients() throws IOException;

    void saveStaff(List<Staff> staff) throws IOException;

    List<Staff> loadStaff(List<Room> rooms) throws IOException;

    void saveAppointments(List<Appointment> appointments) throws IOException;

    List<Appointment> loadAppointments(List<Patient> patients, List<Staff> staff, List<Room> rooms) throws IOException;
}
