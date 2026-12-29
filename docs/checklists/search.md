# Checklist: search

Design: [0011](../decisions/0011-search.md). Rules:
[definition of done](../definition-of-done.md).

Tests 1 to 24 are in `test/readit/search_test.clj`, and 25 to 32 in
`web/tests/search.spec.ts`. Each was seen failing when the code it protects was
deliberately broken, except these, which still need that check:
- 27: search being unavailable
- 28
- 29: returning to the results after login, and both tests about logging out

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
| 1 | A new post can be found by a word in its title and by a word in its text, within 5 seconds | finding-a-new-post |
| 2 | "sourdoh" finds "sourdough" | misspelled-words |
| 3 | When searching for two words, a post with only one of them isn't found, but one with the first in its title and the second in its text is | every-word-must-match |
| 4 | The same word counts for more in a title than in the text | titles-count-three-times |
| 5 | The order follows the rule in 0011 for scores above, at and below zero | score-adjustment, order-by-text-and-votes |
| 6 | A vote changes the order of the next search, without writing to Elasticsearch | voting-changes-the-order |
| 7 | An empty or blank `q`, one over 200 characters, or a page outside 1 to 4 gives 422 | refused-searches |
| 8 | Special characters such as `"`, `*`, `(` and `\` are treated as text and never cause a 500 | special-characters-are-text, long-searches |
| 9 | 101 matching posts give 4 pages of 25, with no repeats, then `null` | result-pages |
| 10 | If saving the post fails, there is no outbox row. If adding the outbox row fails, there is no post | post-and-outbox-row-are-saved-together |
| 11 | With Elasticsearch down, whether it refuses connections or never answers, posting, voting and the feed work, the app starts, and search gives 503 within 3 seconds | everything-else-works-without-elasticsearch |
| 12 | A post written while Elasticsearch was down is found within 10 seconds of its return, without anyone doing anything | when-elasticsearch-comes-back |
| 13 | Two workers running at once handle every row, and neither handles a row the other is holding | two-workers, workers-skip-rows-that-are-taken |
| 14 | A worker that stops after writing to Elasticsearch, but before deleting the row, leaves one search result, not two | a-crash-before-deleting-the-row |
| 15 | One post that always gets 400 doesn't stop the others, and is tried less and less often. One that always gets 500 doesn't stop the others either | posts-that-are-always-refused, waiting-longer-after-each-try, a-post-that-always-fails |
| 16 | `rebuild-search` gives the right index from an empty one, search works while it runs, and a post saved after the rebuild has read the posts, but before the switch, is found afterwards. The test holds the rebuild at that point, with a worker running. After a rebuild that crashed, search still works, and the next one removes what it left without touching another copy's index | the-rebuild-command, a-post-saved-during-a-rebuild, a-rebuild-that-crashed, a-rebuild-waits-before-deleting, a-rebuild-that-lost-its-lock |
| 17 | The app stops within 4 seconds, even if Elasticsearch isn't answering or a rebuild is running, without losing a row | stopping-while-elasticsearch-is-silent, stopping-during-a-rebuild, stopping-between-batches |
| 18 | Posts without an outbox row are found after the app starts with no index | posts-from-before-search |
| 19 | With no index and one post that always gets 400 or 500, the others are still found | building-the-index-despite-a-bad-post |
| 20 | After 5 rebuilds that failed halfway, at most one unfinished index is left | rebuilds-that-fail-halfway |
| 21 | The index is created with our settings, also when Elasticsearch was down as the app started, and two workers starting at once leave exactly one index | the-index-has-our-settings, writing-never-creates-an-index, two-workers-starting-at-once, a-worker-looks-again-before-building |
| 22 | `outbox` and `search` are in the module check | every-module-is-checked (`modules_test.clj`) |
| 23 | The number of queries doesn't grow with the number of results | queries-for-many-results |
| 24 | Tests use the two aliases named in Setup, and start them from nothing | each-copy-has-its-own-search |

## Page

| # | What must be true | Test |
|---|---|---|
| 25 | Searching from the box at the top, on any page, shows the results at an address that can be reloaded and shared | searching from any page gives an address that can be shared; results come in pages, which Back returns to |
| 26 | Back returns to the earlier search, and the box shows its words | Back returns to the earlier search and its words; Back returns to the same place in the results |
| 27 | No results, and search being unavailable, each give a clear message | finding nothing says so; search being unavailable says so, and can be tried again |
| 28 | If a slow answer to an earlier search arrives late, it doesn't replace the newer results | a late answer to an earlier search isn't shown |
| 29 | Votes work in the results as in the feed, and are gone after logging out | a vote in the results survives opening the post and going back; voting in the results when logged out leads to login, then back; going back to the results after logging out doesn't show the old votes; results that arrive after logging out aren't remembered |
| 30 | The box works with a keyboard and has a name for screen readers | the box works with a keyboard and has a name |
| 31 | The top bar with the search box fits on a phone without sideways scrolling | the top bar fits on a phone |
| 32 | Words from a post or the address holding HTML show as text | HTML in posts and in the address shows as text |

## Working side by side
Comments and search both change `main.clj`, `handlers.clj`, the API files, `test_db.clj`
and `modules_test.clj`. Comments merges first. Search then takes in those changes and
generates `docs/openapi.json` and `api-types.d.ts` again.
