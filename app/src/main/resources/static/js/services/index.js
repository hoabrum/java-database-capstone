// index.js - role-based login handling for the landing page
import { openModal } from "../components/modals.js";
import { API_BASE_URL } from "../config/config.js";

const ADMIN_API = API_BASE_URL + "/admin";
const DOCTOR_API = API_BASE_URL + "/doctor/login";

window.onload = function () {
  const adminBtn = document.getElementById("adminLogin");
  if (adminBtn) {
    adminBtn.addEventListener("click", () => openModal("adminLogin"));
  }

  const doctorBtn = document.getElementById("doctorLogin");
  if (doctorBtn) {
    doctorBtn.addEventListener("click", () => openModal("doctorLogin"));
  }
};

// Posts the credentials, stores the token and moves on to the role's dashboard.
async function login(url, credentials, role) {
  try {
    const response = await fetch(url, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(credentials)
    });

    if (!response.ok) {
      alert("Invalid credentials!");
      return;
    }

    const data = await response.json();
    localStorage.setItem("token", data.token);
    selectRole(role); // from render.js
  } catch (error) {
    console.error(`Error :: ${role} login ::`, error);
    alert("Something went wrong. Please try again later.");
  }
}

window.adminLoginHandler = async function () {
  const username = document.getElementById("username").value.trim();
  const password = document.getElementById("password").value;

  await login(ADMIN_API, { username, password }, "admin");
};

window.doctorLoginHandler = async function () {
  const email = document.getElementById("email").value.trim();
  const password = document.getElementById("password").value;

  await login(DOCTOR_API, { email, password }, "doctor");
};
