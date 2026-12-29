# 0007: Page through the feed with a bookmark

Status: accepted, 2026-12-29

## Context
While someone reads page 1, new posts arrive and votes move others. Page 2 should
still make sense, and load quickly however far they scroll.

## Decision
Each page comes with a `next-cursor`: a bookmark holding the rank and id of its
last post. The next page is the 25 posts that come after that point. The id
settles ties between posts with the same rank.

- Clients treat the cursor as opaque: they send it back and never read it.
- The server checks it, and answers 422 if it isn't valid.
- The page skips any post it is already showing.

## Rejected
- **Page numbers:** simple, and allow jumping to any page. But when 5 new posts
  reached the top in our trial, page 2 repeated 5 posts. The cost also grows with
  depth: 50,000 posts in, 2.9 ms against 0.2 ms for a bookmark.
- **A saved snapshot of the order:** no repeats or gaps, but we would store and
  clean up a list per reader, and the order would go stale.

## Cost
- A post whose rank changes between pages can be missed or repeated. We accept
  this: a missed post has usually moved to the top, so a refresh shows it.
- Readers can't jump to a page number.

This only affects orders that can change, such as `hot`. Lists ordered by creation
time, such as `new`, don't lose posts this way. Any list where a missed item
matters, such as the moderator queue, should use a fixed order.
