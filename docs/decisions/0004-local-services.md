# 0004: Local stand-ins for cloud services

Status: accepted, 2026-12-28

## Context
The target stack uses Azure Blob Storage and SendGrid. The project must cost
nothing, and anyone should be able to run it from a fresh clone.

## Decision
Run the services in Docker Compose with pinned versions:

| Need | Local service |
| --- | --- |
| Database | Postgres |
| Search | Elasticsearch, one node |
| File storage | Azurite, in place of Azure Blob Storage |
| Email | Mailpit, in place of SendGrid |

The app reaches storage and email through small adapters, so using the real
services should need mainly configuration and, for email, another adapter.

Memory limits total about 2.4 GB, because the development WSL2 machine has 5.8 GB.
Ports listen only on the local machine. That is why Elasticsearch can run without
a password here.

## Rejected
- **Free cloud tiers:** closer to production, but they need accounts and secrets,
  and can expire or start charging.
- **Installing the services directly:** lighter, but versions would differ between
  machines and CI.

## Cost
- An emulator isn't the real service. Azure permissions, limits and email delivery
  stay untested until we try the real ones.
- One Elasticsearch node shows nothing about replication or failover.
