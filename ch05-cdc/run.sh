#!/usr/bin/env bash
# Starts the stack, writes one outbox row and reads it back from Kafka.
set -euo pipefail
cd "$(dirname "$0")"
VERSION=3.6.0.Final
if [ ! -d plugins/debezium-connector-postgres ]; then
  mkdir -p plugins
  curl -fsSL "https://repo.maven.apache.org/maven2/io/debezium/debezium-connector-postgres/$VERSION/debezium-connector-postgres-$VERSION-plugin.tar.gz" \
    | tar -xz -C plugins
fi
docker compose up -d
until docker compose logs connect | grep -q "Starting streaming"; do sleep 2; done

docker compose exec -T postgres psql -U postgres -d tripdesk -c \
  "insert into outbox (id, topic, msg_key, payload) values
   (gen_random_uuid(), 'booking-events', 'b-1', '{\"hello\":\"cdc\"}')"

docker compose exec -T kafka /opt/kafka/bin/kafka-console-consumer.sh \
  --bootstrap-server kafka:9092 --topic booking-events --from-beginning \
  --max-messages 1 --timeout-ms 60000 --formatter-property print.key=true
