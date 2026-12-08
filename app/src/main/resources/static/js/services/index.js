/* ============================================================
   index.js - landing page service.
   Loads the modal component so that the role buttons can open
   the admin / doctor login forms. The login API calls are
   implemented in the next lab.
   ============================================================ */

import "../components/modals.js";

document.addEventListener("DOMContentLoaded", () => {
  const modalBody = document.getElementById("modal-body");
  if (!modalBody) return;

  // Delegated listener so the buttons inside the modal work even
  // though their markup is injected after the page has loaded.
  modalBody.addEventListener("click", (event) => {
    const id = event.target && event.target.id;
    if (id === "adminLoginBtn" || id === "doctorLoginBtn") {
      alert("Login is wired up to the backend in the next lab.");
    }
  });
});
