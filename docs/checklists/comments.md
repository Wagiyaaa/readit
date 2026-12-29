# Checklist: comments

Design: [0010](../decisions/0010-comment-threads.md). Rules:
[definition of done](../definition-of-done.md).

The builder fills in the test names. Each test must be seen failing when the code it
protects is deliberately broken.

## API
A `Comment` has `id`, `parent-id` (null at the top level), `author` and `body` (both
null when deleted; `author` also when the name can't be loaded), `deleted`, `score`,
`my-vote`, `created-at` and `hidden-replies`. That last one counts every reply below
it that isn't in this answer and isn't below another comment in it.

| Request | Answer |
|---|---|
| `GET /api/posts/:id/comments?sort=best&parent=5&skip=3` | `{"comments": [...], "hidden": 12}`. All three options may be left out. `sort` is `best`, `top` or `new`. With `parent`, only replies below that comment, which may be a deleted one. `skip` leaves out that many of the first direct replies (or top-level comments), with everything below them. `hidden` counts what is left after these, and isn't below a comment in the answer. |
| `POST /api/posts/:id/comments` with `{"body": "...", "parent-id": 5}` | 201 and the `Comment`. `parent-id` may be left out. |
| `DELETE /api/comments/:id` | 204, also when you already deleted it. 404 if there is no such comment |
| `PUT /api/comments/:id/vote` with `{"direction": "up"}` | 200 with `score` and `my-vote`, as for posts |

An unknown `sort` or a negative `skip` gives 422. Comments come in the order they are
shown: each one directly before its replies.
Every post in the API gains `comment-count`.

| # | What must be true | Test |
|---|---|---|
| 1 | A comment and a reply can be written and read back, in the right place | |
| 2 | Text must be 1 to 10,000 characters and not blank. A parent that is on another post, deleted or unknown gives 422. Nothing is saved | |
| 3 | An unknown post gives 404, and so does an unknown `parent` in the GET, or one on another post | |
| 4 | Writing, deleting and voting give 401 when logged out | |
| 5 | Deleting someone else's comment gives 403 with the code `not-allowed`, and changes nothing, also when they already deleted it | |
| 6 | A deleted comment's text is gone from the database. It shows as deleted, with no author, and its replies stay | |
| 7 | Voting on a deleted or unknown comment gives 404 | |
| 8 | Best, Top and New each give the order in 0010, including ties, 0 votes against 17 down, and 1 up against 60 up and 40 down | |
| 9 | For any thread, picking shows at most 200, never a reply without its parent, never more than 10 levels in one answer, and always the first replies of each comment after those skipped (property-based test) | |
| 10 | For any thread, the shown and hidden counts add up to everything asked for, also with `parent` and `skip` (property-based test) | |
| 11 | Starting from the first answer and following every `hidden` and `hidden-replies` reaches every comment exactly once, also in threads 25 levels deep and with ties | |
| 12 | 20 identical votes at once count once, 20 people voting at once count 20 times, and a changed vote moves between the two totals | |
| 13 | If changing the totals fails, the vote isn't saved either | |
| 14 | 20 comments written at once raise the post's `comment-count` by exactly 20, and a comment that fails to save doesn't change it | |
| 15 | The number of queries doesn't grow with the thread, and text is loaded only for the comments in the answer | |
| 16 | If names or votes can't be loaded, the comments still show | |
| 17 | `recount-scores` also corrects comment votes and comment counts, and gives the right totals without errors while people vote and comment | |
| 18 | `comments` and `threads` are in the module check | |

## Page

| # | What must be true | Test |
|---|---|---|
| 19 | A new comment and a new reply appear in place without a reload. After one they are still there or, in a thread too large for one answer, can be reached with "More replies" | |
| 20 | If saving fails, a message appears and the text is still in the box | |
| 21 | Clicking Reply or the comment box when logged out leads to login, then back to the post | |
| 22 | A thread can be collapsed and opened again, with a mouse and a keyboard, and a screen reader hears which | |
| 23 | "More replies" adds the hidden replies in the right place, without repeats or gaps, also after writing a comment there. See "More replies" below | |
| 24 | Changing the order reorders the comments, and the choice survives a reload and Back | |
| 25 | Deleting asks first, then shows "[deleted]" and keeps the replies. Only your own comments offer it | |
| 26 | Comment votes follow the same rules as post votes: shown at once, taken back on failure, last click wins, and gone after logging out. Voting on a comment doesn't change a post with the same id | |
| 27 | A comment holding HTML shows it as text | |
| 28 | Any depth of replies fits on a phone without sideways scrolling. Replies below level 10 aren't indented further | |
| 29 | The feed shows each post's number of comments, linking to the post | |

## More replies
- Each comment has its own `skip`, and so does the top level. It is how far the page
  has got in the server's list of direct replies.
- It starts at the number of direct replies in the answer that first showed the
  comment. It moves only when the page asks for that comment's replies, by the number
  of direct replies in the answer.
- The page ignores comments it already has, but still counts them in `skip`. Comments
  written here don't count until the server sends them.
- If an answer holds nothing new but `hidden` isn't 0, the page asks again by itself.

An example the test must cover: with New, the newest comment has 250 replies and 50
older comments are hidden. The reader writes a top-level comment, then opens the rest.
All 50 must appear.

## Working side by side
Comments and search both change `main.clj`, `handlers.clj`, the API files, `test_db.clj`
and `modules_test.clj`. Comments merges first. Search then takes in those changes and
generates `docs/openapi.json` and `api-types.d.ts` again.
