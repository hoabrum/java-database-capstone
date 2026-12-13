// doctorCard.js
import { deleteDoctor } from "../services/doctorServices.js";
import { getPatientData } from "../services/patientServices.js";

export function createDoctorCard(doctor) {
  const card = document.createElement("div");
  card.classList.add("doctor-card");

  const role = localStorage.getItem("userRole");

  const infoDiv = document.createElement("div");
  infoDiv.classList.add("doctor-info");

  const name = document.createElement("h3");
  name.textContent = doctor.name;

  const specialization = document.createElement("p");
  specialization.textContent = `Specialty: ${doctor.specialty}`;

  const email = document.createElement("p");
  email.textContent = `Email: ${doctor.email}`;

  const availability = document.createElement("p");
  availability.textContent = `Available: ${(doctor.availableTimes || []).join(", ")}`;

  infoDiv.append(name, specialization, email, availability);

  const actionsDiv = document.createElement("div");
  actionsDiv.classList.add("card-actions");

  const addAction = (label, handler) => {
    const button = document.createElement("button");
    button.type = "button";
    button.textContent = label;
    button.addEventListener("click", handler);
    actionsDiv.appendChild(button);
  };

  if (role === "admin") {
    addAction("Delete", async () => {
      if (!confirm(`Delete ${doctor.name}?`)) return;

      const token = localStorage.getItem("token");
      if (!token) {
        alert("Session expired. Please log in again.");
        window.location.href = "/";
        return;
      }

      const { success, message } = await deleteDoctor(doctor.id, token);
      alert(message);
      if (success) card.remove();
    });
  } else if (role === "patient") {
    addAction("Book Now", () => alert("Patient needs to login first."));
  } else if (role === "loggedPatient") {
    addAction("Book Now", async (e) => {
      const token = localStorage.getItem("token");
      if (!token) {
        window.location.href = "/pages/patientDashboard.html";
        return;
      }

      const patientData = await getPatientData(token);
      if (!patientData) {
        alert("Could not load your details. Please log in again.");
        return;
      }

      // Imported on demand: loggedPatient.js runs page setup code when loaded,
      // which must not happen on the admin or logged-out patient dashboards.
      const { showBookingOverlay } = await import("../loggedPatient.js");
      showBookingOverlay(e, doctor, patientData);
    });
  }

  card.append(infoDiv, actionsDiv);
  return card;
}
