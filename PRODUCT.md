# Product

<!-- impeccable:product-schema 1 -->

## Platform

web

## Users
The owner, who is learning Clojure and system design by building this, and people who
look at the project. They already know how Reddit works.

## Product Purpose
Readit is a learning copy of Reddit: communities, posts, votes, nested comments and
search. The page succeeds when someone who uses Reddit feels at home at once.

## Capabilities and Constraints
- Works now: sign up, log in, create a post, vote, comment, reply, delete a comment,
  Hot and New feeds, search.
- Not built yet: community pages, joining, member counts, images, user pages, messages,
  notifications. Show nothing for these: no empty links, no fake numbers.
- React, TypeScript, Sass and Bootstrap. A new dependency needs a reason.

## Brand Commitments
- **The look is fixed: match Reddit's current website.** Don't offer other directions,
  roll styles or add a "twist". Where a general design rule disagrees with Reddit, Reddit
  wins, except on accessibility.
- The name, logo, icons and pictures are our own. Never use Reddit's logo, mascot or
  artwork.
- Text on screen is short and plain.

## Evidence on Hand
`clojure -M:run add-test-data` fills a site with 300 posts and 2,900 comments, including
very long titles, long words, emoji and scores below zero. There are no pictures.

## Product Principles
1. Familiar before clever.
2. Posts come first. Everything else stays quiet.
3. Every control does what it says, or isn't there.

## Accessibility & Inclusion
Text contrast of at least 4.5 to 1, visible keyboard focus, names on every icon button,
and no sideways scrolling at 320 px wide.
