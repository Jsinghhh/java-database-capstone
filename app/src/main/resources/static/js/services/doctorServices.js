/* =========================================================
   doctorServices.js - all API calls related to doctors
   ========================================================= */

import { DOCTOR_API } from "../config/config.js";

/* Path segments cannot be empty, so unset filters are sent as "null". */
function toPathValue(value) {
  return value === undefined || value === null || value === "" ? "null" : value;
}

/* ---------------------------------------------------------
   Fetch every doctor
   --------------------------------------------------------- */
export async function getDoctors() {
  try {
    const response = await fetch(DOCTOR_API);
    const data = await response.json();
    return data.doctors || [];
  } catch (error) {
    console.error("Error fetching doctors :: ", error);
    return [];
  }
}

/* ---------------------------------------------------------
   Delete a doctor (admin only)
   --------------------------------------------------------- */
export async function deleteDoctor(id, token) {
  try {
    const response = await fetch(DOCTOR_API + "/" + id + "/" + token, {
      method: "DELETE",
    });
    const result = await response.json();
    return {
      success: response.ok,
      message: result.message || "Doctor deleted successfully.",
    };
  } catch (error) {
    console.error("Error deleting doctor :: ", error);
    return { success: false, message: "Unable to delete the doctor." };
  }
}

/* ---------------------------------------------------------
   Save (add) a new doctor (admin only)
   --------------------------------------------------------- */
export async function saveDoctor(doctor, token) {
  try {
    const response = await fetch(DOCTOR_API + "/" + token, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(doctor),
    });
    const result = await response.json();
    return {
      success: response.ok,
      message: result.message || "Doctor added successfully.",
    };
  } catch (error) {
    console.error("Error saving doctor :: ", error);
    return { success: false, message: "Unable to add the doctor." };
  }
}

/* ---------------------------------------------------------
   Filter doctors by name, available time and specialty
   --------------------------------------------------------- */
export async function filterDoctors(name, time, specialty) {
  try {
    const url =
      DOCTOR_API +
      "/filter/" +
      toPathValue(name) +
      "/" +
      toPathValue(time) +
      "/" +
      toPathValue(specialty);

    const response = await fetch(url);

    if (!response.ok) {
      console.error("Failed to filter doctors :: ", response.status);
      return [];
    }

    const data = await response.json();
    return data.doctors || [];
  } catch (error) {
    console.error("Error filtering doctors :: ", error);
    alert("Something went wrong while filtering doctors.");
    return [];
  }
}
