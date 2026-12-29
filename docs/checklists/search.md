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
- The address comes from `ELASTICSEARCH_URL`, and the alias from
  `SEARCH_INDEX`. The real indexes add `-` and the time in milliseconds to it.
- Each copy of the repo has two aliases, one for backend tests and one for browser
  tests, named like its databases. Tests delete only their own.
- The browser test server deletes its indexes before the app starts. Backend tests
  empty the index whenever they empty the tables, because ids start from 1 again.
- Browser tests wait until search first answers, because `/health` answers earlier.
- Never stop the shared Elasticsearch. Tests for "it is down" use an address where
  nothing listens, and a small server that accepts the connection but never answers.
- Waiting times can be set, so tests don't wait for minutes.
- CI needs Elasticsearch in the jobs that run tests, with the settings from
  `compose.yaml`. `bin/check` and the README must say it is needed.
- The deployed app needs the address in `deploy/server/readit.env`, and must start
  when Elasticsearch is down.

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
| 15 | One post that always gets 400 doesn't stop the others, and is tried less and less often. One that always gets 500 doesn't stop the others either | |
| 16 | `rebuild-search` gives the right index from an empty one, search works while it runs, and a post saved after the rebuild has read the posts, but before the switch, is found afterwards. The test holds the rebuild at that point, with a worker running. After a rebuild that crashed, search still works, and the next one removes what it left without touching another copy's index | |
| 17 | The app stops within 4 seconds, even if Elasticsearch isn't answering or a rebuild is running, without losing a row | |
| 18 | Posts without an outbox row are found after the app starts with no index | |
| 19 | With no index and one post that always gets 400 or 500, the others are still found | |
| 20 | After 5 rebuilds that failed halfway, at most one unfinished index is left | |
| 21 | The index is created with our settings, also when Elasticsearch was down as the app started, and two workers starting at once leave exactly one index | |
| 22 | `outbox` and `search` are in the module check | |
| 23 | The number of queries doesn't grow with the number of results | |
| 24 | Tests use the two aliases named in Setup, and start them from nothing | |

## Page

| # | What must be true | Test |
|---|---|---|
| 25 | Searching from the box at the top, on any page, shows the results at an address that can be reloaded and shared | |
| 26 | Back returns to the earlier search, and the box shows its words | |
| 27 | No results, and search being unavailable, each give a clear message | |
| 28 | If a slow answer to an earlier search arrives late, it doesn't replace the newer results | |
| 29 | Votes work in the results as in the feed, and are gone after logging out | |
| 30 | The box works with a keyboard and has a name for screen readers | |
| 31 | The top bar with the search box fits on a phone without sideways scrolling | |
| 32 | Words from a post or the address holding HTML show as text | |

## Working side by side
Comments and search both change `main.clj`, `handlers.clj`, the API files, `test_db.clj`
and `modules_test.clj`. Comments merges first. Search then takes in those changes and
generates `docs/openapi.json` and `api-types.d.ts` again.
