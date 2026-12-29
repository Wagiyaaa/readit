# 0006: Keep the feed in order as votes arrive

Status: accepted, 2026-12-29

## Context
The feed shows the 25 hottest posts out of all of them. The order depends on
votes, and people read the feed far more often than they vote.

## Decision
Do the work when someone votes, so that reading is cheap.

- A vote and the post's new `score` are saved in one transaction.
- Postgres calculates `hot_rank` from the score and creation time, as a generated
  column. The two can't disagree.
- An index on `hot_rank` keeps posts in order.

A post needs 10 times the points for each day of age: 10 points today ranks equal
to 100 points yesterday.

```
hot_rank = sign(score) * log10(max(|score|, 1)) + creation time in days
```

The rank uses the creation time, not the current age, so it changes only when
someone votes.

## Rejected
- **Count votes on every read:** simplest and always correct, but took about
  350 ms with 100,000 posts and 1 million votes. The index took under 0.1 ms.
- **Update ranks later, through a queue:** voting stays fast even on a viral post,
  but scores lag, and there are workers to run and monitor.

## What Reddit did
Reddit's 2017 code queued votes, and workers updated a ready-made list per
subreddit. In 2012 those workers queued up for the same popular lists, and scores
lagged by hours. Adding workers made it worse; splitting the queue helped. We don't
have the traffic that needs this design.

Their formula has the same shape, but asks for 10 times the points every 12.5
hours. We chose 24 because a small site has fewer new posts.

Sources: [voting.py](https://github.com/reddit-archive/reddit/blob/master/r2/r2/lib/voting.py),
[_sorts.pyx](https://github.com/reddit-archive/reddit/blob/master/r2/r2/lib/db/_sorts.pyx),
[talk](https://www.infoq.com/presentations/reddit-architecture-evolution)

## Cost
- Votes on the same post wait for each other. In a trial with crash protection
  off, one post took about 4,200 votes a second, against 20,700 across many posts.
- `score` could drift from the votes if there is a bug. The votes table is the
  source of truth, so we need a command that recalculates scores from it.
- Changing the formula means rewriting every row.

## When to reconsider
If votes on a single post start waiting noticeably, move to the queue. The API
would not change.
