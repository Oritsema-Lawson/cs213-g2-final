package clinic.service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import clinic.exceptions.SchedulingClashException;
import clinic.model.Appointment;
import clinic.model.Patient;
import clinic.model.Room;
import clinic.model.Staff;
import clinic.model.enums.AppointmentStatus;

public class AppointmentManager {
    private final ArrayList<Appointment> appointments;

    public AppointmentManager() {
        this(null);
    }

    public AppointmentManager(ArrayList<Appointment> appointments) {
        this.appointments = new ArrayList<>();

        if(appointments != null) {
            this.appointments.addAll(appointments);
        }
    }

    public List<Appointment> getAppointments() {
        return new ArrayList<>(appointments);
    }

    public void setAppointments(List<Appointment> loadedAppointments) {
        this.appointments.clear();
        if (loadedAppointments != null) {
            for (Appointment appointment : loadedAppointments) {
                if (appointment != null) {
                    this.appointments.add(appointment);
                }
            }
        }
    }

    public boolean bookAppointment(Patient patient, Staff staff, Room room, LocalDateTime startTime) throws SchedulingClashException {
        if (patient == null || staff == null || room == null || startTime == null) {
            return false;
        }

        LocalDateTime endTime = startTime.plusMinutes(staff.getConsultTime());

        if (appointments.stream()
                        .filter(x -> x.getStatus() == AppointmentStatus.BOOKED
                                || x.getStatus() == AppointmentStatus.CONFIRMED)
                        .filter(x -> x.getAssignedStaff().getStaffId().equals(staff.getStaffId())
                                || x.getAssignedRoom().getRoomNum().equals(room.getRoomNum()))
                        .anyMatch(x -> x.getStartTime().isBefore(endTime)
                                    && startTime.isBefore(x.getEndTime()))) 
            throw new SchedulingClashException("Booking time clash for staff or room!");
        

        String id = patient.getName().toLowerCase().replace(' ', '-')
                + "-" + startTime.getDayOfYear()
                + "-" + startTime.getHour() + String.format("%02d", startTime.getMinute());

        appointments.add(
            new Appointment(id, patient, staff, room, startTime, endTime, AppointmentStatus.BOOKED)
        );

        return true;
    }

    public boolean confirmAppointment(String id) {
        Appointment a = findAppointmentById(id);
        if(a == null)
            return false;
        
        a.setStatus(AppointmentStatus.CONFIRMED);

        return true;
    }

    public boolean markAppointmentMissed(String id) {
        Appointment a = findAppointmentById(id);
        if(a == null)
            return false;
        
        a.setStatus(AppointmentStatus.MISSED);

        return true;
    }

    public boolean completeAppointment(String id) {
        Appointment a = findAppointmentById(id);
        if(a == null)
            return false;
        
        a.setStatus(AppointmentStatus.COMPLETED);

        return true;
    }

    public boolean cancelAppointment(String id) {
        Appointment a = findAppointmentById(id);
        if(a == null)
            return false;
        
        a.setStatus(AppointmentStatus.CANCELLED);

        return true;
    }

    public ArrayList<Appointment> getAppointmentsForPatient(Patient p) {
        if (p == null) {
            return new ArrayList<>();
        }
        return appointments.stream()
                .filter(x -> x.getPatient().getPatientId().equals(p.getPatientId()))
                .collect(Collectors.toCollection(ArrayList::new));
    }

    private Appointment findAppointmentById(String id) {
        return appointments.stream()
                            .filter(x -> id.equals(x.getAppointmentId()))
                            .findFirst()
                            .orElse(null);
    }
}
