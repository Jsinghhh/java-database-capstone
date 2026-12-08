/* =========================================================
   appointmentRecordService.js - appointment API calls used
   by the doctor dashboard
   ========================================================= */

import { APPOINTMENT_API } from "../config/config.js";

function toPathValue(value) {
  return value === undefined || value === null || value === "" ? "null" : value;
}

/* ---------------------------------------------------------
   All appointments of the logged in doctor for one date,
   optionally narrowed down by patient name.
   --------------------------------------------------------- */
export async function getAllAppointments(date, patientName, token) {
  try {
    const url =
      APPOINTMENT_API +
      "/" +
      toPathValue(date) +
      "/" +
      toPathValue(patientName) +
      "/" +
      token;

    const response = await fetch(url);

    if (!response.ok) {
      console.error("Failed to fetch appointments :: ", response.status);
      return [];
    }

    const data = await response.json();
    return data.appointments || [];
  } catch (error) {
    console.error("Error fetching appointments :: ", error);
    return [];
  }
}
