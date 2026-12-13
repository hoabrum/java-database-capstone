package com.project.back_end.services;

import com.project.back_end.DTO.Login;
import com.project.back_end.models.Appointment;
import com.project.back_end.models.Doctor;
import com.project.back_end.repo.AppointmentRepository;
import com.project.back_end.repo.DoctorRepository;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** Doctor accounts, availability and search. */
@Service
public class DoctorService {

    private static final DateTimeFormatter HH_MM = DateTimeFormatter.ofPattern("HH:mm");

    private final DoctorRepository doctorRepository;
    private final AppointmentRepository appointmentRepository;
    private final TokenService tokenService;

    public DoctorService(DoctorRepository doctorRepository,
                         AppointmentRepository appointmentRepository,
                         TokenService tokenService) {
        this.doctorRepository = doctorRepository;
        this.appointmentRepository = appointmentRepository;
        this.tokenService = tokenService;
    }

    /** The doctor's slots (like "09:00-10:00") that have no appointment on the given date. */
    @Transactional(readOnly = true)
    public List<String> getDoctorAvailability(Long doctorId, LocalDate date) {
        Doctor doctor = doctorRepository.findById(doctorId).orElse(null);
        if (doctor == null || doctor.getAvailableTimes() == null) {
            return new ArrayList<>();
        }
        List<String> booked = new ArrayList<>();
        for (Appointment a : appointmentRepository.findByDoctorIdAndAppointmentTimeBetween(
                doctorId, date.atStartOfDay(), date.plusDays(1).atStartOfDay().minusNanos(1))) {
            booked.add(a.getAppointmentTime().toLocalTime().format(HH_MM));
        }
        List<String> free = new ArrayList<>();
        for (String slot : doctor.getAvailableTimes()) {
            if (!booked.contains(startOf(slot))) {
                free.add(slot);
            }
        }
        return free;
    }

    /** Returns 1 if saved, -1 if the email is already used, 0 on an error. */
    public int saveDoctor(Doctor doctor) {
        try {
            if (doctorRepository.findByEmail(doctor.getEmail()) != null) {
                return -1;
            }
            doctorRepository.save(doctor);
            return 1;
        } catch (Exception e) {
            return 0;
        }
    }

    /** Returns 1 if updated, -1 if the doctor does not exist, 0 on an error. */
    public int updateDoctor(Doctor doctor) {
        try {
            if (doctor.getId() == null || !doctorRepository.existsById(doctor.getId())) {
                return -1;
            }
            doctorRepository.save(doctor);
            return 1;
        } catch (Exception e) {
            return 0;
        }
    }

    @Transactional(readOnly = true)
    public List<Doctor> getDoctors() {
        return doctorRepository.findAll();
    }

    /** Returns 1 if deleted, -1 if the doctor does not exist, 0 on an error. */
    @Transactional
    public int deleteDoctor(long id) {
        try {
            if (!doctorRepository.existsById(id)) {
                return -1;
            }
            appointmentRepository.deleteAllByDoctorId(id);
            doctorRepository.deleteById(id);
            return 1;
        } catch (Exception e) {
            return 0;
        }
    }

    /** Checks a doctor's login. On success the body holds a token, otherwise a message. */
    public ResponseEntity<Map<String, String>> validateDoctor(Login login) {
        Map<String, String> body = new HashMap<>();
        try {
            Doctor doctor = login.getIdentifier() == null ? null : doctorRepository.findByEmail(login.getIdentifier());
            if (doctor == null || login.getPassword() == null || !doctor.getPassword().equals(login.getPassword())) {
                body.put("message", "Invalid email or password");
                return new ResponseEntity<>(body, HttpStatus.UNAUTHORIZED);
            }
            body.put("token", tokenService.generateToken(doctor.getEmail()));
            return new ResponseEntity<>(body, HttpStatus.OK);
        } catch (Exception e) {
            body.put("message", "Internal server error");
            return new ResponseEntity<>(body, HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    @Transactional(readOnly = true)
    public Map<String, Object> findDoctorByName(String name) {
        return doctors(doctorRepository.findByNameContainingIgnoreCase(name));
    }

    /** timeFilter is "AM", "PM", or a slot such as "09:00-10:00"; blank means any. */
    @Transactional(readOnly = true)
    public Map<String, Object> filterDoctorsByNameSpecilityandTime(String name, String specialty, String timeFilter) {
        return doctors(filterDoctorByTime(
                doctorRepository.findByNameContainingIgnoreCaseAndSpecialtyIgnoreCase(name, specialty), timeFilter));
    }

    @Transactional(readOnly = true)
    public Map<String, Object> filterDoctorByNameAndTime(String name, String timeFilter) {
        return doctors(filterDoctorByTime(doctorRepository.findByNameContainingIgnoreCase(name), timeFilter));
    }

    @Transactional(readOnly = true)
    public Map<String, Object> filterDoctorByNameAndSpecility(String name, String specialty) {
        return doctors(doctorRepository.findByNameContainingIgnoreCaseAndSpecialtyIgnoreCase(name, specialty));
    }

    @Transactional(readOnly = true)
    public Map<String, Object> filterDoctorByTimeAndSpecility(String specialty, String timeFilter) {
        return doctors(filterDoctorByTime(doctorRepository.findBySpecialtyIgnoreCase(specialty), timeFilter));
    }

    @Transactional(readOnly = true)
    public Map<String, Object> filterDoctorBySpecility(String specialty) {
        return doctors(doctorRepository.findBySpecialtyIgnoreCase(specialty));
    }

    @Transactional(readOnly = true)
    public Map<String, Object> filterDoctorsByTime(String timeFilter) {
        return doctors(filterDoctorByTime(doctorRepository.findAll(), timeFilter));
    }

    private List<Doctor> filterDoctorByTime(List<Doctor> doctors, String timeFilter) {
        if (timeFilter == null || timeFilter.isBlank()) {
            return doctors;
        }
        String filter = timeFilter.trim();
        List<Doctor> result = new ArrayList<>();
        for (Doctor d : doctors) {
            if (d.getAvailableTimes() == null) {
                continue;
            }
            boolean match = d.getAvailableTimes().stream().filter(Objects::nonNull).anyMatch(slot -> {
                if (filter.equalsIgnoreCase("AM") || filter.equalsIgnoreCase("PM")) {
                    boolean morning = LocalTime.parse(startOf(slot)).getHour() < 12;
                    return morning == filter.equalsIgnoreCase("AM");
                }
                return slot.equals(filter) || startOf(slot).equals(startOf(filter));
            });
            if (match) {
                result.add(d);
            }
        }
        return result;
    }

    /** "09:00-10:00" becomes "09:00"; a single-digit hour is padded. */
    private static String startOf(String slot) {
        String start = slot.split("-")[0].trim();
        return start.length() == 4 ? "0" + start : start;
    }

    private static Map<String, Object> doctors(List<Doctor> list) {
        Map<String, Object> map = new HashMap<>();
        map.put("doctors", list);
        return map;
    }
}
