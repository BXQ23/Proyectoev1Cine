#!/bin/bash
# Crea los 2 tópicos de Cine Nocturno: 3 particiones y 3 réplicas cada uno.
set -e
BOOT="kafka1:9092,kafka2:9092,kafka3:9092"

# 1) Eventos de reservas: historial de lo que pasó (crear/cancelar). Retención 7 días.
kafka-topics --bootstrap-server $BOOT --create --if-not-exists \
  --topic cine.reservas.eventos --partitions 3 --replication-factor 3 \
  --config cleanup.policy=delete \
  --config retention.ms=604800000 \
  --config min.insync.replicas=2

# 2) Ocupación de funciones: último estado por función (clave = funcionId). Compactado.
kafka-topics --bootstrap-server $BOOT --create --if-not-exists \
  --topic cine.funciones.ocupacion --partitions 3 --replication-factor 3 \
  --config cleanup.policy=compact \
  --config min.insync.replicas=2 \
  --config segment.ms=3600000

echo "=== Tópicos creados ==="
kafka-topics --bootstrap-server $BOOT --describe
