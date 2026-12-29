# Checklist: the other screens look like Reddit

Rules: [definition of done](../definition-of-done.md). Level: light.

This covers a post with its comments, search, login, sign-up, creating a post, and the page
for a wrong address. It builds on the approved home feed: same colours, sizes and parts.

| # | What must be true | Checked by |
|---|---|---|
| 1 | At 1437 and 1876 px wide, the post and comments are within 2 px of the measurements in `DESIGN.md`, and the colours are exactly those | other-looks: the sizes and dark colours of a thread are Reddit's. How close it looks, looked at: crops of the comment box, a thread and the fold button beside Reddit's at 2.6x |
| 2 | Lines join each comment to its replies and curve into them. The fold button sits on the line, and a comment without replies has neither | other-looks: lines join a comment to its replies, with the fold button on them |
| 3 | Folding hides the replies and keeps the comment's own line, with how many are hidden. "More replies" sits on the line | other-looks: folding keeps the comment's line, with how many replies are hidden; more replies sits on the line, and folding counts them. comments: a thread can be collapsed and opened again; collapsing a thread keeps the reply being written |
| 4 | The comment box is one rounded line until you use it. Then it opens with Cancel and Comment. Cancel asks before throwing away what you wrote. Reply works the same way | other-looks: the comment box opens when used, and Cancel asks before losing text |
| 5 | Comments can be sorted by Best, Top and New, and everything comments could do before still works: write, reply, delete, vote, load more | comments: all of it. other-looks: a link to the comments shows them, 390 px and 1437 px wide |
| 6 | At the deepest level of the long thread, comments can still be read on a phone 320 px wide, and nothing scrolls sideways | full-site: the long thread can be opened to its last reply. comments: a thread 25 levels deep fits on a phone. other-looks: no screen scrolls sideways at any width |
| 7 | Search results look like Reddit's list of posts, with the words you searched for still in the box | search: searching from any page gives an address that can be shared (the words stay in the box). Looked at: results beside our own feed. There was no picture of Reddit's |
| 8 | Login and sign-up look like Reddit's form, and every error is shown beside its field in plain words | other-looks: each problem with an account is beside its field, in plain words. app_test: signing-up. Looked at: both forms. There was no picture of Reddit's |
| 9 | Creating a post looks like Reddit's page, with a count of the title's length, and Post can't be pressed twice | other-looks: creating a post counts the title, and sends it once; a post with a blank title says so beside the title. Looked at: the page. There was no picture of Reddit's |
| 10 | Everything works by keyboard with a visible focus, has a name, and has a contrast of 4.5 to 1. Loading, empty and error states are styled | other-looks: a thread and its forms work with the keyboard; the other screens are easy to read in dark mode, and in light mode; while comments load, their places are grey. comments: if the comments can't be loaded, you can try again. Styling looked at: loading, empty and error |

## Fixes from the review of the home feed

| # | What must be true | Checked by |
|---|---|---|
| 11 | A link to the comments jumps to them, also after slow loading. It leaves someone who has scrolled where they are, and so do Back and Forward | other-looks: a link to the comments shows them, 390 px and 1437 px wide |
| 12 | Only the latest message about Share shows, for 4 seconds after the last press. If copying fails, it shows the address until you close it | home-look: the message about Share stays for its full time after each press; if Share can't copy, it shows the address |
| 13 | The page shows before we know who is reading, and the columns stay still | home-look: the feed shows, and stays still, before we know who is reading |
| 14 | The phone menu closes when you move out of it with Tab | home-look: moving out of the phone menu with Tab closes it |

The tests are in `web/tests/<name>.spec.ts`, except `app_test`, which is a backend test. At
the light level they weren't seen failing on purpose.
