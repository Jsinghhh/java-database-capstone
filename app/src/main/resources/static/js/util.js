/* ============================================================
   util.js - small helpers shared across every page
   ============================================================ */

function setRole(role) {
  localStorage.setItem("userRole", role);
}

function getRole() {
  return localStorage.getItem("userRole");
}

function getToken() {
  return localStorage.getItem("token");
}

function clearSession() {
  localStorage.removeItem("token");
  localStorage.removeItem("userRole");
}

/* Injects markup into the shared modal and shows it. */
function showModal(html) {
  const modal = document.getElementById("modal");
  const modalBody = document.getElementById("modal-body");
  if (!modal || !modalBody) return;

  modalBody.innerHTML = html;
  modal.classList.add("active");
}

function hideModal() {
  const modal = document.getElementById("modal");
  if (modal) modal.classList.remove("active");
}

/* Close on the X button or on a click outside the modal box. */
document.addEventListener("DOMContentLoaded", () => {
  const closeBtn = document.getElementById("closeModal");
  if (closeBtn) closeBtn.addEventListener("click", hideModal);

  const modal = document.getElementById("modal");
  if (modal) {
    modal.addEventListener("click", (event) => {
      if (event.target === modal) hideModal();
    });
  }
});
