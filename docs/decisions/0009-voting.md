# 0009: A vote says what it is, not what to add

Status: accepted, 2026-12-29. Builds on [0006](0006-feed-order.md) and
[0008](0008-modules-ask-each-other.md).

## Context
The same vote can reach us twice: someone double-clicks, or the connection drops
after we saved it and the page sends it again. Repeats must be harmless.

## Decision
The page sends the vote it wants to end up with: "my vote on post 5 is `up`", or
`down`, or `none`. Sending it twice changes nothing.

- There is one row per person and post, enforced by the database.
- One database step saves the vote and returns the previous one. The score changes
  by the difference, in the same transaction.
- Voting owns the votes and asks content to change the post's score.
- The page changes the arrow and score immediately. If saving fails, it goes back
  to the last saved state and says so.
- The page sends one vote at a time per post. If someone clicks again while it is
  waiting, it sends only the latest choice afterwards.

## Rejected
- **"Add one":** 20 copies of the same vote raised the score by 20 in our trial.
- **Numbering every request:** works for any action, but we would store every
  number, and still need a rule for one vote per person. Better for payments.
- **Looking up the old vote, then saving the new one:** 20 simultaneous copies
  also raised the score by 20, because each looked before any had saved.

## Cost
- If one person votes from two devices at once, the last vote to arrive wins.
- Votes on the same post wait for each other briefly.
- For a moment, the page can show a vote that then fails.
