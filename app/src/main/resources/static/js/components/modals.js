/* ============================================================
   modals.js - markup for every modal used in the app.
   The form submit handlers call the service files, which are
   implemented in the next lab.
   ============================================================ */

const templates = {
  adminLogin: `
    <h2>Admin Log In</h2>
    <input type="text" id="username" class="input-field" placeholder="Username" />
    <input type="password" id="password" class="input-field" placeholder="Password" />
    <button class="submit-btn" id="adminLoginBtn">Log In</button>`,

  doctorLogin: `
    <h2>Doctor Log In</h2>
    <input type="email" id="doctorEmail" class="input-field" placeholder="Email" />
    <input type="password" id="doctorPassword" class="input-field" placeholder="Password" />
    <button class="submit-btn" id="doctorLoginBtn">Log In</button>`,

  patientLogin: `
    <h2>Patient Log In</h2>
    <input type="email" id="email" class="input-field" placeholder="Email" />
    <input type="password" id="password" class="input-field" placeholder="Password" />
    <button class="submit-btn" id="loginBtn">Log In</button>`,

  patientSignup: `
    <h2>Patient Sign Up</h2>
    <input type="text" id="name" class="input-field" placeholder="Full name" />
    <input type="email" id="email" class="input-field" placeholder="Email" />
    <input type="password" id="password" class="input-field" placeholder="Password" />
    <input type="text" id="phone" class="input-field" placeholder="Phone number" />
    <input type="text" id="address" class="input-field" placeholder="Address" />
    <button class="submit-btn" id="signupBtn">Sign Up</button>`,

  addDoctor: `
    <h2>Add Doctor</h2>
    <input type="text" id="doctorName" class="input-field" placeholder="Doctor name" />
    <select id="specialization" class="select-dropdown">
      <option value="">Specialization</option>
      <option value="cardiologist">Cardiologist</option>
      <option value="dermatologist">Dermatologist</option>
      <option value="neurologist">Neurologist</option>
      <option value="orthopedic">Orthopedic</option>
      <option value="pediatrician">Pediatrician</option>
      <option value="general">General Physician</option>
    </select>
    <input type="email" id="doctorEmail" class="input-field" placeholder="Email" />
    <input type="password" id="doctorPassword" class="input-field" placeholder="Password" />
    <input type="text" id="doctorPhone" class="input-field" placeholder="Phone number" />
    <div class="checkbox-group"><input type="checkbox" value="09:00-10:00" /> 09:00 - 10:00</div>
    <div class="checkbox-group"><input type="checkbox" value="10:00-11:00" /> 10:00 - 11:00</div>
    <div class="checkbox-group"><input type="checkbox" value="14:00-15:00" /> 14:00 - 15:00</div>
    <div class="checkbox-group"><input type="checkbox" value="16:00-17:00" /> 16:00 - 17:00</div>
    <button class="submit-btn" id="saveDoctorBtn">Save</button>`
};

export function openModal(type) {
  const html = templates[type];
  if (!html) {
    console.warn("Unknown modal type:", type);
    return;
  }
  showModal(html);
}

export function closeModal() {
  hideModal();
}

/* Exposed globally so inline onclick handlers in the header
   and the classic scripts can call them. */
window.openModal = openModal;
window.closeModal = closeModal;
