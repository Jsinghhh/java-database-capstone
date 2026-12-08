/* =========================================================
   patientDashboard.js - doctor listing, signup and login
   for a (not yet logged in) patient
   ========================================================= */

import { createDoctorCard } from "./components/doctorCard.js";
import { openModal, closeModal } from "./components/modals.js";
import { getDoctors, filterDoctors } from "./services/doctorServices.js";
import { patientLogin, patientSignup } from "./services/patientServices.js";

document.addEventListener("DOMContentLoaded", () => {
  /* Buttons rendered by the header. */
  const signupBtn = document.getElementById("patientSignup");
  const loginBtn = document.getElementById("patientLogin");

  if (signupBtn) {
    signupBtn.addEventListener("click", () => openModal("patientSignup"));
  }
  if (loginBtn) {
    loginBtn.addEventListener("click", () => openModal("patientLogin"));
  }

  /* Search box and filters. */
  const searchBar = document.getElementById("searchBar");
  const filterTime = document.getElementById("filterTime");
  const filterSpecialty = document.getElementById("filterSpecialty");

  if (searchBar) searchBar.addEventListener("input", filterDoctorsOnChange);
  if (filterTime) filterTime.addEventListener("change", filterDoctorsOnChange);
  if (filterSpecialty) {
    filterSpecialty.addEventListener("change", filterDoctorsOnChange);
  }

  /* Modal markup is injected later, so its buttons are delegated. */
  const modalBody = document.getElementById("modal-body");
  if (modalBody) {
    modalBody.addEventListener("click", (event) => {
      const id = event.target && event.target.id;
      if (id === "signupBtn") signupPatient();
      if (id === "loginBtn") loginPatient();
    });
  }

  loadDoctorCards();
});

/* ---------------------------------------------------------
   Doctor cards
   --------------------------------------------------------- */
async function loadDoctorCards() {
  try {
    const doctors = await getDoctors();
    renderDoctorCards(doctors);
  } catch (error) {
    console.error("Error loading doctors :: ", error);
    showMessage("Unable to load doctors right now.");
  }
}

function renderDoctorCards(doctors) {
  const contentDiv = document.getElementById("content");
  if (!contentDiv) return;

  contentDiv.innerHTML = "";

  if (!doctors || doctors.length === 0) {
    showMessage("No doctors found.");
    return;
  }

  doctors.forEach((doctor) => {
    contentDiv.appendChild(createDoctorCard(doctor));
  });
}

async function filterDoctorsOnChange() {
  const searchBar = document.getElementById("searchBar");
  const filterTime = document.getElementById("filterTime");
  const filterSpecialty = document.getElementById("filterSpecialty");

  const name = searchBar ? searchBar.value.trim() : "";
  const time = filterTime ? filterTime.value : "";
  const specialty = filterSpecialty ? filterSpecialty.value : "";

  try {
    const doctors = await filterDoctors(
      name || null,
      time || null,
      specialty || null
    );

    if (doctors && doctors.length > 0) {
      renderDoctorCards(doctors);
    } else {
      showMessage("No doctors found with the given filters.");
    }
  } catch (error) {
    console.error("Error filtering doctors :: ", error);
    alert("Something went wrong while filtering doctors.");
  }
}

/* ---------------------------------------------------------
   Patient signup
   --------------------------------------------------------- */
async function signupPatient() {
  const data = {
    name: getValue("name"),
    email: getValue("email"),
    password: getValue("password"),
    phone: getValue("phone"),
    address: getValue("address"),
  };

  if (!data.name || !data.email || !data.password) {
    alert("Name, email and password are required.");
    return;
  }

  try {
    const { success, message } = await patientSignup(data);

    if (success) {
      alert(message || "Signup successful. Please log in.");
      closeModal();
      window.location.reload();
    } else {
      alert(message || "Signup failed. Please try again.");
    }
  } catch (error) {
    console.error("Error signing up :: ", error);
    alert("Something went wrong while signing up.");
  }
}

/* ---------------------------------------------------------
   Patient login
   --------------------------------------------------------- */
async function loginPatient() {
  const credentials = {
    email: getValue("email"),
    password: getValue("password"),
  };

  try {
    const response = await patientLogin(credentials);

    if (response && response.ok) {
      const result = await response.json();
      localStorage.setItem("token", result.token);
      selectRole("loggedPatient");
    } else {
      alert("Invalid credentials!");
    }
  } catch (error) {
    console.error("Error logging in :: ", error);
    alert("Something went wrong while logging in.");
  }
}

/* ---------------------------------------------------------
   Helpers
   --------------------------------------------------------- */
function getValue(id) {
  const field = document.getElementById(id);
  return field ? field.value.trim() : "";
}

function showMessage(text) {
  const contentDiv = document.getElementById("content");
  if (contentDiv) {
    contentDiv.innerHTML = '<p class="noPatientRecord">' + text + "</p>";
  }
}

window.signupPatient = signupPatient;
window.loginPatient = loginPatient;
