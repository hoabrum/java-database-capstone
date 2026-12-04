-- ============================================================
-- Stored Procedures for Smart Clinic reporting
-- ============================================================

-- ------------------------------------------------------------
-- 1. Daily Appointment Report by Doctor
-- Lists all appointments on a given date, grouped by doctor.
-- ------------------------------------------------------------
DELIMITER $

CREATE PROCEDURE GetDailyAppointmentReportByDoctor(
    IN report_date DATE
)
BEGIN
    SELECT
        d.name AS doctor_name,
        a.appointment_time,
        a.status,
        p.name AS patient_name,
        p.phone AS patient_phone
    FROM
        appointment a
    JOIN
        doctor d ON a.doctor_id = d.id
    JOIN
        patient p ON a.patient_id = p.id
    WHERE
        DATE(a.appointment_time) = report_date
    ORDER BY
        d.name, a.appointment_time;
END$

DELIMITER ;

-- Run:
-- CALL GetDailyAppointmentReportByDoctor('2025-04-15');


-- ------------------------------------------------------------
-- 2. Doctor with Most Patients by Month
-- ------------------------------------------------------------
DELIMITER $

CREATE PROCEDURE GetDoctorWithMostPatientsByMonth(
    IN input_month INT,
    IN input_year INT
)
BEGIN
    SELECT
        doctor_id,
        COUNT(patient_id) AS patients_seen
    FROM
        appointment
    WHERE
        MONTH(appointment_time) = input_month
        AND YEAR(appointment_time) = input_year
    GROUP BY
        doctor_id
    ORDER BY
        patients_seen DESC
    LIMIT 1;
END $

DELIMITER ;

-- Run:
-- CALL GetDoctorWithMostPatientsByMonth(4, 2025);


-- ------------------------------------------------------------
-- 3. Doctor with Most Patients by Year
-- ------------------------------------------------------------
DELIMITER $

CREATE PROCEDURE GetDoctorWithMostPatientsByYear(
    IN input_year INT
)
BEGIN
    SELECT
        doctor_id,
        COUNT(patient_id) AS patients_seen
    FROM
        appointment
    WHERE
        YEAR(appointment_time) = input_year
    GROUP BY
        doctor_id
    ORDER BY
        patients_seen DESC
    LIMIT 1;
END $

DELIMITER ;

-- Run:
-- CALL GetDoctorWithMostPatientsByYear(2025);
