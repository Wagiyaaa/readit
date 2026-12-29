# 0005: Session cookies for logins

Status: accepted, 2026-12-29

## Context
The React app needs to stay logged in between requests. The app and the API are
served from the same site.

## Decision
Logging in creates a session row in Postgres and sets a cookie holding a random
session id. The cookie is:

- `HttpOnly`, so page scripts can't read it;
- `SameSite=Lax`, so other sites can't use it to send a `POST` or `DELETE`;
- `Secure` whenever the site runs over HTTPS.

The database stores a hash of the session id, so a leaked table can't be used to
log in. `GET` requests must never change data, because `Lax` allows them.

## Rejected: signed tokens (JWT) kept in JavaScript
They avoid a database lookup, but a malicious script could steal one, and it
would keep working after logout until it expired.

## Cost
- Every logged-in request reads the session from Postgres.
- Old sessions need cleaning up.
- A mobile app or another site would need a different way to log in.
