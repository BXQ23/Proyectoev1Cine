#!/bin/bash
# Levanta toda la plataforma en la EC2 (RabbitMQ, Kafka, core, backend y los dos administradores).
# Uso:  export DB_HOST=<endpoint-de-la-rds> && ./infra/aws/start.sh
# La clave de la RDS se pide por pantalla y no se guarda en ningún archivo.
set -u
REPO="${REPO_DIR:-$HOME/Proyectoev1Cine}"
: "${DB_HOST:?Define DB_HOST con el endpoint de la RDS (export DB_HOST=...)}"

read -r -s -p "Clave RDS: " DB_PASSWORD; echo
export DB_HOST DB_PASSWORD
export DB_NAME="${DB_NAME:-cinedb}" DB_USERNAME="${DB_USERNAME:-admin}"
export FIREBASE_CREDENTIALS_PATH="${FIREBASE_CREDENTIALS_PATH:-$HOME/firebase.json}"
export APP_AUTH_MODE=firebase
export APP_CORS_ALLOWED_ORIGINS="${APP_CORS_ALLOWED_ORIGINS:-https://cinenocturno.duckdns.org}"

cd "$REPO" || exit 1
docker compose up -d
docker compose -f docker-compose.kafka.yml up -d

pkill -f cine-core; pkill -f cine-backend; pkill -f cine-rabbit-admin; pkill -f cine-kafka-admin; sleep 2

nohup java -Xmx384m -jar cine-core/target/cine-core-0.0.1-SNAPSHOT.jar --spring.profiles.active=aws > ~/core.log 2>&1 &
sleep 30
nohup java -Xmx384m -jar cine-backend/target/cine-backend-0.0.1-SNAPSHOT.jar > ~/backend.log 2>&1 &
# Administradores: escuchan solo en la EC2 (8082 y 8083 no se abren en el Security Group).
nohup java -Xmx256m -jar cine-rabbit-admin/target/cine-rabbit-admin-0.0.1-SNAPSHOT.jar > ~/rabbit-admin.log 2>&1 &
nohup java -Xmx256m -jar cine-kafka-admin/target/cine-kafka-admin-0.0.1-SNAPSHOT.jar > ~/kafka-admin.log 2>&1 &
sleep 40

curl -s -o /dev/null -w "publica: %{http_code}\n" localhost:8080/api/public/funciones
curl -s -o /dev/null -w "reservas sin token: %{http_code}\n" localhost:8080/api/reservas
curl -s -o /dev/null -w "rabbit-admin sin clave: %{http_code}\n" localhost:8082/admin/topology
curl -s -o /dev/null -w "kafka-admin sin clave: %{http_code}\n" localhost:8083/admin/topics
