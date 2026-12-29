# 0003: Visible SQL, no ORM

Status: accepted, 2026-12-28

## Context
Feeds, comment trees and vote counts depend on specific queries and indexes. We
also want Clojure code to work with plain maps.

## Decision
Use next.jdbc to run queries and HoneySQL to build them from Clojure data. Use
Migratus for schema changes written in SQL. Constraints, such as one vote per user
and target, live in the database.

## Rejected: an object-relational mapper
It would save some repetitive code, but it hides the queries we need to tune, and
maps rows to objects, which Clojure code doesn't need.

## Cost
- We write routine inserts, updates and joins ourselves.
- Mistakes in a query show up when it runs, so queries need tests against a real
  Postgres.
