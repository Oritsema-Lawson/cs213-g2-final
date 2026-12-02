package clinic.service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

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
        setAppointments(appointments);
    }

    public List<Appointment> getAppointments() {
        return new ArrayList<>(appointments);
    }

    public void setAppointments(List<Appointment> loadedAppointments) {
        ArrayList<Appointment> copy = new ArrayList<>();
        if (loadedAppointments != null) {
            for (Appointment appointment : loadedAppointments) {
                if (appointment != null) {
                    copy.add(appointment);
                }
            }
        }
        appointments.clear();
        appointments.addAll(copy);
    }

    public boolean bookAppointment(Patient patient, Staff staff, Room room, LocalDateTime startTime)
            throws SchedulingClashException {
        if (patient == null || staff == null || room == null || startTime == null
                || isBlank(patient.getPatientId()) || isBlank(staff.getStaffId())
                || isBlank(room.getRoomNum()) || staff.getConsultTime() <= 0) {
            return false;
        }

        LocalDateTime endTime = startTime.plusMinutes(staff.getConsultTime());
        for (Appointment existing : appointments) {
            if (isActive(existing) && existing.getPatient() != null
                    && existing.getAssignedStaff() != null && existing.getAssignedRoom() != null
                    && existing.getStartTime() != null && existing.getEndTime() != null) {
                boolean overlaps = existing.getStartTime().isBefore(endTime)
                        && startTime.isBefore(existing.getEndTime());
                boolean samePatient = patient.getPatientId().equals(existing.getPatient().getPatientId());
                boolean sameStaff = staff.getStaffId().equals(existing.getAssignedStaff().getStaffId());
                boolean sameRoom = room.getRoomNum().equals(existing.getAssignedRoom().getRoomNum());
                if (overlaps && (samePatient || sameStaff || sameRoom)) {
                    throw new SchedulingClashException("Patient, staff member or room already has an appointment at this time.");
                }
            }
        }

        String id = UUID.randomUUID().toString();
        appointments.add(new Appointment(id, patient, staff, room, startTime, endTime, AppointmentStatus.BOOKED));
        return true;
    }

    public boolean confirmAppointment(String id) {
        Appointment appointment = findAppointmentById(id);
        if (appointment == null || appointment.getStatus() != AppointmentStatus.BOOKED) {
            return false;
        }
        appointment.setStatus(AppointmentStatus.CONFIRMED);
        return true;
    }

    public boolean markAppointmentMissed(String id) {
        Appointment appointment = findAppointmentById(id);
        if (appointment == null || !isActive(appointment)) {
            return false;
        }
        appointment.setStatus(AppointmentStatus.MISSED);
        return true;
    }

    public boolean completeAppointment(String id) {
        Appointment appointment = findAppointmentById(id);
        if (appointment == null || !isActive(appointment)) {
            return false;
        }
        appointment.setStatus(AppointmentStatus.COMPLETED);
        return true;
    }

    public boolean cancelAppointment(String id) {
        Appointment appointment = findAppointmentById(id);
        if (appointment == null || !isActive(appointment)) {
            return false;
        }
        appointment.setStatus(AppointmentStatus.CANCELLED);
        return true;
    }

    public ArrayList<Appointment> getAppointmentsForPatient(Patient patient) {
        ArrayList<Appointment> result = new ArrayList<>();
        if (patient == null || isBlank(patient.getPatientId())) {
            return result;
        }
        for (Appointment appointment : appointments) {
            if (appointment.getPatient() != null
                    && patient.getPatientId().equals(appointment.getPatient().getPatientId())) {
                result.add(appointment);
            }
        }
        return result;
    }

    private Appointment findAppointmentById(String id) {
        if (id == null) {
            return null;
        }
        for (Appointment appointment : appointments) {
            if (id.equals(appointment.getAppointmentId())) {
                return appointment;
            }
        }
        return null;
    }

    private boolean isActive(Appointment appointment) {
        return appointment.getStatus() == AppointmentStatus.BOOKED
                || appointment.getStatus() == AppointmentStatus.CONFIRMED;
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
