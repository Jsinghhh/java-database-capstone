/* =========================================================
   patientServices.js - all API calls related to patients
   ========================================================= */

import { PATIENT_API } from "../config/config.js";

function toPathValue(value) {
  return value === undefined || value === null || value === "" ? "null" : value;
}

/* ---------------------------------------------------------
   Register a new patient
   --------------------------------------------------------- */
export async function patientSignup(data) {
  try {
    const response = await fetch(PATIENT_API, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(data),
    });

    const result = await response.json();

    return {
      success: response.ok,
      message: result.message || "Signup successful.",
    };
  } catch (error) {
    console.error("Error signing up patient :: ", error);
    return { success: false, message: "Unable to sign up right now." };
  }
}

/* ---------------------------------------------------------
   Patient login - the raw response is returned so the caller
   can read the status code and pull the token out itself.
   --------------------------------------------------------- */
export async function patientLogin(data) {
  return await fetch(PATIENT_API + "/login", {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(data),
  });
}

/* ---------------------------------------------------------
   Details of the logged in patient
   --------------------------------------------------------- */
export async function getPatientData(token) {
  try {
    const response = await fetch(PATIENT_API + "/" + token);
    const data = await response.json();
    if (response.ok) return data.patient;
    return null;
  } catch (error) {
    console.error("Error fetching patient data :: ", error);
    return null;
  }
}

/* ---------------------------------------------------------
   Appointments for a patient - shared by both dashboards,
   "user" is either "patient" or "doctor".
   --------------------------------------------------------- */
export async function getPatientAppointments(id, token, user) {
  try {
    const response = await fetch(
      PATIENT_API + "/" + id + "/" + user + "/" + token
    );
    const data = await response.json();
    if (response.ok) return data.appointments;
    return null;
  } catch (error) {
    console.error("Error fetching patient appointments :: ", error);
    return null;
  }
}

/* ---------------------------------------------------------
   Filter appointments by condition (pending / consulted)
   and by doctor name.
   --------------------------------------------------------- */
export async function filterAppointments(condition, name, token) {
  try {
    const url =
      PATIENT_API +
      "/filter/" +
      toPathValue(condition) +
      "/" +
      toPathValue(name) +
      "/" +
      token;

    const response = await fetch(url);

    if (!response.ok) {
      console.error("Failed to filter appointments :: ", response.status);
      return { appointments: [] };
    }

    return await response.json();
  } catch (error) {
    console.error("Error filtering appointments :: ", error);
    alert("Something went wrong while filtering appointments.");
    return { appointments: [] };
  }
}
