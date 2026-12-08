/* =========================================================
   adminDashboard.js - manages the doctors shown to an admin
   ========================================================= */

import { openModal, closeModal } from "./components/modals.js";
import { createDoctorCard } from "./components/doctorCard.js";
import {
  getDoctors,
  filterDoctors,
  saveDoctor,
} from "./services/doctorServices.js";

document.addEventListener("DOMContentLoaded", () => {
  /* The "Add Doctor" button is rendered by the header. */
  const addDocBtn = document.getElementById("addDocBtn");
  if (addDocBtn) {
    addDocBtn.addEventListener("click", () => openModal("addDoctor"));
  }

  /* Search box and the two filter dropdowns. */
  const searchBar = document.getElementById("searchBar");
  const filterTime = document.getElementById("filterTime");
  const filterSpecialty = document.getElementById("filterSpecialty");

  if (searchBar) searchBar.addEventListener("input", filterDoctorsOnChange);
  if (filterTime) filterTime.addEventListener("change", filterDoctorsOnChange);
  if (filterSpecialty) {
    filterSpecialty.addEventListener("change", filterDoctorsOnChange);
  }

  /* The modal markup is injected later, so the save click is delegated. */
  const modalBody = document.getElementById("modal-body");
  if (modalBody) {
    modalBody.addEventListener("click", (event) => {
      if (event.target && event.target.id === "saveDoctorBtn") {
        adminAddDoctor();
      }
    });
  }

  loadDoctorCards();
});

/* ---------------------------------------------------------
   Load every doctor and show them as cards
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

/* ---------------------------------------------------------
   Render a list of doctors into the content area
   --------------------------------------------------------- */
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

/* ---------------------------------------------------------
   Search / filter handler
   --------------------------------------------------------- */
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
   Collect the Add Doctor form and save it
   --------------------------------------------------------- */
async function adminAddDoctor() {
  const token = localStorage.getItem("token");
  if (!token) {
    alert("Your session has expired. Please log in again.");
    return;
  }

  const name = getValue("doctorName");
  const specialty = getValue("specialization");
  const email = getValue("doctorEmail");
  const password = getValue("doctorPassword");
  const phone = getValue("doctorPhone");

  const availableTimes = Array.from(
    document.querySelectorAll("#modal-body input[type='checkbox']:checked")
  ).map((checkbox) => checkbox.value);

  if (!name || !email || !password) {
    alert("Name, email and password are required.");
    return;
  }

  const doctor = { name, specialty, email, password, phone, availableTimes };

  try {
    const result = await saveDoctor(doctor, token);

    if (result.success) {
      alert(result.message || "Doctor added successfully.");
      closeModal();
      loadDoctorCards();
    } else {
      alert(result.message || "Failed to add the doctor.");
    }
  } catch (error) {
    console.error("Error adding doctor :: ", error);
    alert("Something went wrong while adding the doctor.");
  }
}

/* ---------------------------------------------------------
   Small helpers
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

window.adminAddDoctor = adminAddDoctor;
