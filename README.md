# TripDesk

Companion code for *Event-Driven Microservices with Spring Boot 4: Saga, CQRS
and Event Sourcing*.

## You need

- JDK 21 or newer
- Docker (the tests start PostgreSQL and Kafka with Testcontainers)

## Run the tests

    ./mvnw install

One module (and what it needs):

    ./mvnw -pl ch10-orchestrator -am install

## Run an application

    docker compose up -d
    ./mvnw install -DskipTests
    ./mvnw -pl ch04-outbox spring-boot:run

    curl -i -X POST localhost:8080/bookings \
      -H 'Content-Type: application/json' \
      -d '{"traveller":"Mia","amountCents":42000}'

The Temporal demo books one good trip and one declined card:

    ./mvnw -pl ch11-temporal spring-boot:run -Dspring-boot.run.profiles=demo

Change Data Capture has its own stack: `ch05-cdc/run.sh`.

## Chapters and modules

| Chapter | Module |
|---|---|
| 1 The dual write | ch01-dual-write |
| 2 Contracts | ch02-contracts |
| 3 The system | tripdesk-common, tripdesk-messaging, tripdesk-test |
| 4 Outbox | ch04-outbox, tripdesk-messaging |
| 5 Change data capture | ch05-cdc |
| 6 Idempotent consumers | ch06-idempotency |
| 7 Spring Modulith | ch07-modulith |
| 8 Saga design | no code |
| 9 Choreography | ch09-choreography |
| 10 Orchestration | ch10-orchestrator |
| 11 Temporal | ch11-temporal |
| 12 Stuck sagas | ch10-orchestrator |
| 13 CQRS | ch13-cqrs |
| 14 Projections | ch14-projections |
| 15 Eventual consistency | ch14-projections |
| 16 Aggregates | ch16-aggregate |
| 17 Event store | ch17-eventstore |
| 18 Snapshots, versions, privacy | ch18-evolution |
| 19 Axon Framework 5 | ch19-axon |
| 20 Testing | ch20-testing |
| 21 Observability | ch21-observability |
| 22 Security | ch22-security |
| 23 Choosing and migrating | no code |

The code is for learning. Add authentication, TLS and secret management before
you run anything like it in production.

MIT licensed.
