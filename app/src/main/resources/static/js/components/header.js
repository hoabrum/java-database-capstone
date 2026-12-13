// header.js
// Renders the role-based header into <div id="header">.

function renderHeader() {
  const headerDiv = document.getElementById("header");
  if (!headerDiv) return;

  const logo = `
    <div class="logo-link">
      <img src="/assets/images/logo/logo.png" alt="Hospital CMS Logo" class="logo-img">
      <span class="logo-title">Hospital CMS</span>
    </div>`;

  // The homepage is the role selection screen: reset the session and show only the logo.
  const path = window.location.pathname;
  if (path.endsWith("/") || path.endsWith("/index.html")) {
    localStorage.removeItem("userRole");
    localStorage.removeItem("token");
    headerDiv.innerHTML = `<header class="header">${logo}</header>`;
    return;
  }

  const role = localStorage.getItem("userRole");
  const token = localStorage.getItem("token");

  if ((role === "loggedPatient" || role === "admin" || role === "doctor") && !token) {
    localStorage.removeItem("userRole");
    alert("Session expired or invalid login. Please log in again.");
    window.location.href = "/";
    return;
  }

  let navContent = "";

  if (role === "admin") {
    navContent = `
      <button id="addDocBtn" class="adminBtn">Add Doctor</button>
      <a href="#" id="logoutLink">Logout</a>`;
  } else if (role === "doctor") {
    navContent = `
      <button id="doctorHome" class="adminBtn">Home</button>
      <a href="#" id="logoutLink">Logout</a>`;
  } else if (role === "patient") {
    navContent = `
      <button id="patientLogin" class="adminBtn">Login</button>
      <button id="patientSignup" class="adminBtn">Sign Up</button>`;
  } else if (role === "loggedPatient") {
    navContent = `
      <button id="home" class="adminBtn">Home</button>
      <button id="patientAppointments" class="adminBtn">Appointments</button>
      <a href="#" id="logoutPatientLink">Logout</a>`;
  }

  headerDiv.innerHTML = `<header class="header">${logo}<nav>${navContent}</nav></header>`;
  attachHeaderButtonListeners();
}

// Header elements are created dynamically, so listeners are attached after insertion.
// Add Doctor is bound in adminDashboard.js; patient Login / Sign Up in patientDashboard.js.
function attachHeaderButtonListeners() {
  const onClick = (id, handler) => {
    const element = document.getElementById(id);
    if (element) {
      element.addEventListener("click", (event) => {
        event.preventDefault();
        handler();
      });
    }
  };

  onClick("doctorHome", () => selectRole("doctor"));
  onClick("home", () => { window.location.href = "/pages/loggedPatientDashboard.html"; });
  onClick("patientAppointments", () => { window.location.href = "/pages/patientAppointments.html"; });
  onClick("logoutLink", logout);
  onClick("logoutPatientLink", logoutPatient);
}

function logout() {
  localStorage.removeItem("token");
  localStorage.removeItem("userRole");
  window.location.href = "/";
}

// A logged-out patient stays a "patient", so Login / Sign Up are shown again.
function logoutPatient() {
  localStorage.removeItem("token");
  localStorage.setItem("userRole", "patient");
  window.location.href = "/pages/patientDashboard.html";
}

renderHeader();
