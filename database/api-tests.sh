#!/usr/bin/env bash
# api-tests.sh - end-to-end check of every REST endpoint added in the
# "Creating REST Endpoints" lab of the Clinic Management System capstone.
#
# Usage:
#   source ~/.db-env.sh
#   bash database/api-tests.sh [base-url]
#
# base-url defaults to http://localhost:8080. Pass the Cloud IDE application
# URL (Launch Application, port 8080) to test the deployed lab instance.
#
# Logins are read from the seeded cms database at run time, so no credentials
# are stored in this file.

set -u

B="${1:-http://localhost:8080}"
JSON='Content-Type: application/json'

Q() {
  mysql -h"$MYSQL_HOST" -P"$MYSQL_PORT" -u"$MYSQL_USER" -p"$MYSQL_PASSWORD" \
        -N -B -D cms -e "$1" 2>/dev/null
}
TOKEN_OF() { sed -n 's/.*"token":"\([^"]*\)".*/\1/p'; }
CODE()     { curl -s -o /dev/null -w '%{http_code}' "$@"; }
COUNT()    { grep -o "$1" | wc -l; }

ADMIN_USER=$(Q "select username from admin limit 1")
ADMIN_PASS=$(Q "select password from admin limit 1")
DOCTOR_ID=$(Q "select doctor_id from appointment limit 1")
PATIENT_ID=$(Q "select patient_id from appointment limit 1")
DOCTOR_EMAIL=$(Q "select email from doctor where id=$DOCTOR_ID")
DOCTOR_PASS=$(Q "select password from doctor where id=$DOCTOR_ID")
PATIENT_EMAIL=$(Q "select email from patient where id=$PATIENT_ID")
PATIENT_PASS=$(Q "select password from patient where id=$PATIENT_ID")
DAY=$(Q "select date(appointment_time) from appointment where doctor_id=$DOCTOR_ID limit 1")
APPT_ID=$(Q "select id from appointment where doctor_id=$DOCTOR_ID limit 1")
NEW_EMAIL="lab$(date +%s)@example.com"
NEW_PATIENT="{\"name\":\"Lab Tester\",\"email\":\"$NEW_EMAIL\",\"password\":\"secret123\",\"phone\":\"9876501234\",\"address\":\"1 Test Road\"}"

ADMIN_TOKEN=$(curl -s -X POST "$B/admin" -H "$JSON" \
  -d "{\"username\":\"$ADMIN_USER\",\"password\":\"$ADMIN_PASS\"}" | TOKEN_OF)
DOCTOR_TOKEN=$(curl -s -X POST "$B/doctor/login" -H "$JSON" \
  -d "{\"email\":\"$DOCTOR_EMAIL\",\"password\":\"$DOCTOR_PASS\"}" | TOKEN_OF)
PATIENT_TOKEN=$(curl -s -X POST "$B/patient/login" -H "$JSON" \
  -d "{\"email\":\"$PATIENT_EMAIL\",\"password\":\"$PATIENT_PASS\"}" | TOKEN_OF)

echo "01 admin login            token length ${#ADMIN_TOKEN}"
echo "02 doctor login           token length ${#DOCTOR_TOKEN}"
echo "03 patient login          token length ${#PATIENT_TOKEN}"
echo "04 list doctors           $(curl -s "$B/doctor" | COUNT '"specialty"') doctors"
echo "05 filter by AM           $(curl -s "$B/doctor/filter/null/AM/null" | COUNT '"specialty"') doctors"
echo "06 filter by specialty    $(curl -s "$B/doctor/filter/null/null/Cardiologist" | COUNT '"specialty"') doctors"
echo "07 doctor availability    $(curl -s "$B/doctor/availability/doctor/$DOCTOR_ID/$DAY/$DOCTOR_TOKEN" | head -c 80)"
echo "08 doctor day view        $(curl -s "$B/appointments/$DAY/null/$DOCTOR_TOKEN" | head -c 80)"
echo "09 patient details        http $(CODE "$B/patient/$PATIENT_TOKEN")"
echo "10 patient appointments   $(curl -s "$B/patient/$PATIENT_ID/patient/$PATIENT_TOKEN" | COUNT '"appointmentTime"') appointments"
echo "11 filter past            http $(CODE "$B/patient/filter/past/null/$PATIENT_TOKEN")"
echo "12 patient signup         http $(CODE -X POST "$B/patient" -H "$JSON" -d "$NEW_PATIENT")  (expect 201)"
echo "13 duplicate signup       http $(CODE -X POST "$B/patient" -H "$JSON" -d "$NEW_PATIENT")  (expect 409)"
echo "14 save prescription      http $(CODE -X POST "$B/prescription/$DOCTOR_TOKEN" -H "$JSON" \
        -d "{\"patientName\":\"Lab Tester\",\"appointmentId\":$APPT_ID,\"medication\":\"Paracetamol\",\"dosage\":\"500mg\",\"doctorNotes\":\"Twice daily\"}")  (expect 201)"
echo "15 read prescription      $(curl -s "$B/prescription/$APPT_ID/$DOCTOR_TOKEN" | head -c 80)"
echo "16 rejected token         http $(CODE "$B/patient/not-a-real-token")  (expect 401)"
echo "17 admin dashboard        http $(CODE "$B/adminDashboard/$ADMIN_TOKEN")"
echo "18 doctor dashboard       http $(CODE "$B/doctorDashboard/$DOCTOR_TOKEN")"

# The lab's closing check, filtering doctors by availability and specialty:
echo "19 lab filter check       $(curl -s -X GET "$B/doctor/filter/null/AM/Cardiologist" | head -c 80)"
