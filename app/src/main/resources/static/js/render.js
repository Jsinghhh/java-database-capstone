/* ============================================================
   render.js - page level state and role selection
   ============================================================ */

/* Called by the role buttons on the landing page.
   The chosen role is stored so every later page can read it. */
function selectRole(role) {
  setRole(role);

  if (role === "admin") {
    openModal("adminLogin");
  } else if (role === "doctor") {
    openModal("doctorLogin");
  } else {
    window.location.href = "/pages/patientDashboard.html";
  }
}

/* Called on body load of the patient dashboard.
   The doctor list itself is fetched by the page module. */
function renderContent() {
  const content = document.getElementById("content");
  if (content && !content.innerHTML.trim()) {
    content.innerHTML = '<p class="noPatientRecord">Loading doctors...</p>';
  }
}
