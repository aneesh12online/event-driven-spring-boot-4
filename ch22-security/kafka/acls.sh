#!/usr/bin/env bash
# Least privilege for two services. Needs a broker with authorization enabled:
#   authorizer.class.name=org.apache.kafka.metadata.authorizer.StandardAuthorizer
set -euo pipefail
ACLS="kafka-acls.sh --bootstrap-server ${BOOTSTRAP:-localhost:9092}"

$ACLS --add --allow-principal User:booking --operation Write --topic booking-events
$ACLS --add --allow-principal User:hotel --operation Read --topic booking-events
$ACLS --add --allow-principal User:hotel --operation Read --group hotel
$ACLS --add --allow-principal User:hotel --operation Write --topic hotel-events
