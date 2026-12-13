package com.project.back_end.repo;

import com.project.back_end.models.Appointment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface AppointmentRepository extends JpaRepository<Appointment, Long> {

    List<Appointment> findByDoctorIdAndAppointmentTimeBetween(Long doctorId, LocalDateTime start, LocalDateTime end);

    List<Appointment> findByDoctorIdAndPatientNameContainingIgnoreCaseAndAppointmentTimeBetween(
            Long doctorId, String patientName, LocalDateTime start, LocalDateTime end);

    List<Appointment> findByPatientIdOrderByAppointmentTimeAsc(Long patientId);

    List<Appointment> findByPatientIdAndStatusOrderByAppointmentTimeAsc(Long patientId, int status);

    List<Appointment> findByPatientIdAndDoctorNameContainingIgnoreCaseOrderByAppointmentTimeAsc(
            Long patientId, String doctorName);

    List<Appointment> findByPatientIdAndDoctorNameContainingIgnoreCaseAndStatusOrderByAppointmentTimeAsc(
            Long patientId, String doctorName, int status);

    @Transactional
    void deleteAllByDoctorId(Long doctorId);
}
