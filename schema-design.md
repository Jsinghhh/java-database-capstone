# Smart Clinic Management System — Schema Design

This document captures the data design for the Smart Clinic Management System.
Structured, transactional, strongly-related data lives in **MySQL**. Free-form,
optional or fast-evolving data lives in **MongoDB**.

---

## MySQL Database Design

Seven tables cover the core operational domain: `patients`, `doctors`,
`admin`, `appointments`, `doctor_available_times`, `clinic_locations`,
and `payments`.

### Table: patients

- id: BIGINT, Primary Key, Auto Increment
- full_name: VARCHAR(100), Not Null
- email: VARCHAR(255), Not Null, Unique
- password_hash: VARCHAR(255), Not Null
- phone: VARCHAR(20), Not Null, Unique
- date_of_birth: DATE, Not Null
- gender: ENUM('MALE','FEMALE','OTHER'), Not Null
- address: VARCHAR(255)
- is_active: BOOLEAN, Not Null, Default TRUE
- created_at: DATETIME, Not Null, Default CURRENT_TIMESTAMP

> Notes
> - `email` and `phone` are the login/lookup keys, so both are UNIQUE.
> - Format validation (email regex, phone length) is done in the service layer
>   with Bean Validation annotations rather than in SQL, so the error messages
>   can be returned to the UI.
> - Never store a plaintext password; the column holds a BCrypt hash, which is
>   why it is sized at 255 and named `password_hash`.
> - `date_of_birth` is stored instead of age so the value never goes stale.

### Table: doctors

- id: BIGINT, Primary Key, Auto Increment
- full_name: VARCHAR(100), Not Null
- specialty: VARCHAR(60), Not Null
- email: VARCHAR(255), Not Null, Unique
- password_hash: VARCHAR(255), Not Null
- phone: VARCHAR(20), Not Null
- clinic_location_id: BIGINT, Foreign Key → clinic_locations(id), Nullable
- consultation_fee: DECIMAL(10,2), Not Null, Default 0.00
- is_active: BOOLEAN, Not Null, Default TRUE
- created_at: DATETIME, Not Null, Default CURRENT_TIMESTAMP

> Notes
> - `consultation_fee` is DECIMAL, never FLOAT/DOUBLE — money must not carry
>   binary rounding error.
> - `clinic_location_id` is nullable so a visiting/tele-consult doctor who is
>   not tied to one branch can still be registered.
> - A doctor can work at several branches in a larger clinic chain; if that
>   becomes a requirement, this FK is replaced by a `doctor_locations`
>   join table rather than being widened here.

### Table: admin

- id: BIGINT, Primary Key, Auto Increment
- username: VARCHAR(50), Not Null, Unique
- password_hash: VARCHAR(255), Not Null
- created_at: DATETIME, Not Null, Default CURRENT_TIMESTAMP

> Notes
> - Kept deliberately small. Admins authenticate and manage the clinic; they
>   are not clinical actors, so no specialty/patient data belongs here.

### Table: appointments

- id: BIGINT, Primary Key, Auto Increment
- doctor_id: BIGINT, Foreign Key → doctors(id), Not Null, ON DELETE RESTRICT
- patient_id: BIGINT, Foreign Key → patients(id), Not Null, ON DELETE RESTRICT
- appointment_time: DATETIME, Not Null
- duration_minutes: INT, Not Null, Default 60
- status: INT, Not Null, Default 0 (0 = Scheduled, 1 = Completed, 2 = Cancelled)
- reason: VARCHAR(255)
- created_at: DATETIME, Not Null, Default CURRENT_TIMESTAMP
- UNIQUE KEY uq_doctor_slot (doctor_id, appointment_time)
- INDEX idx_patient_time (patient_id, appointment_time)

> Notes
> - **Should a doctor be allowed overlapping appointments? No.** The composite
>   UNIQUE key on `(doctor_id, appointment_time)` blocks two bookings in the
>   same slot at the database level. Because slots are fixed-length and start
>   on the hour, that single constraint is enough; the service layer
>   additionally checks the booking falls inside a row of
>   `doctor_available_times` and is not in the past.
> - `status` is an INT per the project convention, mapped to an enum in the
>   JPA entity so the code never passes a bare integer around.
> - The index on `(patient_id, appointment_time)` serves the most common
>   query of the app: "show me this patient's upcoming and past visits".

### Table: doctor_available_times

- id: BIGINT, Primary Key, Auto Increment
- doctor_id: BIGINT, Foreign Key → doctors(id), Not Null, ON DELETE CASCADE
- available_date: DATE, Not Null
- start_time: TIME, Not Null
- end_time: TIME, Not Null
- is_booked: BOOLEAN, Not Null, Default FALSE
- UNIQUE KEY uq_doctor_window (doctor_id, available_date, start_time)

> Notes
> - **Should each doctor have their own time slots? Yes.** Availability is
>   per-doctor and per-day, so it earns its own table rather than a column on
>   `doctors`. Storing it as rows lets us query free slots with a plain
>   `WHERE doctor_id = ? AND available_date = ? AND is_booked = FALSE`.
> - CASCADE is correct here, unlike on appointments: a deleted doctor's future
>   availability windows are worthless and carry no clinical or legal record.
> - `end_time` must be greater than `start_time`; enforced by a CHECK
>   constraint on MySQL 8 and by validation in the service layer.

### Table: clinic_locations

- id: BIGINT, Primary Key, Auto Increment
- name: VARCHAR(100), Not Null
- address: VARCHAR(255), Not Null
- city: VARCHAR(80), Not Null
- phone: VARCHAR(20)

### Table: payments

- id: BIGINT, Primary Key, Auto Increment
- appointment_id: BIGINT, Foreign Key → appointments(id), Not Null, Unique
- amount: DECIMAL(10,2), Not Null
- method: ENUM('CASH','CARD','UPI','INSURANCE'), Not Null
- status: INT, Not Null, Default 0 (0 = Pending, 1 = Paid, 2 = Refunded)
- paid_at: DATETIME, Nullable
- created_at: DATETIME, Not Null, Default CURRENT_TIMESTAMP

> Notes
> - `appointment_id` is UNIQUE, which makes this a strict one-to-one with
>   `appointments` — one visit, one bill.
> - `paid_at` is nullable on purpose: a pending payment has no payment date,
>   and NULL is more honest than a sentinel date.

### Deletion and retention policy

**What happens if a patient is deleted? Their appointments are *not* deleted.**

Appointment, prescription and payment records are clinical and financial
history; cascading a delete through them would destroy an audit trail that a
clinic is legally required to keep. Therefore:

- `appointments` uses **ON DELETE RESTRICT** against both `patients` and
  `doctors` — the database refuses to orphan history.
- "Deleting" a patient or doctor is a **soft delete**: set `is_active = FALSE`.
  They disappear from booking screens and can no longer log in, while every
  past record stays intact and reportable.
- Only `doctor_available_times` cascades, because future free slots have no
  historical value.

**Is past appointment history retained forever?** It is retained for the
statutory record-keeping period rather than literally forever. Rows older than
that are moved to an archive table by a scheduled job, so the hot
`appointments` table stays fast while nothing is silently lost.

**Is a prescription tied to an appointment?** Usually yes, but not strictly —
repeat prescriptions and refills can be issued without a fresh visit. That
optional, variable-shaped relationship is exactly why prescriptions live in
MongoDB with a nullable `appointmentId` rather than as a NOT NULL FK in MySQL.

---

## MongoDB Collection Design

MySQL holds what must be validated and joined. MongoDB holds what is optional,
free-form, or likely to change shape: prescriptions, feedback and message logs.

### Collection: prescriptions

```json
{
  "_id": "ObjectId('64abc123456')",
  "appointmentId": 51,
  "patientId": 12,
  "patientName": "John Smith",
  "doctorId": 7,
  "issuedAt": "2026-12-08T10:30:00Z",
  "medications": [
    {
      "name": "Paracetamol",
      "dosage": "500mg",
      "frequency": "1 tablet every 6 hours",
      "durationDays": 5
    },
    {
      "name": "Amoxicillin",
      "dosage": "250mg",
      "frequency": "1 capsule twice daily after food",
      "durationDays": 7
    }
  ],
  "doctorNotes": "Patient reports mild fever since Friday. Review if symptoms persist beyond 5 days.",
  "refillCount": 2,
  "pharmacy": {
    "name": "Apollo Pharmacy",
    "location": "Sector 17, Chandigarh"
  },
  "attachments": [
    { "fileName": "lab-report.pdf", "url": "s3://clinic-docs/51/lab-report.pdf", "sizeKb": 320 }
  ],
  "tags": ["antibiotic", "follow-up"],
  "metadata": { "createdBy": "doctor", "schemaVersion": 2 }
}
```

> Why this shape
> - `medications` is an **array of embedded documents** — a prescription with
>   one drug and one with five are the same document shape, which is painful to
>   model in SQL and natural here.
> - `pharmacy` is an **embedded document**, not a reference, because it is a
>   point-in-time snapshot of where this prescription was filled. If the
>   pharmacy later moves, the historical prescription should still read as it
>   did on the day it was issued.
> - `attachments` holds metadata and a storage pointer, never the file bytes.

### Collection: feedback

```json
{
  "_id": "ObjectId('64def987654')",
  "appointmentId": 51,
  "patientId": 12,
  "rating": 5,
  "comment": "Dr. Mehta explained everything clearly and the wait was short.",
  "submittedAt": "2026-12-08T18:05:00Z",
  "tags": ["punctual", "clear-communication"],
  "isAnonymous": false
}
```

> Feedback is entirely optional and its questions change as the clinic revises
> its survey. A schemaless collection absorbs that without a migration.

### Collection: message_logs

```json
{
  "_id": "ObjectId('64ghi112233')",
  "conversationId": "pat-12-doc-7",
  "senderType": "PATIENT",
  "senderId": 12,
  "recipientId": 7,
  "body": "Can I take the tablets before food?",
  "sentAt": "2026-12-08T19:12:00Z",
  "readAt": null,
  "attachments": [],
  "metadata": { "channel": "web", "ipCountry": "IN" }
}
```

> A chat message is append-only, high-volume, and never joined against the
> transactional tables — a good fit for MongoDB, and a poor one for a table
> that the booking flow also has to query.

### Design decisions

**Should documents embed the full patient object or just an ID?**
Neither extreme. Each document stores the **ID as the source of truth**
(`patientId`, `doctorId`, `appointmentId`) plus a **small denormalised
snapshot** of the one or two fields the UI needs to render a list, such as
`patientName`. That avoids a lookup on every read, and keeps the authoritative
record in MySQL. Embedding the whole patient would duplicate contact details
across thousands of documents and leave them stale the moment a phone number
changes.

**Will this design survive schema evolution?**
Yes, and deliberately so. Every document carries
`metadata.schemaVersion`, so the application can read old and new shapes
side by side and migrate lazily instead of taking a maintenance window. New
optional fields can simply be added; existing documents without them stay
valid.

**Indexes planned:** `prescriptions` on `appointmentId` and `patientId`,
`feedback` on `appointmentId`, `message_logs` on
`{ conversationId: 1, sentAt: -1 }` for paging a conversation newest-first.
