# Checklist: test data

Rules: [definition of done](../definition-of-done.md). The builder fills in the test
names.

Level: full for items 1 to 7, because the command writes to a database that holds real
accounts. Light for the rest.

## The command
`clojure -M:run add-test-data` fills the site with made-up people, posts, votes and
comments. `clojure -M:run add-test-data 10` makes ten times as much. Without a number:

- about 500 people, of whom about 50 write. A post can only have as many votes as there
  are people.
- about 300 posts over the last 30 days, in every community that exists
- votes in uneven amounts: most posts get a few, some get hundreds, a few are below zero
- about 3,000 comments with nested replies, and votes on them
- one thread of about 600 comments, more than 20 levels deep
- edge cases: a title of 300 characters, a very long word, a long text, a post without
  text, deleted comments, other alphabets, emoji, and text that looks like HTML

The text reads like something people would write about that community, not random
letters. No real people, brands or copied text.

## Rules for the code
- A new module, `test-data`, asks each module to add rows through its public namespace.
  It never names their tables in SQL.
- What to add is worked out by plain functions from a fixed random seed. Only the edges
  touch the database.
- Rows are added in batches, so ten times as much doesn't need ten times the memory.

| # | What must be true | Test |
|---|---|---|
| 1 | Existing accounts, posts, comments and votes are exactly as they were afterwards | |
| 2 | Running it a second time adds nothing, and says so | |
| 3 | If it fails halfway, nothing is added, and it can be run again | |
| 4 | A real account that already has one of the made-up names keeps its name, password and posts, and isn't given made-up posts | |
| 5 | Logging in as a made-up person gives 401, never 500 | |
| 6 | Afterwards `recount-scores` corrects 0 post scores, 0 comment votes and 0 comment counts | |
| 7 | Nobody has two votes on one post or comment, nothing is dated in the future, and no reply is older than its parent or its post | |
| 8 | Two empty databases get the same people, titles, comments and votes | |
| 9 | The amounts, the long thread and each edge case in the list above are there | |
| 10 | Every community has posts, and Hot, New, Best and Top give different orders | |
| 11 | Every new post is found by search once the worker is done | |
| 12 | In a browser with this data: scrolling the feed to its end shows every post once, the long thread can be opened to its last reply, a misspelled search finds a post, and nothing scrolls sideways on a phone | |
| 13 | It takes under 30 seconds, and 10 times as much works | |

Item 12 runs in `bin/check` and CI with its own database, so every later change is tried
on a full site. The other browser tests keep their small, known set of posts.
