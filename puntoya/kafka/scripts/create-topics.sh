#!/usr/bin/env bash
set -euo pipefail
BOOTSTRAP=${1:-kafka1:29092}
KAFKA_CONTAINER=${KAFKA_CONTAINER:-kafka1}

for spec in "ventas.creadas:3:2" "ventas.asignadas:3:2" "ventas.finalizadas:3:2" "ventas.canceladas:3:2" "ventas.dlq:3:2"; do
  IFS=":" read -r name parts rf <<< "$spec"
  echo "Creating $name"
  docker exec "$KAFKA_CONTAINER" kafka-topics --bootstrap-server "$BOOTSTRAP" --create --if-not-exists --topic "$name" --partitions "$parts" --replication-factor "$rf"
done

docker exec "$KAFKA_CONTAINER" kafka-topics --bootstrap-server "$BOOTSTRAP" --list
docker exec "$KAFKA_CONTAINER" kafka-topics --bootstrap-server "$BOOTSTRAP" --describe
