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
- **If Elasticsearch can't be reached,** or answers 429 or 5xx, the worker leaves the
  rows as they are and tries again every 5 seconds. If it rejects one post, that row
  waits longer after each try, up to 5 minutes, and the others go on.
- **If Elasticsearch is down,** search says so. Everything else keeps working.
- **The app searches through an alias,** a name that points to the current index. The
  worker creates the index and alias, with our settings, if they are missing.
- **`rebuild-search` fills a new index from Postgres,** then moves the alias to it.
  Workers hold a shared Postgres advisory lock while they handle rows. The rebuild
  holds the same lock alone until it has switched, so a post saved meanwhile waits
  in the outbox and can't be lost.
- **Existing posts** get an outbox row from the migration.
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
- Comments aren't searched yet.
