// adminDashboard.js - view, filter and add doctors
import { openModal } from "./components/modals.js";
import { getDoctors, filterDoctors, saveDoctor } from "./services/doctorServices.js";
import { createDoctorCard } from "./components/doctorCard.js";

// The button is created by header.js, which runs before this module.
document.getElementById("addDocBtn")?.addEventListener("click", () => openModal("addDoctor"));

document.addEventListener("DOMContentLoaded", loadDoctorCards);

document.getElementById("searchBar").addEventListener("input", filterDoctorsOnChange);
document.getElementById("filterTime").addEventListener("change", filterDoctorsOnChange);
document.getElementById("filterSpecialty").addEventListener("change", filterDoctorsOnChange);

// Only the newest request may update the page, so a slow response cannot overwrite it.
let latestRequest = 0;

function renderDoctorCards(doctors) {
  const contentDiv = document.getElementById("content");
  contentDiv.innerHTML = "";

  if (!doctors.length) {
    contentDiv.innerHTML = "<p>No doctors found</p>";
    return;
  }

  doctors.forEach(doctor => contentDiv.appendChild(createDoctorCard(doctor)));
}

async function loadDoctorCards() {
  const request = ++latestRequest;
  const doctors = await getDoctors();
  if (request === latestRequest) renderDoctorCards(doctors);
}

async function filterDoctorsOnChange() {
  const name = document.getElementById("searchBar").value.trim() || null;
  const time = document.getElementById("filterTime").value || null;
  const specialty = document.getElementById("filterSpecialty").value || null;

  const request = ++latestRequest;
  const { doctors } = await filterDoctors(name, time, specialty);
  if (request === latestRequest) renderDoctorCards(doctors);
}

// Called by the Save button of the "Add Doctor" modal (see modals.js).
window.adminAddDoctor = async function () {
  const token = localStorage.getItem("token");
  if (!token) {
    alert("Session expired. Please log in again.");
    return;
  }

  const doctor = {
    name: document.getElementById("doctorName").value.trim(),
    specialty: document.getElementById("specialization").value,
    email: document.getElementById("doctorEmail").value.trim(),
    password: document.getElementById("doctorPassword").value,
    phone: document.getElementById("doctorPhone").value.trim(),
    availableTimes: Array.from(
      document.querySelectorAll('input[name="availability"]:checked'),
      checkbox => checkbox.value
    )
  };

  const { success, message } = await saveDoctor(doctor, token);
  alert(message);

  if (success) {
    document.getElementById("modal").style.display = "none";
    await loadDoctorCards();
  }
};
