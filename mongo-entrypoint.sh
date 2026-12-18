#!/bin/bash
set -e

# Asegura los permisos del keyFile
if [ -f "/run/secrets/mongo_keyfile" ]; then
    cp /run/secrets/mongo_keyfile /etc/mongo-keyfile
    chmod 400 /etc/mongo-keyfile
    chown 999:999 /etc/mongo-keyfile
fi

# Ejecuta el entrypoint original de MongoDB
exec /usr/local/bin/docker-entrypoint.sh "$@"