# Checklist: voting

Design: [0009](../decisions/0009-voting.md). Rules:
[definition of done](../definition-of-done.md).

Tests 1 to 12 are in `test/readit/voting_test.clj`, and 13 to 25 in
`web/tests/voting.spec.ts`. Each was seen failing when the code it protects was
deliberately broken.

## API
`PUT /api/posts/:id/vote` with `{"direction": "up" | "down" | "none"}` answers 200
with the post's new `score` and `my-vote`. Every post in the API gains `my-vote`:
`"up"`, `"down"` or `"none"`.

| # | What must be true | Test |
|---|---|---|
| 1 | On a post at 0: up gives 1, then down gives -1, then none gives 0 | changing-a-vote |
| 2 | Sending the same vote twice leaves the score unchanged | changing-a-vote |
| 3 | 20 identical upvotes sent at once by one person change the score by exactly 1 | identical-votes-at-once |
| 4 | 20 people upvoting at once change the score by exactly 20 | many-people-at-once |
| 5 | After several people vote and change their votes at once, the score equals the sum of the votes table | changing-votes-at-once |
| 6 | If changing the score fails, the vote isn't saved either | vote-and-score-are-saved-together |
| 7 | Not logged in gives 401, an unknown post 404, any other direction 422, and none of them save anything. Input is checked before the login | refused-votes |
| 8 | A post and the feed show the reader's own vote, and `none` when logged out | seeing-your-own-vote |
| 9 | One page of the feed looks up the reader's votes in one query | longer-feeds-need-no-more-queries |
| 10 | If the votes can't be loaded, the feed still shows the posts, with `none` | feed-without-votes |
| 11 | A post at 10 ranks level with a one-day-older post at 100 after real votes, not edited scores | ten-times-the-votes-make-up-for-a-day |
| 12 | A command recalculates every score from the votes, and fixes one that was wrong | recounting |

## Page

| # | What must be true | Test |
|---|---|---|
| 13 | Clicking up changes the score and arrow before the server answers, and both are still there after a reload | a vote shows at once, and is still there after a reload |
| 14 | Clicking the same arrow again takes the vote back | choosing the same arrow again takes the vote back |
| 15 | If saving fails, the arrow and score go back and a message appears | a vote that can't be saved goes back, and says so |
| 16 | Quick clicks of up, then down, while the first is still being sent, end as down on the page and on the server | quick clicks end on the last choice |
| 17 | Clicking an arrow when logged out leads to the login page, then back | voting when logged out leads to login, then back |
| 18 | The arrows work with a keyboard, and a screen reader hears their name and whether they are pressed | the arrows work with a keyboard |
| 19 | A vote cast on the post's own page also shows in the feed after going Back | a vote on the post's page shows in the feed after going back |
| 20 | After logging out, going Back doesn't show the previous person's votes | going back after logging out doesn't show the old votes |
| 21 | A vote made in the feed is still there after opening the post and going Back, twice | a vote in the feed survives opening the post and going back |
| 22 | Logging out while on the feed clears the votes on screen | logging out on the feed clears the votes on screen |
| 23 | A feed that arrives after logging out isn't remembered | a feed that arrives after logging out isn't remembered |
| 24 | A late answer to one person's vote doesn't change the next person's | one person's late answer doesn't touch the next person's vote |
| 25 | A post that arrives after logging out doesn't bring back the previous person's vote | a post that arrives after logging out doesn't bring back its vote |

Items 21 to 24 were added after an independent review found them broken. It also
found that nothing tested item 25.
