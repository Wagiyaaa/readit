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
| `GET /api/posts/:id/comments?sort=best&parent=5&skip=3` | `{"comments": [...], "hidden": 12}`. All three options may be left out. `sort` is `best`, `top` or `new`. With `parent`, only replies below that comment. `skip` leaves out that many of the first direct replies (or top-level comments), with everything below them. `hidden` counts what is left after these, and isn't below a comment in the answer. |
| `POST /api/posts/:id/comments` with `{"body": "...", "parent-id": 5}` | 201 and the `Comment`. `parent-id` may be left out. |
| `DELETE /api/comments/:id` | 204, also when it was already deleted |
| `PUT /api/comments/:id/vote` with `{"direction": "up"}` | 200 with `score` and `my-vote`, as for posts |

Comments come in the order they are shown: each one directly before its replies.
Every post in the API gains `comment-count`.

| # | What must be true | Test |
|---|---|---|
| 1 | A comment and a reply can be written and read back, in the right place | |
| 2 | Text must be 1 to 10,000 characters and not blank. A parent that is on another post, deleted or unknown gives 422. Nothing is saved | |
| 3 | An unknown post gives 404, and so does an unknown `parent` in the GET, or one on another post | |
| 4 | Writing, deleting and voting give 401 when logged out | |
| 5 | Deleting someone else's comment gives 403 with the code `not-allowed`, and changes nothing | |
| 6 | A deleted comment's text is gone from the database. It shows as deleted, with no author, and its replies stay | |
| 7 | Voting on a deleted or unknown comment gives 404 | |
| 8 | Best, Top and New each give the order in 0010, including both ties | |
| 9 | For any thread, picking shows at most 200, never a reply without its parent, never deeper than 10 levels, and always the first replies of each comment (property-based test) | |
| 10 | For any thread, the shown and hidden counts add up to the whole thread (property-based test) | |
| 11 | Starting from the first answer and following every `hidden` and `hidden-replies` reaches every comment exactly once | |
| 12 | 20 identical votes at once count once, 20 people voting at once count 20 times, and a changed vote moves between the two totals | |
| 13 | If changing the totals fails, the vote isn't saved either | |
| 14 | 20 comments written at once raise the post's `comment-count` by exactly 20, and a comment that fails to save doesn't change it | |
| 15 | The number of queries doesn't grow with the thread, and text is loaded only for the comments in the answer | |
| 16 | If names or votes can't be loaded, the comments still show | |
| 17 | `recount-scores` also corrects comment votes and comment counts | |

## Page

| # | What must be true | Test |
|---|---|---|
| 18 | A new comment and a new reply appear in place without a reload, and are still there after one | |
| 19 | If saving fails, a message appears and the text is still in the box | |
| 20 | Clicking Reply or the comment box when logged out leads to login, then back to the post | |
| 21 | A thread can be collapsed and opened again, with a mouse and a keyboard, and a screen reader hears which | |
| 22 | "More replies" adds the hidden replies in the right place, without repeats | |
| 23 | Changing the order reorders the comments, and the choice survives a reload and Back | |
| 24 | Deleting asks first, then shows "[deleted]" and keeps the replies. Only your own comments offer it | |
| 25 | Comment votes follow the same rules as post votes: shown at once, taken back on failure, last click wins, and gone after logging out | |
| 26 | A comment holding HTML shows it as text | |
| 27 | Ten levels of replies fit on a phone without sideways scrolling | |
| 28 | The feed shows each post's number of comments, linking to the post | |
