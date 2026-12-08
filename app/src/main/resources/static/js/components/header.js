/* ============================================================
   header.js - reusable, role aware header component
   Rendered into <div id="header"></div> on every page.
   ============================================================ */

function renderHeader() {
  const headerDiv = document.getElementById("header");
  if (!headerDiv) return;

  // The landing page must never show a role based header,
  // so any left over session data is cleared there.
  if (window.location.pathname.endsWith("/")) {
    localStorage.removeItem("userRole");
    localStorage.removeItem("token");
  }

  const role = localStorage.getItem("userRole");
  const token = localStorage.getItem("token");

  // Guard against an expired or tampered session.
  if ((role === "loggedPatient" || role === "admin" || role === "doctor") && !token) {
    localStorage.removeItem("userRole");
    alert("Session expired or invalid login. Please log in again.");
    window.location.href = "/";
    return;
  }

  let headerContent = `<header class="header">
      <div class="logo-section">
        <img src="/assets/images/logo/logo.png" alt="Clinic logo" class="logo-img" />
        <span class="logo-title">Clinic Management System</span>
      </div>
      <nav>`;

  if (role === "admin") {
    headerContent += `
        <button id="addDocBtn" class="adminBtn" onclick="openModal('addDoctor')">Add Doctor</button>
        <a href="#" id="logoutLink">Logout</a>`;
  } else if (role === "doctor") {
    headerContent += `
        <button id="doctorHomeBtn" class="adminBtn">Home</button>
        <a href="#" id="logoutLink">Logout</a>`;
  } else if (role === "patient") {
    headerContent += `
        <button id="patientLogin" class="adminBtn">Login</button>
        <button id="patientSignup" class="adminBtn">Sign Up</button>`;
  } else if (role === "loggedPatient") {
    headerContent += `
        <button id="home" class="adminBtn">Home</button>
        <button id="patientAppointments" class="adminBtn">Appointments</button>
        <a href="#" id="logoutPatientLink">Logout</a>`;
  }

  headerContent += `
      </nav>
    </header>`;

  headerDiv.innerHTML = headerContent;
  attachHeaderButtonListeners();
}

/* Listeners are attached after injection because the buttons
   are created dynamically and may not exist for every role. */
function attachHeaderButtonListeners() {
  const patientLoginBtn = document.getElementById("patientLogin");
  if (patientLoginBtn) {
    patientLoginBtn.addEventListener("click", () => openModal("patientLogin"));
  }

  const patientSignupBtn = document.getElementById("patientSignup");
  if (patientSignupBtn) {
    patientSignupBtn.addEventListener("click", () => openModal("patientSignup"));
  }

  const doctorHomeBtn = document.getElementById("doctorHomeBtn");
  if (doctorHomeBtn) {
    doctorHomeBtn.addEventListener("click", () => {
      window.location.href = "/doctorDashboard";
    });
  }

  const homeBtn = document.getElementById("home");
  if (homeBtn) {
    homeBtn.addEventListener("click", () => {
      window.location.href = "/pages/loggedPatientDashboard.html";
    });
  }

  const appointmentsBtn = document.getElementById("patientAppointments");
  if (appointmentsBtn) {
    appointmentsBtn.addEventListener("click", () => {
      window.location.href = "/pages/patientAppointments.html";
    });
  }

  const logoutLink = document.getElementById("logoutLink");
  if (logoutLink) {
    logoutLink.addEventListener("click", (event) => {
      event.preventDefault();
      logout();
    });
  }

  const logoutPatientLink = document.getElementById("logoutPatientLink");
  if (logoutPatientLink) {
    logoutPatientLink.addEventListener("click", (event) => {
      event.preventDefault();
      logoutPatient();
    });
  }
}

/* Full logout: clears the session and returns to the role picker. */
function logout() {
  localStorage.removeItem("token");
  localStorage.removeItem("userRole");
  window.location.href = "/";
}

/* Patient logout: keeps the "patient" role so that the
   Login / Sign Up buttons are shown again. */
function logoutPatient() {
  localStorage.removeItem("token");
  localStorage.setItem("userRole", "patient");
  window.location.href = "/pages/patientDashboard.html";
}

document.addEventListener("DOMContentLoaded", renderHeader);
