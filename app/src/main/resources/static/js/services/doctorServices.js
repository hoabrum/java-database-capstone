// doctorServices.js - API communication for doctor data
import { API_BASE_URL } from "../config/config.js";

const DOCTOR_API = API_BASE_URL + "/doctor";

// Returns all doctors, or [] if the request fails.
export async function getDoctors() {
  try {
    const response = await fetch(DOCTOR_API);
    if (!response.ok) throw new Error(`Request failed with status ${response.status}`);

    const data = await response.json();
    return data.doctors || [];
  } catch (error) {
    console.error("Error :: getDoctors ::", error);
    return [];
  }
}

// Admin only. Returns { success, message }.
export async function deleteDoctor(id, token) {
  try {
    const response = await fetch(`${DOCTOR_API}/${id}/${token}`, {
      method: "DELETE"
    });

    const data = await response.json();
    return {
      success: response.ok,
      message: data.message || (response.ok ? "Doctor deleted." : "Failed to delete doctor.")
    };
  } catch (error) {
    console.error("Error :: deleteDoctor ::", error);
    return { success: false, message: "Failed to delete doctor. Please try again later." };
  }
}

// Admin only. Returns { success, message }.
export async function saveDoctor(doctor, token) {
  try {
    const response = await fetch(`${DOCTOR_API}/${token}`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(doctor)
    });

    const data = await response.json();
    return {
      success: response.ok,
      message: data.message || (response.ok ? "Doctor added." : "Failed to add doctor.")
    };
  } catch (error) {
    console.error("Error :: saveDoctor ::", error);
    return { success: false, message: "Failed to add doctor. Please try again later." };
  }
}

// Returns { doctors: [...] }. Filters that are not set are sent as "null".
export async function filterDoctors(name, time, specialty) {
  try {
    const path = [name, time, specialty]
      .map(value => encodeURIComponent(value || "null"))
      .join("/");
    const response = await fetch(`${DOCTOR_API}/filter/${path}`);

    if (!response.ok) {
      console.error("Failed to filter doctors:", response.status);
      return { doctors: [] };
    }

    const data = await response.json();
    return { doctors: data.doctors || [] };
  } catch (error) {
    console.error("Error :: filterDoctors ::", error);
    alert("Something went wrong while filtering doctors.");
    return { doctors: [] };
  }
}
