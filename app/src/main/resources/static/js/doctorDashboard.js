// doctorDashboard.js - view and search a doctor's appointments
import { getAllAppointments } from "./services/appointmentRecordService.js";
import { createPatientRow } from "./components/patientRows.js";

const tableBody = document.getElementById("patientTableBody");
const searchBar = document.getElementById("searchBar");
const datePicker = document.getElementById("datePicker");
const token = localStorage.getItem("token");

// Today in the browser's time zone as YYYY-MM-DD (toISOString() would give the UTC date).
function getToday() {
  const now = new Date();
  const month = String(now.getMonth() + 1).padStart(2, "0");
  const day = String(now.getDate()).padStart(2, "0");
  return `${now.getFullYear()}-${month}-${day}`;
}

let selectedDate = getToday();
let patientName = "null"; // the backend expects "null" when there is no name filter
let latestRequest = 0;

datePicker.value = selectedDate;

searchBar.addEventListener("input", () => {
  patientName = searchBar.value.trim() || "null";
  loadAppointments();
});

document.getElementById("todayButton").addEventListener("click", () => {
  selectedDate = getToday();
  datePicker.value = selectedDate;
  loadAppointments();
});

datePicker.addEventListener("change", () => {
  selectedDate = datePicker.value || getToday();
  datePicker.value = selectedDate;
  loadAppointments();
});

function showMessage(message) {
  tableBody.innerHTML = `<tr><td colspan="5" class="noPatientRecord">${message}</td></tr>`;
}

async function loadAppointments() {
  const request = ++latestRequest;

  try {
    const data = await getAllAppointments(selectedDate, patientName, token);
    if (request !== latestRequest) return; // a newer search or date replaced this one

    const appointments = data.appointments || [];
    tableBody.innerHTML = "";

    if (!appointments.length) {
      showMessage(selectedDate === getToday()
        ? "No Appointments found for today."
        : "No Appointments found for the selected date.");
      return;
    }

    appointments.forEach(appointment => {
      // Accepts flat AppointmentDTO fields or a nested patient object.
      const patient = {
        id: appointment.patientId ?? appointment.patient?.id,
        name: appointment.patientName ?? appointment.patient?.name,
        phone: appointment.patientPhone ?? appointment.patient?.phone,
        email: appointment.patientEmail ?? appointment.patient?.email
      };
      const doctorId = appointment.doctorId ?? appointment.doctor?.id;

      tableBody.appendChild(createPatientRow(patient, appointment.id, doctorId));
    });
  } catch (error) {
    if (request !== latestRequest) return;
    console.error("Error loading appointments:", error);
    showMessage("Error loading appointments. Try again later.");
  }
}

// renderContent() already runs from the page's body onload.
document.addEventListener("DOMContentLoaded", loadAppointments);
