/* ============================================================
   doctorCard.js - reusable doctor card used by the admin and
   patient dashboards. Buttons depend on the logged in role.
   ============================================================ */

import { deleteDoctor } from "../services/doctorServices.js";
import { getPatientData } from "../services/patientServices.js";
import { showBookingOverlay } from "../loggedPatient.js";

export function createDoctorCard(doctor) {
  // Main card container
  const card = document.createElement("div");
  card.classList.add("doctor-card");

  const role = localStorage.getItem("userRole");

  // ---------- Doctor information ----------
  const infoDiv = document.createElement("div");
  infoDiv.classList.add("doctor-info");

  const name = document.createElement("h3");
  name.textContent = doctor.name;

  const specialization = document.createElement("p");
  specialization.textContent = "Specialty: " + doctor.specialty;

  const email = document.createElement("p");
  email.textContent = "Email: " + doctor.email;

  const availability = document.createElement("p");
  availability.textContent =
    "Available: " + (doctor.availableTimes || []).join(", ");

  infoDiv.appendChild(name);
  infoDiv.appendChild(specialization);
  infoDiv.appendChild(email);
  infoDiv.appendChild(availability);

  // ---------- Role based actions ----------
  const actionsDiv = document.createElement("div");
  actionsDiv.classList.add("card-actions");

  if (role === "admin") {
    const removeBtn = document.createElement("button");
    removeBtn.textContent = "Delete";

    removeBtn.addEventListener("click", async () => {
      const confirmed = confirm(`Delete Dr. ${doctor.name}?`);
      if (!confirmed) return;

      const token = localStorage.getItem("token");
      try {
        const result = await deleteDoctor(doctor.id, token);
        if (result && result.success) {
          card.remove();
          alert(result.message || "Doctor deleted successfully.");
        } else {
          alert((result && result.message) || "Unable to delete the doctor.");
        }
      } catch (error) {
        console.error("Error deleting doctor:", error);
        alert("Something went wrong while deleting the doctor.");
      }
    });

    actionsDiv.appendChild(removeBtn);
  } else if (role === "patient") {
    const bookNow = document.createElement("button");
    bookNow.textContent = "Book Now";

    bookNow.addEventListener("click", () => {
      alert("Patient needs to login first.");
    });

    actionsDiv.appendChild(bookNow);
  } else if (role === "loggedPatient") {
    const bookNow = document.createElement("button");
    bookNow.textContent = "Book Now";

    bookNow.addEventListener("click", async (event) => {
      const token = localStorage.getItem("token");
      const patientData = await getPatientData(token);
      showBookingOverlay(event, doctor, patientData);
    });

    actionsDiv.appendChild(bookNow);
  }

  // ---------- Final assembly ----------
  card.appendChild(infoDiv);
  card.appendChild(actionsDiv);

  return card;
}
