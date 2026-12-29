# Checklist: the home feed looks like Reddit

Rules: [definition of done](../definition-of-done.md). Level: light.

`PRODUCT.md` is the brief and `DESIGN.md` has the measurements. This covers the header, the
left and right columns and the home feed. The other screens get the new colours and
header, and must keep working. Their own redesign comes after the owner approves this.

| # | What must be true | Checked by |
|---|---|---|
| 1 | At 1876 px wide, the header, columns, feed, posts and pills are within 2 px of `DESIGN.md`, and the colours are exactly those | |
| 2 | Logged out: the sign-up panel on the left. Logged in: the menu, which folds and stays folded after a reload | |
| 3 | A post shows community, time, title, up to 3 lines of text, votes, comments and Share. The author is on the post's own page | |
| 4 | Your own vote is clear from colour and from the button's state, and voting works as before | |
| 5 | Share copies the post's address and says so, or says that it couldn't | |
| 6 | The very long title, the long word, emoji, HTML-like text, scores below zero and over 1,000 all fit | |
| 7 | Loading, an empty feed, the end of the feed and an error are all styled, and the page doesn't jump while loading | |
| 8 | Everything works by keyboard with a visible focus, has a name, and has a contrast of 4.5 to 1. Movement stops for people who ask for less | |
| 9 | Nothing scrolls sideways from 320 to 1876 px. On a phone the menu opens from a button | |
| 10 | Every link and button does something. Nothing is shown for features that aren't built | |

Light mode follows the device, as before, with our best guess at Reddit's colours. The PR
says it hasn't been compared.
