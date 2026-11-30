#!/usr/bin/env bash
set -euo pipefail
echo 'malformed-key:{"type":"BookingCreated", this is not json' | docker compose exec -T kafka \
  /opt/kafka/bin/kafka-console-producer.sh --bootstrap-server localhost:9092 --topic booking-events \
  --property parse.key=true --property key.separator=:
echo "Sent. Now read the DLT:"
docker compose exec -T kafka /opt/kafka/bin/kafka-console-consumer.sh --bootstrap-server localhost:9092 \
  --topic booking-events.DLT --from-beginning --timeout-ms 10000 --property print.key=true || true
