# 0011: Search by text, then adjust by votes

Status: accepted, 2026-12-29. Uses the outbox from [0002](0002-postgres-and-outbox.md).

## Context
People misspell words, and expect good posts before bad ones. On 100,000 made-up
posts, Elasticsearch found "sourdough" when we typed "sourdoh"; Postgres search
found nothing. With correct spelling neither was always faster (5 to 70 ms).

Votes change far more often than text, so keeping them in the search index would
make every vote update the index.

## Decision
- **Elasticsearch finds the 100 best text matches** in titles and text. Titles count
  three times as much, and small spelling mistakes are allowed. Every word must
  match, but one can be in the title and another in the text.
- **Then we adjust the order using current votes from Postgres:** 10 points
  raise the text score by 20%, and 1,000 points by 60%. The rule is
  `text score × (1 + 0.2 × sign(points) × log10(max(|points|, 1)))`. Ties go to the
  newer post.
- **Saving a post also adds an outbox row,** in the same transaction. A worker in the
  app takes rows, reads the post from Postgres, and writes it to Elasticsearch.
  Doing this twice is harmless. A finished row is deleted.
  Rows are taken in the order they are due.
- **When a write fails:** 400 and 413 mean Elasticsearch rejected that post. Its row
  waits longer after each try, up to 5 minutes. Anything else, including a timeout,
  is a fault in Elasticsearch. The worker stops the batch and waits 5 seconds, and
  the row it tried is due again then. Either way, one bad row can't hold up the others. With a
  bulk request, this applies to each post's own answer.
- **If Elasticsearch is down,** search says so. Everything else keeps working.
- **The app searches and writes through an alias,** a name that points to the current
  index. Writes use `require_alias=true`, so Elasticsearch never creates an index by
  itself. While the alias is missing, search answers as if Elasticsearch were down.
- **`rebuild-search` fills a new index from Postgres,** then moves the alias to it.
  - It first deletes this alias's indexes that the alias doesn't point to, such as
    those of a rebuild that crashed. After the switch it deletes the previous one.
    It deletes by exact name, and only names that are wholly the alias, `-` and a time
    in milliseconds, so other copies are safe. Each database has its own alias.
  - If single posts fail, it adds an outbox row for each before moving the alias, and
    carries on. If a whole request fails, it gives up.
- **If the alias is missing, the worker runs the same rebuild.** This also covers posts
  written before search existed, and an Elasticsearch that lost its data.
  It looks for the alias on every round, even with no rows waiting. Only a 404 means
  missing. If a rebuild fails, it waits longer before each new try, from 5 seconds up
  to 1 minute. It works in small batches and checks between them whether to stop.
- **A Postgres advisory lock keeps the two apart,** so a post saved during a rebuild
  waits in the outbox and can't be lost:
  - For each batch, a worker tries for the shared lock
    (`pg_try_advisory_xact_lock_shared`). If refused, it waits outside the database
    and tries again a few seconds later.
  - `rebuild-search` waits for the lock alone (`pg_advisory_xact_lock`) before it
    deletes any index or reads any post. It reads the posts and moves the alias while that transaction is
    open. It runs a query on that connection right before moving the alias, and gives
    up if that fails.
  - A worker that finds the alias missing ends its batch first, which lets go of the
    shared lock. It then only tries for the lock alone. Once it has
    it, it checks again that the alias is still missing.
- We call Elasticsearch with Java's own HTTP client, so there is no new library.

## Modules
- `outbox` owns its table and names no other module.
- `content` uses `outbox` when it saves a post.
- `search` uses `outbox`, `content` and `feed`. `feed` gains a public function that
  prepares a list of posts to show.

## Rejected
- **Text match only:** a post nobody liked can come first.
- **Votes in the search index:** covers every match, but makes voting more expensive.
- **Postgres search only:** nothing to keep in step, but no help with misspellings.

## Cost
- A popular post that is the 101st best text match isn't shown at all.
- New posts take a few seconds to appear in search, or until a rebuild finishes.
- If votes change between two pages of results, a post can repeat or be missed.
- If Elasticsearch loses its data, search is unavailable until the rebuild finishes.
- After running an older release without search, run `rebuild-search`, because posts
  saved by that release have no outbox row.
- Comments aren't searched yet.
