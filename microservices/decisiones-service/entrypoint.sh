#!/bin/sh
set -e

if [ -f /run/secrets/db_decision_password ]; then
    MONGO_PASSWORD=$(cat /run/secrets/db_decision_password)
    export SPRING_DATA_MONGODB_URI="mongodb://tapulira:${MONGO_PASSWORD}@decision_db:27017/decision_db?authSource=admin"
fi

exec java -jar /app/app.jar