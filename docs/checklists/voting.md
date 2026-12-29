# Checklist: voting

Design: [0009](../decisions/0009-voting.md). Rules:
[definition of done](../definition-of-done.md).

## API
`PUT /api/posts/:id/vote` with `{"direction": "up" | "down" | "none"}` answers 200
with the post's new `score` and `my-vote`. Every post in the API gains `my-vote`:
`"up"`, `"down"` or `"none"`.

| # | What must be true | Test |
|---|---|---|
| 1 | On a post at 0: up gives 1, then down gives -1, then none gives 0 | |
| 2 | Sending the same vote twice leaves the score unchanged | |
| 3 | 20 identical upvotes sent at once by one person change the score by exactly 1 | |
| 4 | 20 people upvoting at once change the score by exactly 20 | |
| 5 | After several people vote and change their votes at once, the score equals the sum of the votes table | |
| 6 | If changing the score fails, the vote isn't saved either | |
| 7 | Not logged in gives 401, an unknown post 404, any other direction 422, and none of them save anything | |
| 8 | A post and the feed show the reader's own vote, and `none` when logged out | |
| 9 | One page of the feed looks up the reader's votes in one query | |
| 10 | If the votes can't be loaded, the feed still shows the posts, with `none` | |
| 11 | A post at 10 ranks level with a one-day-older post at 100 after real votes, not edited scores | |
| 12 | A command recalculates every score from the votes, and fixes one that was wrong | |

## Page

| # | What must be true | Test |
|---|---|---|
| 13 | Clicking up changes the score and arrow before the server answers, and both are still there after a reload | |
| 14 | Clicking the same arrow again takes the vote back | |
| 15 | If saving fails, the arrow and score go back and a message appears | |
| 16 | Quick clicks of up, then down, while the first is still being sent, end as down on the page and on the server | |
| 17 | Clicking an arrow when logged out leads to the login page, then back | |
| 18 | The arrows work with a keyboard, and a screen reader hears their name and whether they are pressed | |
| 19 | A vote cast on the post's own page also shows in the feed after going Back | |
