/* =========================================================
   doctorDashboard.js - appointments of the logged in doctor
   ========================================================= */

import { getAllAppointments } from "./services/appointmentRecordService.js";
import { createPatientRow } from "./components/patientRows.js";

/* --------------------- global state --------------------- */
const tableBody = document.getElementById("patientTableBody");
let selectedDate = new Date().toISOString().split("T")[0];
const token = localStorage.getItem("token");
let patientName = null;

document.addEventListener("DOMContentLoaded", () => {
  if (typeof renderContent === "function") {
    renderContent();
  }

  /* Search by patient name. */
  const searchBar = document.getElementById("searchBar");
  if (searchBar) {
    searchBar.addEventListener("input", (event) => {
      const value = event.target.value.trim();
      patientName = value !== "" ? value : "null";
      loadAppointments();
    });
  }

  /* Back to today. */
  const todayButton = document.getElementById("todayButton");
  const datePicker = document.getElementById("datePicker");

  if (todayButton) {
    todayButton.addEventListener("click", () => {
      selectedDate = new Date().toISOString().split("T")[0];
      if (datePicker) datePicker.value = selectedDate;
      loadAppointments();
    });
  }

  /* Any other date. */
  if (datePicker) {
    datePicker.value = selectedDate;
    datePicker.addEventListener("change", (event) => {
      selectedDate = event.target.value;
      loadAppointments();
    });
  }

  loadAppointments();
});

/* ---------------------------------------------------------
   Load the appointments for the selected date / search term
   --------------------------------------------------------- */
async function loadAppointments() {
  const body = tableBody || document.getElementById("patientTableBody");
  if (!body) return;

  try {
    const appointments = await getAllAppointments(
      selectedDate,
      patientName,
      token
    );

    body.innerHTML = "";

    if (!appointments || appointments.length === 0) {
      body.innerHTML =
        '<tr><td colspan="5" class="noPatientRecord">' +
        "No Appointments found for today." +
        "</td></tr>";
      return;
    }

    appointments.forEach((appointment) => {
      const source = appointment.patient || appointment;
      const patient = {
        id: source.patientId ?? source.id,
        name: source.patientName ?? source.name,
        phone: source.patientPhone ?? source.phone,
        email: source.patientEmail ?? source.email,
      };
      body.appendChild(createPatientRow(patient));
    });
  } catch (error) {
    console.error("Error loading appointments :: ", error);
    body.innerHTML =
      '<tr><td colspan="5" class="noPatientRecord">' +
      "Error loading appointments. Try again later." +
      "</td></tr>";
  }
}
