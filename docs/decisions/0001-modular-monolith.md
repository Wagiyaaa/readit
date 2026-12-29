# 0001: One application, split into modules

Status: accepted, 2026-12-28

## Context
Readit has distinct areas: identity, communities, content, voting, search and
notifications. It is built by a very small team and runs on one laptop.

## Decision
Build and deploy one application. Each area is a module with a public namespace,
and other modules may call only that. CI will fail if a module reaches into
another's internals.

Inside a module, rules such as ranking and permissions are pure functions on
plain data. Database, HTTP, email and storage code stays at the edges.

## Rejected: microservices
They would allow separate deploys and scaling, but turn function calls into
network calls and single transactions into distributed ones. Nothing here needs
that yet.

## Cost
- All modules deploy, scale and fail together.
- The boundaries hold only while the CI check exists, so we have to write it.
