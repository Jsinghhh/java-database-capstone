# User Stories - Smart Clinic Management System

This document defines the user stories for the three roles supported by the
Smart Clinic Management System: Admin, Patient and Doctor.

---

## Admin User Stories

### Story 1: Admin log in

**Title:**
_As an admin, I want to log into the portal with my username and password, so that I can manage the platform securely._

**Acceptance Criteria:**
1. The admin portal presents a login form with username and password fields.
2. Valid credentials return a session token and open the admin dashboard.
3. Invalid credentials are rejected and the admin stays on the login screen.

**Priority:** High
**Story Points:** 3
**Notes:**
- The token is validated on every admin route before the dashboard renders.

### Story 2: Add a doctor to the portal

**Title:**
_As an admin, I want to add a new doctor to the portal, so that patients can find and book appointments with them._

**Acceptance Criteria:**
1. The admin can open an Add Doctor form from the dashboard.
2. The form captures name, specialization, email, password, phone and available time slots.
3. On save the doctor is persisted and appears immediately in the doctor list.

**Priority:** High
**Story Points:** 5
**Notes:**
- Duplicate email addresses are rejected with a clear message.

### Story 3: Run usage reports

**Title:**
_As an admin, I want to run reports on appointments and doctor workload, so that I can track how the clinic is being used._

**Acceptance Criteria:**
1. A daily report lists every appointment for a given date with doctor and patient details.
2. A monthly report identifies the doctor who saw the most patients.
3. A yearly report identifies the doctor who saw the most patients across the year.

**Priority:** Medium
**Story Points:** 5
**Notes:**
- Implemented as MySQL stored procedures in database/stored_procedures.sql.

---

## Patient User Stories

### Story 1: Browse doctors before signing up

**Title:**
_As a patient, I want to view the list of available doctors without logging in, so that I can explore my options before registering._

**Acceptance Criteria:**
1. The patient landing page lists every registered doctor.
2. Each entry shows name, specialty, email and available time slots.
3. No authentication token is required to read the list.

**Priority:** High
**Story Points:** 3
**Notes:**
- Booking still requires the patient to be logged in.

### Story 2: Sign up and log in

**Title:**
_As a patient, I want to register with my details and log in, so that I can book appointments._

**Acceptance Criteria:**
1. Sign up captures name, email, password, phone and address.
2. Validation rejects a password under six characters, a malformed email and a phone that is not ten digits.
3. Valid credentials return a token and open the patient dashboard.

**Priority:** High
**Story Points:** 5
**Notes:**
- Duplicate email or phone returns a conflict rather than creating a second account.

### Story 3: Search for a doctor by name

**Title:**
_As a patient, I want to search for a doctor by name and filter by specialty and availability, so that I can quickly find the right one._

**Acceptance Criteria:**
1. Typing a name filters the doctor list as the patient types.
2. The specialty and availability filters can be combined with the search term.
3. A search with no matches shows a clear no doctors found message.

**Priority:** High
**Story Points:** 5
**Notes:**
- Backed by GET /doctor/filter/{name}/{time}/{speciality}.

### Story 4: View my appointments

**Title:**
_As a patient, I want to see all the appointments I have booked, so that I can keep track of my visits._

**Acceptance Criteria:**
1. The patient dashboard lists only the logged in patient's appointments.
2. Each entry shows the doctor name, date, time and status.
3. Another patient's appointments are never returned.

**Priority:** Medium
**Story Points:** 3
**Notes:**
- Backed by GET /patient/{id}/{user}/{token}.

---

## Doctor User Stories

### Story 1: Doctor log in

**Title:**
_As a doctor, I want to log in with my email and password, so that I can reach my own dashboard securely._

**Acceptance Criteria:**
1. The doctor portal presents a login form with email and password fields.
2. Valid credentials return a token and open the doctor dashboard.
3. A doctor token cannot be used to reach the admin or patient dashboards.

**Priority:** High
**Story Points:** 3
**Notes:**
- Token role is checked on every dashboard route.

### Story 2: View my appointment list

**Title:**
_As a doctor, I want to see all the appointments booked with me, so that I can prepare for my day._

**Acceptance Criteria:**
1. The dashboard defaults to today's appointments.
2. Each row shows the patient id, name, phone number and email.
3. Picking another date reloads the list for that date.

**Priority:** High
**Story Points:** 5
**Notes:**
- A doctor only ever sees their own appointments.

### Story 3: Manage my availability

**Title:**
_As a doctor, I want to maintain my available time slots, so that patients can only book when I am actually free._

**Acceptance Criteria:**
1. Available slots are stored against the doctor record.
2. Slots are shown to patients on the doctor card.
3. Availability can be queried for a specific doctor and date.

**Priority:** Medium
**Story Points:** 5
**Notes:**
- Backed by GET /doctor/availability/{user}/{doctorId}/{date}/{token}.

### Story 4: Add a prescription

**Title:**
_As a doctor, I want to record a prescription against an appointment, so that the patient has a record of their treatment._

**Acceptance Criteria:**
1. Each appointment row offers an Add prescription action.
2. The prescription captures medication, dosage and notes.
3. Prescriptions are stored in MongoDB and linked to the appointment.

**Priority:** Medium
**Story Points:** 5
**Notes:**
- Prescriptions are free form, which is why they live in MongoDB rather than MySQL.
