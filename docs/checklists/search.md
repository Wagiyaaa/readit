# Checklist: search

Design: [0011](../decisions/0011-search.md). Rules:
[definition of done](../definition-of-done.md).

The builder fills in the test names. Each test must be seen failing when the code it
protects is deliberately broken.

## API
`GET /api/search?q=sourdough&page=2` answers `{"posts": [...], "next-page": 3}`, with
the same posts as the feed, 25 per page. `next-page` is null on the last page, and
`page` goes from 1 to 4. If Elasticsearch can't answer within 2 seconds, the answer
is 503 with the code `search-unavailable`. A page past the end gives no posts and
`null`. Posts that are no longer in Postgres are dropped before splitting into pages.

## Setup
- The address comes from `ELASTICSEARCH_URL`, and the index name from `SEARCH_INDEX`.
- Each copy of the repo has two indexes, one for backend tests and one for browser
  tests, named like its databases. Tests delete only their own.
- Never stop the shared Elasticsearch. Tests for "it is down" use an address where
  nothing listens, and a small server that accepts the connection but never answers.
- Waiting times can be set, so tests don't wait for minutes.
- CI needs Elasticsearch in the jobs that run tests, with the settings from
  `compose.yaml`. `bin/check` and the README must say it is needed.
- The deployed app needs the address in `deploy/server/readit.env`, and must start
  when Elasticsearch is down.
- The browser test server also adds outbox rows for the posts it creates.

| # | What must be true | Test |
|---|---|---|
| 1 | A new post can be found by a word in its title and by a word in its text, within 5 seconds | |
| 2 | "sourdoh" finds "sourdough" | |
| 3 | When searching for two words, a post with only one of them isn't found, but one with the first in its title and the second in its text is | |
| 4 | The same word counts for more in a title than in the text | |
| 5 | The order follows the rule in 0011 for scores above, at and below zero | |
| 6 | A vote changes the order of the next search, without writing to Elasticsearch | |
| 7 | An empty or blank `q`, one over 200 characters, or a page outside 1 to 4 gives 422 | |
| 8 | Special characters such as `"`, `*`, `(` and `\` are treated as text and never cause a 500 | |
| 9 | 101 matching posts give 4 pages of 25, with no repeats, then `null` | |
| 10 | If saving the post fails, there is no outbox row. If adding the outbox row fails, there is no post | |
| 11 | With Elasticsearch down, whether it refuses connections or never answers, posting, voting and the feed work, the app starts, and search gives 503 within 3 seconds | |
| 12 | A post written while Elasticsearch was down is found within 10 seconds of its return, without anyone doing anything | |
| 13 | Two workers running at once handle every row, and neither handles a row the other is holding | |
| 14 | A worker that stops after writing to Elasticsearch, but before deleting the row, leaves one search result, not two | |
| 15 | One row that always fails doesn't stop the others, and is tried less and less often | |
| 16 | `rebuild-search` gives the right index from an empty one, search works while it runs, and a post saved after the rebuild has read the posts, but before the switch, is found afterwards. The test holds the rebuild at that point, with a worker running | |
| 17 | Stopping the app stops the worker within 5 seconds, even if Elasticsearch isn't answering, without losing a row | |
| 18 | Posts that existed before this feature are found after the migration | |
| 19 | The worker creates a missing index with our settings, also when Elasticsearch was down as the app started | |
| 20 | `outbox` and `search` are in the module check | |
| 21 | The number of queries doesn't grow with the number of results | |
| 22 | Tests use the two indexes named in Setup, and start them from nothing | |

## Page

| # | What must be true | Test |
|---|---|---|
| 23 | Searching from the box at the top, on any page, shows the results at an address that can be reloaded and shared | |
| 24 | Back returns to the earlier search, and the box shows its words | |
| 25 | No results, and search being unavailable, each give a clear message | |
| 26 | If a slow answer to an earlier search arrives late, it doesn't replace the newer results | |
| 27 | Votes work in the results as in the feed, and are gone after logging out | |
| 28 | The box works with a keyboard and has a name for screen readers | |
| 29 | The top bar with the search box fits on a phone without sideways scrolling | |
| 30 | Words from a post or the address holding HTML show as text | |

## Working side by side
Comments and search both change `main.clj`, `handlers.clj`, the API files, `test_db.clj`
and `modules_test.clj`. Comments merges first. Search then takes in those changes and
generates `docs/openapi.json` and `api-types.d.ts` again.
