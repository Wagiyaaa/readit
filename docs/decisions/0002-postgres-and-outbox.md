# 0002: Postgres is the source of truth, with an outbox

Status: accepted, 2026-12-28

## Context
Creating a post must also update Elasticsearch, and a reply must send an email.
If the app writes to Postgres and then calls another service, a crash in between
loses the second step.

## Decision
Lasting data lives in Postgres. The transaction that saves a change also inserts a
row in an outbox table. Workers claim rows with `FOR UPDATE SKIP LOCKED`, do the
work, and retry failures.

A worker can crash after doing the work but before recording it, so a row may be
handled twice. Workers must therefore be idempotent: repeating one is harmless.

## Rejected
- **Writing to both systems in the request:** simpler, but they drift apart after
  a failure, and an Elasticsearch outage would break posting.
- **Kafka or Redis as a queue:** another service to run, and it doesn't remove the
  need for an outbox. We will reconsider if measurements show Postgres can't cope.

## Cost
- Search results and emails lag slightly behind the write.
- Email can't be made perfectly idempotent: a badly timed crash can send one twice.
- The outbox table needs cleaning up and monitoring.
