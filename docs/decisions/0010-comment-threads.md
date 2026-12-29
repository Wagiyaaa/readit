# 0010: Load an outline of the thread, then the text we show

Status: accepted, 2026-12-29. Builds on [0009](0009-voting.md).

## Context
A thread can have thousands of comments, but a page can show only a few hundred.
Which ones to show depends on the chosen order and on who replied to whom.

Measured on the laptop, for a thread of 10,000 comments among 1 million:

| Way to load it | Database time | Text read |
|---|---|---|
| Everything | 7.7 ms | 3.2 MB |
| An outline, then the text of 200 comments | 5.5 + 5.0 ms | 0.3 MB |
| The database picks the top replies at each level | 3.4 ms | 0.1 MB |

A whole thread of 200 comments took 0.5 ms.

## Decision
- **Two steps.** First load each comment's id, parent and vote totals. A plain Clojure
  function picks up to 200 to show. Then load the text of only those.
- **How it picks:** again and again, take the best comment that is top-level or
  whose parent is already picked. So among the
  replies to one comment, those shown are always the first ones in the order.
- **At most 10 levels per answer.** When loading the replies below a comment, its
  direct replies are level 1 again, so every depth can be reached.
- **Best is the default order.** It uses the low end of the likely share of upvotes
  (the Wilson score with z = 1.2816), so 5 up and 0 down (0.753) beats 60 up and
  40 down (0.536). With no upvotes it is exactly 0.
- **Every order is complete,** so no two comments share a place:
  - Best: that value, then the higher score, then the lower id
  - Top: the higher score, then the lower id
  - New: the higher id
- **Upvotes and downvotes are stored separately** on each comment. The score is the
  difference.
- **Deleting erases the text for good** and hides the author. "[deleted]" stays in
  its place, with the replies below it.
- **The number of comments is stored on the post,** and changes in the same
  transaction. Deleted comments still count, because they still show.

## Modules
- `comments` owns the comments table, and asks `content` to change a post's count.
- `voting` keeps comment votes in a second table, and asks `comments` to change the
  totals.
- `threads` puts comments, names and votes together, as `feed` does for posts. It
  uses `comments`, `voting`, `identity` and `content`.

Every writer saves its own row first and changes the total second. Recounting uses
three separate transactions: post votes, comment votes, then comment counts. Each
first locks the table it counts. This keeps them from waiting for each other forever.

## Rejected
- **Loading everything:** simple, but far too heavy for the largest threads.
- **Letting the database pick:** fastest, but the query is hard to read, and it can't
  say how many replies are hidden without counting them too.
- **Storing each comment's path** (such as `5/17/42`), as our plan first said: it
  helps to load a branch in the order written, but not in order of votes.

## Cost
- Every view reads the whole outline, so a thread of 100,000 comments would be slow.
- With New, one new comment with hundreds of replies can fill the first answer.
- With Best, a comment nobody voted on ranks below one with 1 up and 100 down. Reddit
  gives every comment its author's upvote; we don't.
- "More replies" skips as many replies as the server has already sent. If votes change the order in
  between, one can be missed until the page is reloaded.
