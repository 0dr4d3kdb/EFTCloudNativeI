# Creates EFT business topics (RF=2, 2 brokers). Run from a host with docker or inside kafka container.
param(
  [string]$Bootstrap = "localhost:9092",
  [string]$Container = "kafka1"
)

$topics = @(
  @{name="ventas.creadas"; partitions=3; rf=2},
  @{name="ventas.asignadas"; partitions=3; rf=2},
  @{name="ventas.finalizadas"; partitions=3; rf=2},
  @{name="ventas.canceladas"; partitions=3; rf=2},
  @{name="ventas.dlq"; partitions=3; rf=2}
)

foreach ($t in $topics) {
  Write-Host "Creating topic $($t.name)"
  docker exec $Container kafka-topics --bootstrap-server kafka1:29092 --create --if-not-exists --topic $t.name --partitions $t.partitions --replication-factor $t.rf
}

docker exec $Container kafka-topics --bootstrap-server kafka1:29092 --list
docker exec $Container kafka-topics --bootstrap-server kafka1:29092 --describe
