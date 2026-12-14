# Demo for EFT evidence: stop broker, show ISR/behavior, restart broker.
param([string]$Container="kafka1")

Write-Host "== Topics/ISR before failure =="
docker exec $Container kafka-topics --bootstrap-server kafka1:29092 --describe

Write-Host "== Stopping kafka2 =="
docker stop kafka2
Start-Sleep -Seconds 5

Write-Host "== Topics/ISR during failure =="
docker exec $Container kafka-topics --bootstrap-server kafka1:29092 --describe

Write-Host "== Starting kafka2 =="
docker start kafka2
Start-Sleep -Seconds 10

Write-Host "== Topics/ISR after recovery =="
docker exec $Container kafka-topics --bootstrap-server kafka1:29092 --describe
