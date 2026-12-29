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
  three times as much, and small spelling mistakes are allowed.
- **Then we adjust the order using current votes from Postgres:** the text score is
  raised by 20% for every ten-fold increase in points, and lowered in the same way
  below zero. So 10 points give 20% more, and 1,000 points give 60% more.
- **Saving a post also adds an outbox row,** in the same transaction. A worker in the
  app takes rows, reads the post from Postgres, and writes it to Elasticsearch.
  Doing this twice is harmless. A failed row is tried again later, with longer and
  longer waits, up to 5 minutes. A finished row is deleted.
- **If Elasticsearch is down,** search says so. Everything else keeps working.
- **`rebuild-search` fills a new index from Postgres,** then switches to it.
- We call Elasticsearch with Java's own HTTP client, so there is no new library.

## Rejected
- **Text match only:** a post nobody liked can come first.
- **Votes in the search index:** covers every match, but makes voting more expensive.
- **Postgres search only:** nothing to keep in step, but no help with misspellings.

## Cost
- A popular post that is the 101st best text match isn't shown at all.
- New posts take a few seconds to appear in search.
- If votes change between two pages of results, a post can repeat or be missed.
- Comments aren't searched yet.
