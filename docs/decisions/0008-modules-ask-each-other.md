# 0008: Modules ask each other for data

Status: accepted, 2026-12-29. Builds on [0001](0001-modular-monolith.md).

## Context
One row of the feed shows a title, an author and a community. Those belong to
three modules: content, identity and communities.

## Decision
A module reads and writes only its own tables. For anything else it calls the
other module's public functions.

- The feed gets 25 posts from content, then the authors' names from identity and
  the communities' names from communities.
- These functions take a whole list of ids. Asking for one name at a time would
  add up to 50 queries to every page (the "N+1" problem).
- If names can't be loaded, the feed still shows the posts. The missing names are
  `null` in the API, and the error is logged.
- A change that spans modules shares one transaction. Voting will ask content to
  change a post's score in the same transaction that saves the vote.

Foreign keys between modules' tables are allowed: they keep the data correct.

## Rejected
- **One query joining every table:** less code, and faster in our trial (0.24 ms
  against 0.45 ms), but a change to one module's tables could break another
  without warning.
- **Copying names onto each post:** one simple query, but renaming a community
  would mean updating all of its posts.

## Cost
- More code, and two more queries for each page of the feed.
- A test stops modules from loading each other's private code, but it can't see
  a query that names another module's table. Reviews have to catch that.
- All modules share one database, so showing posts without names helps when one
  module has a bug, not when Postgres is down.

If a page proves too slow, we can allow a joined query there and record why.
