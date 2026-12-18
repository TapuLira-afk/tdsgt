#!/bin/bash
# Healthcheck de decision_db: inicia el replica set (si hace falta) y espera a PRIMARY.
PW=$(cat /run/secrets/db_decision_password)

mongosh --quiet -u tapulira -p "$PW" --authenticationDatabase admin --eval '
try { rs.status().ok } catch (e) {
  rs.initiate({ _id: "rs0", members: [{ _id: 0, host: "decision_db:27017" }] });
}' >/dev/null 2>&1 || true

mongosh --quiet -u tapulira -p "$PW" --authenticationDatabase admin --eval '
if (!db.hello().isWritablePrimary) { quit(1); }'
