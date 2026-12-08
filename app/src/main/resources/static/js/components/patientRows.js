/* patientRows.js - builds a row of the doctor's patient table.
   Fully implemented in the next lab. */

export function createPatientRow(patient) {
  const row = document.createElement("tr");
  row.innerHTML = `
    <td>${patient.id}</td>
    <td>${patient.name}</td>
    <td>${patient.phone}</td>
    <td>${patient.email}</td>
    <td><button class="prescription-btn">Add</button></td>`;
  return row;
}
