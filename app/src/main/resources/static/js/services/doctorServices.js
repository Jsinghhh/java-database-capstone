/* doctorServices.js - doctor API calls.
   Fully implemented in the next lab (service files). */

import { DOCTOR_API } from "../config/config.js";

export async function deleteDoctor(id, token) {
  console.warn("deleteDoctor() is implemented in the next lab.", id, token, DOCTOR_API);
  return { success: false, message: "Doctor service is not wired up yet." };
}
