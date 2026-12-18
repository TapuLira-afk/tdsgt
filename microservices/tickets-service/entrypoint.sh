#!/bin/sh
set -e

# Lee la contraseña del secreto y la exporta como variable que Spring Boot entiende
if [ -f /run/secrets/db_tickets_password ]; then
    export SPRING_DATASOURCE_PASSWORD=$(cat /run/secrets/db_tickets_password)
fi

exec java -jar /app/app.jar