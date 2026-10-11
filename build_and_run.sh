#!/bin/bash

# Script para construir y ejecutar el sistema de microservicios

echo "=== Iniciando construcción del sistema ==="

# Verificar si Docker está instalado
if ! command -v docker &> /dev/null; then
    echo "Error: Docker no está instalado"
    exit 1
fi

# Verificar si Docker Compose está instalado
if ! command -v "docker compose" &> /dev/null; then
    echo "Error: Docker Compose no está instalado"
    exit 1
fi

# Verificar si Maven está instalado
if ! command -v mvn &> /dev/null; then
    echo "Advertencia: Maven no está instalado. Se intentará usar Docker para compilar."
    
    # Intentar construir usando imagen de Maven
    echo "Construyendo con imagen Maven Docker..."
    docker run --rm -v "$PWD":/usr/src/mymaven -w /usr/src/mymaven maven:3.8.6-jdk-17 mvn clean package -DskipTests
    
    if [ $? -ne 0 ]; then
        echo "Error al compilar con Maven Docker"
        exit 1
    fi
    
else
    echo "Compilando con Maven local..."
    mvn clean package -DskipTests
    
    if [ $? -ne 0 ]; then
        echo "Error al compilar con Maven local"
        exit 1
    fi
fi

echo "Construyendo imágenes Docker..."
docker compose build

if [ $? -ne 0 ]; then
    echo "Error al construir imágenes Docker"
    exit 1
fi

echo "Iniciando contenedores..."
docker compose up -d

if [ $? -ne 0 ]; then
    echo "Error al iniciar contenedores"
    exit 1
fi

echo "=== Sistema iniciado correctamente ==="
echo "Verificando estado de los contenedores:"
docker compose ps

echo ""
echo "Accesos:"
echo "- Eureka Server: http://localhost:8761"
echo "- Tickets Service: http://localhost:8081"
echo "- Decisiones Service: http://localhost:8082"