/* =========================================================
   index.js - role based login handling for the landing page
   ========================================================= */

import { openModal } from "../components/modals.js";
import { API_BASE_URL } from "../config/config.js";

const ADMIN_API = API_BASE_URL + "/admin";
const DOCTOR_API = API_BASE_URL + "/doctor/login";

document.addEventListener("DOMContentLoaded", () => {
  /* Role buttons on the landing page open the matching login modal. */
  const adminBtn = document.getElementById("adminBtn");
  const doctorBtn = document.getElementById("doctorBtn");

  if (adminBtn) {
    adminBtn.addEventListener("click", () => openModal("adminLogin"));
  }
  if (doctorBtn) {
    doctorBtn.addEventListener("click", () => openModal("doctorLogin"));
  }

  /* The modal markup is injected after the page has loaded, so the click
     is handled on the container that is always present. */
  const modalBody = document.getElementById("modal-body");
  if (!modalBody) return;

  modalBody.addEventListener("click", (event) => {
    const id = event.target && event.target.id;
    if (id === "adminLoginBtn") adminLoginHandler();
    if (id === "doctorLoginBtn") doctorLoginHandler();
  });
});

/* ---------------------------------------------------------
   Admin login
   --------------------------------------------------------- */
async function adminLoginHandler() {
  const usernameField = document.getElementById("username");
  const passwordField = document.getElementById("password");
  if (!usernameField || !passwordField) return;

  const admin = {
    username: usernameField.value.trim(),
    password: passwordField.value,
  };

  try {
    const response = await fetch(ADMIN_API, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(admin),
    });

    if (response.ok) {
      const data = await response.json();
      localStorage.setItem("token", data.token);
      selectRole("admin");
    } else {
      alert("Invalid credentials!");
    }
  } catch (error) {
    console.error("Admin login failed :: ", error);
    alert("Something went wrong. Please try again later.");
  }
}

/* ---------------------------------------------------------
   Doctor login
   --------------------------------------------------------- */
async function doctorLoginHandler() {
  const emailField = document.getElementById("doctorEmail");
  const passwordField = document.getElementById("doctorPassword");
  if (!emailField || !passwordField) return;

  const doctor = {
    email: emailField.value.trim(),
    password: passwordField.value,
  };

  try {
    const response = await fetch(DOCTOR_API, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(doctor),
    });

    if (response.ok) {
      const data = await response.json();
      localStorage.setItem("token", data.token);
      selectRole("doctor");
    } else {
      alert("Invalid credentials!");
    }
  } catch (error) {
    console.error("Doctor login failed :: ", error);
    alert("Something went wrong. Please try again later.");
  }
}

/* Exposed globally so inline handlers in the modal markup can call them. */
window.adminLoginHandler = adminLoginHandler;
window.doctorLoginHandler = doctorLoginHandler;
