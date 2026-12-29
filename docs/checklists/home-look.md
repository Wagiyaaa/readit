# Checklist: the home feed looks like Reddit

Rules: [definition of done](../definition-of-done.md). Level: light.

`PRODUCT.md` is the brief and `DESIGN.md` has the measurements. This covers the header, the
left and right columns and the home feed. The other screens get the new colours and
header, and must keep working. Their own redesign comes after the owner approves this.

| # | What must be true | Checked by |
|---|---|---|
| 1 | At 1876 px wide, the header, columns, feed, posts and pills are within 2 px of `DESIGN.md`, and the colours are exactly those | home-look: the sizes and dark colours are Reddit's, logged in; logged out, the sign-up panel is on the left. How close it looks, looked at: crops of the header, menu, tabs and a post beside Reddit's at 3x |
| 2 | Logged out: the sign-up panel on the left. Logged in: the menu, which folds and stays folded after a reload | home-look: logged out, the sign-up panel is on the left; the menu folds, and stays folded after a reload; the menu works when the browser refuses to store anything |
| 3 | A post shows community, time, title, up to 3 lines of text, votes, comments and Share. The author is on the post's own page | readit: sign up, post, find it in the feed, log out; posts still show when names can't be loaded. home-look: the sizes and dark colours are Reddit's, logged in (3 lines of text) |
| 4 | Your own vote is clear from colour and from the button's state, and voting works as before | home-look: your own vote shows in the colour and in the button. voting: all of it |
| 5 | Share copies the post's address and says so, or says that it couldn't | home-look: Share copies the address of the post, and says so; Share says when it couldn't copy |
| 6 | The very long title, the long word, emoji, HTML-like text, scores below zero and over 1,000 all fit | home-look: titles, texts and numbers of any size fit. full-site: posts that are hard to show fit the screen |
| 7 | Loading, an empty feed, the end of the feed and an error are all styled, and the page doesn't jump while loading | home-look: the page stays still while posts load; the feed shows, and stays still, before we know who is reading; an empty feed says so. readit: a failed feed can be tried again; scrolling shows every post once, even while new ones arrive (the end). Styling looked at: all four |
| 8 | Everything works by keyboard with a visible focus, has a name, and has a contrast of 4.5 to 1. Movement stops for people who ask for less | home-look: everything can be reached with the keyboard; all text is easy to read in dark mode, and in light mode; placeholders stand still for people who want less movement. voting: the arrows work with a keyboard. search: the box works with a keyboard and has a name |
| 9 | Nothing scrolls sideways from 320 to 1876 px. On a phone the menu opens from a button | home-look: nothing scrolls sideways at any width; on a phone the menu opens from a button |
| 10 | Every link and button does something. Nothing is shown for features that aren't built | home-look: every link and button in the page is one that works |

The tests are in `web/tests/<name>.spec.ts`. At the light level they weren't seen failing
on purpose.

Light mode follows the device, as before, with our best guess at Reddit's colours. The PR
says it hasn't been compared.
